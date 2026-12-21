package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mydomain.countingdowngame.R;

/**
 * The Double or Nothing coin. It floats in the middle until it is tossed high up, lands lower down on its edge, teeters
 * between both sides and falls on one.
 */
public class CoinView extends View {
    private static final float ON_EDGE = 90;
    private static final int TOSS_TURNS = 7;
    private static final int TOSS_TIME = 2800;
    private static final int TEETER_TIME = 1500;
    private static final int TEETER_ANGLE = 34;
    private static final int TOSS_HEIGHT = 60; // How far above its own space the coin flies, over the title

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density = getResources().getDisplayMetrics().density;
    private final DashPathEffect notches = new DashPathEffect(new float[]{7 * density, 6 * density}, 0);
    private final int navy;
    private final int white;
    private String front = "";
    private String back = "";
    private float angle; // 0 shows the front, 180 the back
    private float lift; // 0 on the table, 1 at the top of the toss
    private Animator animator;

    public CoinView(Context context, AttributeSet attrs) {
        super(context, attrs);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        white = ContextCompat.getColor(context, R.color.white);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(navy);
        text.setColor(navy);
        text.setTextAlign(Paint.Align.CENTER);
        // The font is downloaded, so it may not be on the phone yet
        ResourcesCompat.getFont(context, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                text.setTypeface(typeface);
                invalidate();
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
                // The default font still shows the numbers
            }
        }, null);
    }

    public void setSides(String front, String back) {
        this.front = front;
        this.back = back;
        invalidate();
    }

    /** Turns slowly from side to side, so both numbers can be seen before the toss. */
    public void showOff() {
        ValueAnimator turning = ValueAnimator.ofFloat(0, 360);
        turning.setDuration(4200);
        turning.setRepeatCount(ValueAnimator.INFINITE);
        turning.setInterpolator(new LinearInterpolator());
        turning.addUpdateListener(a -> {
            // Lingers on each side and hurries past the edge
            float degrees = (float) a.getAnimatedValue();
            setPosition(degrees - 22 * (float) Math.sin(Math.toRadians(2 * degrees)), getMiddle());
        });
        play(turning, null);
    }

    public void toss(boolean landsOnBack, Runnable onLanded) {
        float start = angle % 360;
        float middle = getMiddle();
        float edge = 360 * TOSS_TURNS + ON_EDGE;

        animate(TOSS_TIME, new LinearInterpolator(), time -> {
            float slowing = 1 - (float) Math.pow(1 - time, 2.2);
            setPosition(start + (edge - start) * slowing, getLift(time, middle));
        }, () -> animate(TEETER_TIME, new LinearInterpolator(), time -> {
            float lean = TEETER_ANGLE * (float) Math.sin(time * Math.PI * 4);
            setPosition(edge + lean, 0);
        }, () -> {
            float end = edge + (landsOnBack ? 90 : -90);
            animate(420, new OvershootInterpolator(1.4f), time -> setPosition(edge + (end - edge) * time, 0), () -> {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                onLanded.run();
                animate(350, new DecelerateInterpolator(), time -> setPosition(end, getMiddle() * time), null);
            });
        }));
    }

    // One high toss from the middle, then a small bounce on the table
    private static float getLift(float time, float middle) {
        if (time < 0.16f) return middle + (1 - middle) * (float) Math.sin(Math.PI / 2 * time / 0.16f);
        if (time < 0.38f) return 1 - (float) Math.pow((time - 0.16f) / 0.22f, 2);
        if (time < 0.52f) return 0.12f * (float) Math.sin(Math.PI * (time - 0.38f) / 0.14f);
        return 0;
    }

    private float getRadius() {
        return Math.min(getWidth(), getHeight()) * 0.32f;
    }

    private float getTable() {
        return getHeight() - 12 * density;
    }

    private float getTossDistance() {
        return getTable() - 2 * getRadius() + TOSS_HEIGHT * density;
    }

    // The lift that puts the coin in the middle of its space
    private float getMiddle() {
        return (getTable() - getRadius() - getHeight() / 2f) / getTossDistance();
    }

    private void setPosition(float angle, float lift) {
        this.angle = angle;
        this.lift = lift;
        invalidate();
    }

    private interface Step {
        void moveTo(float time);
    }

    private void animate(int duration, TimeInterpolator interpolator, Step step, Runnable onEnd) {
        ValueAnimator next = ValueAnimator.ofFloat(0, 1);
        next.setDuration(duration);
        next.setInterpolator(interpolator);
        next.addUpdateListener(a -> step.moveTo((float) a.getAnimatedValue()));
        play(next, onEnd);
    }

    private void play(Animator next, Runnable onEnd) {
        if (animator != null) animator.cancel();
        animator = next;
        next.addListener(new AnimatorListenerAdapter() {
            private boolean isCancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                isCancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!isCancelled && onEnd != null) onEnd.run();
            }
        });
        next.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float radius = getRadius();
        float centerX = getWidth() / 2f;
        float table = getTable();
        float centerY = table - radius - lift * getTossDistance();
        double radians = Math.toRadians(angle);
        float width = (float) Math.abs(Math.cos(radians));
        float thickness = 11 * density * (float) Math.abs(Math.sin(radians));

        // The shadow shrinks as the coin rises
        fill.setColor(navy);
        fill.setAlpha((int) (45 - 30 * lift));
        float shadow = (radius * width + thickness) * (1 - 0.45f * lift);
        canvas.drawOval(centerX - shadow, table - 5 * density, centerX + shadow, table + 5 * density, fill);

        // The rim behind the face gives the coin its thickness
        float half = radius * width;
        float side = Math.sin(radians) * Math.cos(radians) > 0 ? -1 : 1;
        line.setPathEffect(null);
        line.setStrokeWidth(3.5f * density);
        fill.setColor(navy);
        canvas.drawOval(centerX - half + side * thickness / 2 - density, centerY - radius,
                centerX + half + side * thickness / 2 + density, centerY + radius, fill);
        canvas.drawRect(centerX - thickness / 2, centerY - radius, centerX + thickness / 2, centerY + radius, fill);
        if (width < 0.04f) return;

        canvas.save();
        canvas.translate(centerX - side * thickness / 2, centerY);
        canvas.scale(width, 1);
        boolean isFront = Math.cos(radians) > 0;
        fill.setColor(white);
        canvas.drawCircle(0, 0, radius, fill);
        if (!isFront) {
            fill.setColor(navy);
            fill.setAlpha(45); // A tint, so the two sides are easy to tell apart
            canvas.drawCircle(0, 0, radius, fill);
        }
        canvas.drawCircle(0, 0, radius - 1.5f * density, line);
        line.setStrokeWidth(2.5f * density);
        line.setPathEffect(notches);
        canvas.drawCircle(0, 0, radius * 0.82f, line);

        String label = isFront ? front : back;
        text.setTextSize(radius * (label.length() < 3 ? 0.95f : 0.7f));
        canvas.drawText(label, 0, -(text.ascent() + text.descent()) / 2, text);
        canvas.restore();
    }
}
