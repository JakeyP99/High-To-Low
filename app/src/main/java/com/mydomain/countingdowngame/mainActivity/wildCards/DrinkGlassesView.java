package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

/** One glass per drink. Drinks to give away are poured, drinks to take are tipped back until they're empty. */
public class DrinkGlassesView extends View {
    private static final int DURATION = 1500;
    private static final float FULL = 0.78f;
    private static final float TIP = 38;
    private static final float WIDTH = 56; // Sizes are in dp
    private static final float HEIGHT = 70;
    private static final float GAP = 22;

    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint drink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path glass = new Path();
    private final Path surface = new Path();
    private final Matrix tilt = new Matrix();
    private final float density = getResources().getDisplayMetrics().density;
    private ValueAnimator animator;
    private int count;
    private boolean isGiven;
    private float progress;

    public DrinkGlassesView(Context context, AttributeSet attrs) {
        super(context, attrs);
        int navy = ContextCompat.getColor(context, R.color.bluedark);
        outline.setColor(navy);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(3.5f * density);
        outline.setStrokeJoin(Paint.Join.ROUND);
        outline.setPathEffect(new CornerPathEffect(7 * density));
        drink.setColor(navy);
        drink.setAlpha(95);
    }

    public void pour(int drinks, boolean isGiven) {
        count = drinks;
        this.isGiven = isGiven;
        animator = ValueAnimator.ofFloat(0, 1).setDuration(DURATION);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    private static float part(float value, float from, float to) {
        float part = Math.max(0, Math.min(1, (value - from) / (to - from)));
        return part * part * (3 - 2 * part); // Starts and ends gently
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        for (int i = 0; i < count; i++) {
            float x = getWidth() / 2f + (i - (count - 1) / 2f) * (WIDTH + GAP) * density;
            drawGlass(canvas, x, getHeight() / 2f, i * 0.12f);
        }
    }

    private void drawGlass(Canvas canvas, float x, float y, float delay) {
        float level = isGiven ? FULL * part(progress, 0.1f + delay, 0.6f + delay) : FULL * (1 - part(progress, 0.3f + delay, 0.68f + delay));
        float tipped = isGiven ? 0 : part(progress, 0.15f + delay, 0.4f + delay) - part(progress, 0.7f + delay, 0.88f + delay);
        float hop = isGiven ? (float) Math.sin(Math.PI * part(progress, 0.62f + delay, 0.85f + delay)) : 0;
        y -= hop * 7 * density;

        float top = y - HEIGHT / 2 * density;
        float bottom = y + HEIGHT / 2 * density;
        float half = WIDTH / 2 * density;
        glass.rewind();
        glass.moveTo(x - half, top);
        glass.lineTo(x - half * 0.72f, bottom);
        glass.lineTo(x + half * 0.72f, bottom);
        glass.lineTo(x + half, top);
        tilt.setRotate(TIP * tipped, x, y);
        glass.transform(tilt);

        // The drink stays level while the glass tips
        if (level > 0.01f) {
            canvas.save();
            canvas.clipPath(glass);
            float height = bottom - level * (bottom - top);
            float ripple = 3.5f * density * (1 - progress) + 0.8f * density;
            surface.rewind();
            surface.moveTo(x - 2 * half, bottom + half);
            for (int i = 0; i <= 16; i++) {
                float across = i / 16f;
                surface.lineTo(x + 2 * half * (across * 2 - 1), height + ripple * (float) Math.sin(across * 14 + progress * 16));
            }
            surface.lineTo(x + 2 * half, bottom + half);
            surface.close();
            canvas.drawPath(surface, drink);
            canvas.restore();
        }
        canvas.drawPath(glass, outline);
    }
}
