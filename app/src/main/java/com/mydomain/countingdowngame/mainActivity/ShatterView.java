package com.mydomain.countingdowngame.mainActivity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

import java.util.Random;

/**
 * Smashes the glass when someone hits 0: the number swells, cracks spread, then it all bursts into shards.
 * Someone saved from losing sees it fly back together.
 */
public class ShatterView extends View {
    private static final int CRACK_TIME = 1600;
    private static final int BURST_TIME = 1800;
    private static final int MEND_TIME = 1000;
    private static final float BURST_SECONDS = 1.4f; // How far the shards get, played slightly in slow motion
    private static final float MEND_FROM = 0.75f; // Seconds into the burst, while the shards are still on screen
    private static final int SPOKES = 12;
    private static final float[] RINGS = {0, 0.3f, 0.66f, 1.15f}; // Past the edge of the glass, so none of it is missed
    private static final float[] JOLTS = {0.12f, 0.45f, 0.78f};
    private static final int DROPLETS = 26;
    private static final float GRAVITY = 1300; // This and the speeds are in dp and seconds

    private final Paint shardPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint crack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint drink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Random random = new Random();
    private final float density = getResources().getDisplayMetrics().density;
    private final float[][][] corners = new float[SPOKES][RINGS.length][2]; // Where the cracks meet, from the middle
    private final Shard[] shards = new Shard[SPOKES * (RINGS.length - 1)];
    private final Shard[] droplets = new Shard[DROPLETS];
    private View glass;
    private View[] contents = {};
    private ValueAnimator animator;
    private float cracked; // 0 whole, 1 cracked to the edge
    private float burstSeconds = -1; // Below 0 until it bursts
    private int jolts;

