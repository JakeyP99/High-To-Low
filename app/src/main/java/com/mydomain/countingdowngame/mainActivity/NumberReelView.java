package com.mydomain.countingdowngame.mainActivity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mydomain.countingdowngame.R;

import java.util.Random;

/**
 * The numbers rolling past inside the glass, like the reel of a slot machine. The result is already decided when it
 * starts.
 */
public class NumberReelView extends View {
    private static final int NUMBERS_PER_SECOND = 7; // On average, as it starts faster than it ends
    private static final float SLOWING = 2.3f;
    private static final float DEGREES_APART = 45;
    private static final int SHORTEST_TICK_GAP = 45;
    private static final float BLUR_SPEED = 8; // Numbers per second

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final float density = getResources().getDisplayMetrics().density;
    private String[] numbers = {};
    private float position; // The index in the middle, which can be between two numbers
    private float speed;
    private long lastTick;
    private ValueAnimator animator;

    public NumberReelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        text.setColor(ContextCompat.getColor(context, R.color.bluedark));
        text.setTextAlign(Paint.Align.CENTER);
        // The font is downloaded, so it may not be on the phone yet
        ResourcesCompat.getFont(context, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                text.setTypeface(typeface);
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
                // The default font still shows the numbers
            }
        }, null);
    }

    public void spin(int highest, int result, int duration, Runnable onEnd) {
        cancel();
        int last = duration * NUMBERS_PER_SECOND / 1000;
        fillNumbers(highest, result, last);
        text.setTextSize(SharedMainActivity.getNumberSize(String.valueOf(highest)) * density); // One size for the whole roll
        position = 0;
        speed = 0;
        setVisibility(VISIBLE);

        float frame = 0.016f * 1000 / duration;
        animator = ValueAnimator.ofFloat(0, 1).setDuration(duration);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> moveTo(getPosition((float) a.getAnimatedValue(), last),
                getPosition((float) a.getAnimatedValue() - frame, last)));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                setVisibility(GONE);
                onEnd.run();
            }
        });
        animator.start();
    }

    /** Stops without reporting a result. */
    public void cancel() {
        if (animator == null) return;
        animator.removeAllListeners(); // cancel() would otherwise trigger onAnimationEnd
        animator.cancel();
        animator = null;
        setVisibility(GONE);
    }

    // Filled backwards from the result, so the same number is never next to itself
    private void fillNumbers(int highest, int result, int last) {
        int[] values = new int[last + 3]; // The extra ones peek in from above
        values[last] = result;
        for (int i = last + 1; i < values.length; i++) values[i] = pickOtherThan(values[i - 1], highest);
        for (int i = last - 1; i >= 0; i--) values[i] = pickOtherThan(values[i + 1], highest);

        numbers = new String[values.length];
        for (int i = 0; i < values.length; i++) numbers[i] = MainActivityGame.getDisplayNumber(values[i]);
    }

    private int pickOtherThan(int taken, int highest) {
        int number = random.nextInt(highest + 1);
        if (number != taken) return number;
        return number == highest ? 0 : number + 1;
    }

    private static float getPosition(float progress, int last) {
        return last * (1 - (float) Math.pow(1 - Math.max(0, progress), SLOWING));
    }

    private void moveTo(float newPosition, float previousPosition) {
        speed = (newPosition - previousPosition) / 0.016f;
        long now = SystemClock.uptimeMillis();
        // A tick for every number that passes, as fast as the phone can still make them out
        if (Math.floor(newPosition + 0.5f) != Math.floor(position + 0.5f) && now - lastTick >= SHORTEST_TICK_GAP) {
            lastTick = now;
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        position = newPosition;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancel();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        int nearest = Math.round(position);
        for (int i = Math.max(0, nearest - 2); i <= Math.min(numbers.length - 1, nearest + 2); i++) {
            float offset = position - i; // New numbers come in from above
            if (speed < BLUR_SPEED) {
                drawNumber(canvas, numbers[i], offset, 1);
                continue;
            }
            float smear = Math.min(0.045f, (speed - BLUR_SPEED) * 0.01f);
            for (int copy = -2; copy <= 2; copy++) drawNumber(canvas, numbers[i], offset + smear * copy / 2, 0.35f);
        }
    }

    // Wrapped around a drum, so numbers get flatter and fainter away from the middle
    private void drawNumber(Canvas canvas, String number, float offset, float strength) {
        float facing = (float) Math.cos(Math.toRadians(offset * DEGREES_APART));
        if (Math.abs(offset) >= 2 || facing <= 0.02f) return;
        float radius = Math.min(getHeight() * 0.42f, Math.max(getHeight() * 0.3f, text.getTextSize() * 1.55f));
        canvas.save();
        canvas.translate(getWidth() / 2f, getHeight() / 2f + radius * (float) Math.sin(Math.toRadians(offset * DEGREES_APART)));
        canvas.scale(0.8f + 0.2f * facing, facing);
        text.setAlpha((int) (255 * strength * facing * facing * facing));
        canvas.drawText(number, 0, -(text.ascent() + text.descent()) / 2, text);
        canvas.restore();
    }
}
