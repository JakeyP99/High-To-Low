package com.mydomain.countingdowngame.mainActivity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

/** Cuts the number in two when it is halved. The halves slip apart, then drop into the drink. */
public class NumberSliceView extends View {
    private static final int DURATION = 1150;
    private static final float CUT = 0.18f; // When the blade is through, as a part of the whole
    private static final float DROP = 0.42f; // When the halves let go
    private static final float STEEPEST = 20;

    private final Paint blade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float density = getResources().getDisplayMetrics().density;
    private Paint textPaint;
    private String text;
    private float textX;
    private float textY;
    private float angle;
    private float progress;
    private ValueAnimator animator;

    public NumberSliceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        blade.setColor(ContextCompat.getColor(context, R.color.bluedark));
    }

    /** Copies the number as it is now, so it can be changed underneath straight away. */
    public void slice(TextView number, Runnable onEnd) {
        text = number.getText().toString();
        textPaint = new Paint(number.getPaint());
        textPaint.setColor(number.getCurrentTextColor());
        textPaint.setTextAlign(Paint.Align.CENTER);
        textX = (number.getLeft() + number.getRight()) / 2f - getLeft();
        textY = number.getTop() + number.getBaseline() - getTop();
        // Flatter for long numbers, so it always splits the top from the bottom
        angle = -Math.min(STEEPEST, (float) Math.toDegrees(Math.atan2(0.7f * textPaint.getTextSize(), textPaint.measureText(text))));
        progress = 0;

        animator = ValueAnimator.ofFloat(0, 1).setDuration(DURATION);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            float before = progress;
            progress = (float) a.getAnimatedValue();
            if (before < CUT && progress >= CUT) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                text = null;
                invalidate();
                onEnd.run();
            }
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator == null) return;
        animator.removeAllListeners(); // cancel() would otherwise trigger onAnimationEnd
        animator.cancel();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (text == null) return;
        float middle = getWidth() / 2f;
        path.rewind();
        path.addCircle(middle, middle, middle - 7 * density, Path.Direction.CW);
        canvas.clipPath(path); // Stays inside the glass

        if (progress < CUT) {
            canvas.drawText(text, textX, textY, textPaint);
        } else {
            drawHalf(canvas, middle, -1);
            drawHalf(canvas, middle, 1);
        }
        drawBlade(canvas, middle);
    }

    // Side is -1 for the half above the cut and 1 for the half below
    private void drawHalf(Canvas canvas, float middle, int side) {
        float slip = Math.min(1, (progress - CUT) / (DROP - CUT));
        slip = 1 - (1 - slip) * (1 - slip);
        float drop = Math.max(0, (progress - DROP) / (1 - DROP));
        float fall = drop * drop * middle * (side > 0 ? 2.2f : 1.9f);

        canvas.save();
        canvas.translate(side * drop * 34 * density, fall);
        canvas.rotate(side * 32 * drop, middle, middle);
        // Along the cut, and slightly away from it
        canvas.rotate(angle, middle, middle);
        canvas.translate(-side * 9 * density * slip, side * 5 * density * slip);
        canvas.clipRect(-getWidth(), side < 0 ? -getHeight() : middle, 2 * getWidth(), side < 0 ? middle : 2 * getHeight());
        canvas.rotate(-angle, middle, middle);
        canvas.drawText(text, textX, textY, textPaint);
        canvas.restore();
    }

    // A thin streak that races across, then its tail catches up
    private void drawBlade(Canvas canvas, float middle) {
        float head = Math.min(1, progress / CUT);
        float tail = Math.max(0, Math.min(1, (progress - CUT * 0.6f) / CUT));
        if (tail >= 1) return;
        float length = 2 * middle;
        float thickness = 3.5f * density * (1 - tail);
        float from = length * tail;
        float to = length * head;
        canvas.save();
        canvas.rotate(angle, middle, middle);
        path.rewind();
        path.moveTo(from, middle);
        path.lineTo((from + to) / 2, middle - thickness);
        path.lineTo(to, middle);
        path.lineTo((from + to) / 2, middle + thickness);
        path.close();
        canvas.drawPath(path, blade);
        canvas.restore();
    }
}
