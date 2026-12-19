package com.mydomain.countingdowngame.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mydomain.countingdowngame.R;

/**
 * A slowly turning wheel that counts down from 100 to 0. Its child is shown in the middle.
 */
public class CountdownWheelView extends FrameLayout {
    private static final String[] NUMBERS = {"100", "90", "80", "70", "60", "50", "40", "30", "20", "10", "0"};
    private static final float IDLE_SPEED = -6; // Degrees per second
    private static final float SPIN_SPEED = -540;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pointer = new Path();
    private final Path middle = new Path();
    private final HomeFrameClock clock = new HomeFrameClock();
    private final int navy;
    private float angle;
    private float speed = IDLE_SPEED;

    public CountdownWheelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        loadFont(context);
        text.setTextAlign(Paint.Align.CENTER);
    }

    // Viga may need downloading, so the wheel uses the default font until it is ready
    private void loadFont(Context context) {
        ResourcesCompat.getFont(context, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                text.setTypeface(Typeface.create(typeface, Typeface.BOLD));
                invalidate();
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
                // Keep the default font
            }
        }, null);
    }

    public void spin() {
        speed = SPIN_SPEED;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Keep the child inside the blank middle
        int inset = (int) (MeasureSpec.getSize(widthMeasureSpec) * 0.17f);
        setPadding(inset, inset, inset, inset);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float seconds = clock.secondsSinceLastFrame();
        speed += (IDLE_SPEED - speed) * Math.min(1, seconds * 1.6f);
        angle = (angle + speed * seconds) % 360;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = getRadius();

        drawDisc(canvas, cx, cy, radius, navy);
        drawDisc(canvas, cx, cy, radius * 0.79f, Color.WHITE); // Matches the artwork's background

        text.setTextSize(radius * 0.15f);
        text.setColor(Color.WHITE);
        float baseline = cy - radius * 0.842f;
        for (int i = 0; i < NUMBERS.length; i++) {
            canvas.save();
            canvas.rotate(angle + i * 360f / NUMBERS.length, cx, cy);
            canvas.drawText(NUMBERS[i], cx, baseline, text);
            canvas.restore();
        }

        // Points down at the current number
        float size = radius * 0.08f;
        float top = cy - radius * 1.07f;
        pointer.rewind();
        pointer.moveTo(cx - size, top);
        pointer.lineTo(cx + size, top);
        pointer.lineTo(cx, top + size * 1.1f);
        pointer.close();
        // The white edge keeps it clear of the ring
        fill.setColor(Color.WHITE);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(radius * 0.04f);
        canvas.drawPath(pointer, fill);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(navy);
        canvas.drawPath(pointer, fill);

        clock.scheduleNextFrame(this);
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        // The artwork has a solid white background, so keep its corners off the numbers
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        middle.rewind();
        middle.addCircle(cx, cy, getRadius() * 0.77f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(middle);
        boolean needsRedraw = super.drawChild(canvas, child, drawingTime);
        canvas.restore();
        return needsRedraw;
    }

    private float getRadius() {
        return Math.min(getWidth(), getHeight()) / 2f * 0.93f;
    }

    private void drawDisc(Canvas canvas, float cx, float cy, float radius, int colour) {
        fill.setColor(colour);
        canvas.drawCircle(cx, cy, radius, fill);
    }
}