    public ShatterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        int navy = ContextCompat.getColor(context, R.color.bluedark);
        crack.setColor(navy);
        crack.setStyle(Paint.Style.STROKE);
        crack.setStrokeWidth(1.8f * density);
        crack.setStrokeCap(Paint.Cap.ROUND);
        drink.setColor(navy);
    }

    /** The last of the contents is the number, which swells as the glass cracks. */
    public void setGlass(View glass, View... contents) {
        this.glass = glass;
        this.contents = contents;
    }

    public void shatter(Runnable onBurst, Runnable onEnd) {
        View number = contents[contents.length - 1];
        breakApart();
        burstSeconds = -1;
        jolts = 0;
        run(CRACK_TIME, new LinearInterpolator(), progress -> {
            // Trembles harder and swells faster as it goes
            number.setTranslationX((1 + 6 * progress) * density * (float) Math.sin(progress * 200));
            float size = 1 + 0.75f * progress * progress;
            number.setScaleX(size);
            number.setScaleY(size);
            spreadCracks(progress);
        }, () -> {
            cracked = 1;
            takePicture();
            showGlass(false);
            onBurst.run();
            shakeScreen();
            run(BURST_TIME, new LinearInterpolator(), progress -> burstSeconds = progress * BURST_SECONDS, onEnd);
        });
    }

    /** Plays the burst backwards with whatever number is in the glass by now. */
    public void mend(Runnable onEnd) {
        cracked = 1;
        takePicture();
        run(MEND_TIME, new DecelerateInterpolator(1.6f), progress -> burstSeconds = MEND_FROM * (1 - progress), () -> {
            cracked = 0;
            burstSeconds = -1;
            showGlass(true);
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            View number = contents[contents.length - 1];
            number.setScaleX(1.5f);
            number.setScaleY(1.5f);
            number.animate().scaleX(1).scaleY(1).setDuration(400).setInterpolator(new OvershootInterpolator(3)).withEndAction(onEnd);
        });
    }

    //-----------------------------------------------------Breaking---------------------------------------------------//

    private void breakApart() {
        float radius = glass.getWidth() / 2f;
        for (int i = 0; i < SPOKES; i++) {
            for (int ring = 0; ring < RINGS.length; ring++) {
                double direction = 2 * Math.PI * (i + 0.6f * (random.nextFloat() - 0.5f)) / SPOKES;
                float distance = radius * RINGS[ring] * (ring == RINGS.length - 1 ? 1 : 0.8f + 0.4f * random.nextFloat());
                corners[i][ring][0] = distance * (float) Math.cos(direction);
                corners[i][ring][1] = distance * (float) Math.sin(direction);
            }
        }
        for (int i = 0; i < shards.length; i++) {
            int spoke = i / (RINGS.length - 1);
            int ring = i % (RINGS.length - 1);
            float[][] here = corners[spoke];
            float[][] next = corners[(spoke + 1) % SPOKES];
            shards[i] = new Shard(here[ring], here[ring + 1], next[ring + 1], next[ring]);
        }
        for (int i = 0; i < DROPLETS; i++) {
            float[] start = {radius * (random.nextFloat() - 0.5f), radius * 0.7f * random.nextFloat()};
            droplets[i] = new Shard(start);
            droplets[i].size = (2.5f + 5 * random.nextFloat()) * density;
        }
    }

    // In three jolts, each reaching further out
    private void spreadCracks(float progress) {
        int reached = 0;
        for (float jolt : JOLTS) if (progress >= jolt) reached++;
        if (reached > jolts) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        jolts = reached;
        if (reached == 0) {
            cracked = 0;
            return;
        }
        float sinceJolt = Math.min(1, (progress - JOLTS[reached - 1]) * CRACK_TIME / 90);
        cracked = (reached - 1 + sinceJolt) / JOLTS.length;
    }

    // The glass and everything in it as it looks right now, cut up later by the shards
    private void takePicture() {
        Bitmap picture = Bitmap.createBitmap(glass.getWidth(), glass.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        float middle = glass.getWidth() / 2f;
        drink.setAlpha(16); // A tint, so empty pieces of glass can be seen too
        canvas.drawCircle(middle, middle, middle - 5 * density, drink);
        drawInto(canvas, glass);
        for (View view : contents) drawInto(canvas, view);
        path.rewind();
        path.addCircle(middle, middle, middle - 5 * density, Path.Direction.CW);
        canvas.clipPath(path);
        canvas.translate(middle, middle);
        drawCracks(canvas);

        BitmapShader shader = new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix fromMiddle = new Matrix();
        fromMiddle.setTranslate(-middle, -middle);
        shader.setLocalMatrix(fromMiddle);
        shardPaint.setShader(shader);
    }

    private void drawInto(Canvas canvas, View view) {
        canvas.save();
        canvas.translate(view.getLeft() - glass.getLeft(), view.getTop() - glass.getTop());
        canvas.concat(view.getMatrix());
        view.draw(canvas);
        canvas.restore();
    }

    private void showGlass(boolean isVisible) {
        glass.setVisibility(isVisible ? VISIBLE : INVISIBLE);
        for (View view : contents) {
            view.setVisibility(isVisible ? VISIBLE : INVISIBLE);
            view.setTranslationX(0);
            view.setScaleX(1);
            view.setScaleY(1);
        }
    }

    private void shakeScreen() {
        float distance = 14 * density;
        ObjectAnimator.ofFloat((View) getParent(), View.TRANSLATION_X,
                0, distance, -distance, distance * 0.7f, -distance * 0.7f, distance * 0.4f, -distance * 0.2f, 0).setDuration(480).start();
    }

    private interface Step {
        void moveTo(float progress);
    }

    private void run(int duration, TimeInterpolator interpolator, Step step, Runnable onEnd) {
        cancel();
        ValueAnimator next = ValueAnimator.ofFloat(0, 1).setDuration(duration);
        next.setInterpolator(interpolator);
        next.addUpdateListener(a -> {
            step.moveTo((float) a.getAnimatedValue());
            invalidate();
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                invalidate();
                onEnd.run();
            }
        });
        animator = next;
        next.start();
    }

    private void cancel() {
        if (animator == null) return;
        animator.removeAllListeners(); // cancel() would otherwise trigger onAnimationEnd
        animator.cancel();
        animator = null;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancel();
    }

    //-----------------------------------------------------Drawing---------------------------------------------------//

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (cracked == 0) return;
        canvas.translate(glass.getLeft() - getLeft() + glass.getWidth() / 2f, glass.getTop() - getTop() + glass.getHeight() / 2f);
        if (burstSeconds < 0) {
            path.rewind();
            path.addCircle(0, 0, glass.getWidth() / 2f - 5 * density, Path.Direction.CW);
            canvas.clipPath(path);
            drawCracks(canvas);
            return;
        }

        float fade = Math.max(0, Math.min(1, (BURST_SECONDS - burstSeconds) / 0.45f));
        drink.setAlpha((int) (150 * fade));
        for (Shard droplet : droplets) {
            canvas.drawCircle(droplet.getX(burstSeconds), droplet.getY(burstSeconds), droplet.size, drink);
        }
        shardPaint.setAlpha((int) (255 * fade));
        for (Shard shard : shards) shard.draw(canvas);
        drawShockwave(canvas);
    }

    private void drawCracks(Canvas canvas) {
        float reach = cracked * (RINGS.length - 1);
        for (int i = 0; i < SPOKES; i++) {
            // Every other crack lags behind, so they don't spread as one even star
            float length = cracked == 1 ? reach : reach * (i % 2 == 0 ? 1 : 0.72f);
            for (int ring = 0; ring < RINGS.length - 1 && length > ring; ring++) {
                float part = Math.min(1, length - ring);
                float[] from = corners[i][ring];
                float[] to = corners[i][ring + 1];
                canvas.drawLine(from[0], from[1], from[0] + (to[0] - from[0]) * part, from[1] + (to[1] - from[1]) * part, crack);
                float[] neighbour = corners[(i + 1) % SPOKES][ring + 1];
                if (part == 1 && (cracked == 1 || i % 3 != 0)) canvas.drawLine(to[0], to[1], neighbour[0], neighbour[1], crack);
            }
        }
    }

    private void drawShockwave(Canvas canvas) {
        float progress = burstSeconds / 0.4f;
        if (progress >= 1) return;
        float width = crack.getStrokeWidth();
        crack.setStrokeWidth(14 * density * (1 - progress));
        crack.setAlpha((int) (150 * (1 - progress)));
        canvas.drawCircle(0, 0, glass.getWidth() / 2f * (0.5f + 1.1f * progress), crack);
        crack.setStrokeWidth(width);
        crack.setAlpha(255);
    }

    private class Shard {
        final float[][] corners;
        final float middleX;
        final float middleY;
        final float speedX;
        final float speedY;
        final float turn = 540 * (random.nextFloat() - 0.5f);
        final float tumble = 2 + 6 * random.nextFloat();
        float size;

        Shard(float[]... corners) {
            this.corners = corners;
            float x = 0;
            float y = 0;
            for (float[] corner : corners) {
                x += corner[0] / corners.length;
                y += corner[1] / corners.length;
            }
            middleX = x;
            middleY = y;
            float distance = Math.max(1, (float) Math.hypot(x, y));
            float speed = (180 + 420 * random.nextFloat()) * density;
            speedX = x / distance * speed;
            speedY = y / distance * speed - 260 * density; // Upwards first, then gravity wins
        }

        float getX(float seconds) {
            return middleX + speedX * seconds;
        }

        float getY(float seconds) {
            return middleY + speedY * seconds + GRAVITY * density / 2 * seconds * seconds;
        }

        void draw(Canvas canvas) {
            canvas.save();
            canvas.translate(getX(burstSeconds), getY(burstSeconds));
            canvas.rotate(turn * burstSeconds);
            canvas.scale(1, (float) Math.cos(tumble * burstSeconds));
            canvas.translate(-middleX, -middleY);
            path.rewind();
            path.moveTo(corners[0][0], corners[0][1]);
            for (int i = 1; i < corners.length; i++) path.lineTo(corners[i][0], corners[i][1]);
            path.close();
            canvas.drawPath(path, shardPaint);
            canvas.restore();
        }
    }
}
