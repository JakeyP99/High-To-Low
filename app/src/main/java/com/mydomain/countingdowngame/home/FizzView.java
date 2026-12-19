package com.mydomain.countingdowngame.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

import java.util.Random;

/**
 * Fizz rising up the screen.
 */
public class FizzView extends View {
    private static final int BUBBLE_COUNT = 22;

    private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // Each bubble: x (0-1), starting height (0-1), radius in dp, screens per second
    private final float[][] bubbles = new float[BUBBLE_COUNT][];
    private final HomeFrameClock clock = new HomeFrameClock();
    private final float density = getResources().getDisplayMetrics().density;
    private float seconds;

    public FizzView(Context context, AttributeSet attrs) {
        super(context, attrs);
        bubblePaint.setColor(ContextCompat.getColor(context, R.color.bluedark));
        bubblePaint.setStyle(Paint.Style.STROKE);
        bubblePaint.setStrokeWidth(1.5f * density);

        Random random = new Random(7); // Same spread every time
        for (int i = 0; i < BUBBLE_COUNT; i++) {
            bubbles[i] = new float[]{random.nextFloat(), random.nextFloat(),
                    2 + random.nextFloat() * 6, 0.03f + random.nextFloat() * 0.05f};
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        seconds += clock.secondsSinceLastFrame();
        for (float[] bubble : bubbles) {
            float progress = (bubble[1] + seconds * bubble[3]) % 1f;
            float radius = bubble[2] * density;
            float sway = (float) Math.sin(progress * 12 + bubble[0] * 6) * 6 * density;
            float y = getHeight() + radius - progress * (getHeight() + radius * 2);
            bubblePaint.setAlpha((int) (90 * (1 - progress))); // Fade out near the top
            canvas.drawCircle(bubble[0] * getWidth() + sway, y, radius, bubblePaint);
        }

        clock.scheduleNextFrame(this);
    }
}
