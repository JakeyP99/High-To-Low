package com.mydomain.countingdowngame.mainActivity.classAbilities;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.mydomain.countingdowngame.R;

/** One of the Witch's four ingredients: a white tile with its own shape, which fills with its colour when it lights up. */
public class MemoryTileView extends View {
    private static final int[] COLOURS = {0xFFE5484D, 0xFF3E7BFA, 0xFF30A46C, 0xFFF5A524};

    private final float density = getResources().getDisplayMetrics().density;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shape = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path glyph = new Path();
    private final int navy;
    private int ingredient;
    private static final float RISE = 80, FALL = 160; // ms to light up and to fade back
    private long flashStart = -100_000;
    private long flashHold;

    public MemoryTileView(Context context, AttributeSet attrs) {
        super(context, attrs);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(3 * density);
        outline.setColor(navy);
        setClickable(true);
        setFocusable(true);
        String tag = String.valueOf(getTag());
        if (tag.matches("[0-3]")) ingredient = Integer.parseInt(tag);
    }

    /** Lights up quickly, stays lit for a moment, then fades back. */
    public void flash(long holdFor) {
        flashStart = SystemClock.uptimeMillis();
        flashHold = holdFor;
        invalidate();
    }

    /** 0 when resting, 1 when fully lit, worked out from the clock so it's right whenever it's drawn. */
    float getLit() {
        float t = SystemClock.uptimeMillis() - flashStart;
        if (t < 0 || t >= RISE + flashHold + FALL) return 0;
        if (t < RISE) return t / RISE;
        if (t < RISE + flashHold) return 1;
        return 1 - (t - RISE - flashHold) / FALL;
    }

    /** A quick head shake for a wrong ingredient. */
    public void shake() {
        float d = 10 * density;
        ObjectAnimator.ofFloat(this, "translationX", 0, -d, d, -d * 0.7f, d * 0.7f, -d * 0.3f, 0).setDuration(420).start();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int colour = COLOURS[ingredient];
        float lit = getLit();
        if (SystemClock.uptimeMillis() - flashStart < RISE + flashHold + FALL) postInvalidateOnAnimation();
        float ledge = 5 * density;
        float drop = ledge * lit; // Pressed down while lit
        float inset = outline.getStrokeWidth() / 2;
        float corner = 20 * density;

        // The navy ledge under the tile, like the game's other buttons
        box.set(inset, ledge + inset, getWidth() - inset, getHeight() - inset);
        fill.setColor(navy);
        canvas.drawRoundRect(box, corner, corner, fill);

        box.set(inset, inset + drop, getWidth() - inset, getHeight() - ledge - inset + drop);
        fill.setColor(ColorUtils.blendARGB(Color.WHITE, colour, lit));
        canvas.drawRoundRect(box, corner, corner, fill);
        canvas.drawRoundRect(box, corner, corner, outline);

        shape.setColor(ColorUtils.blendARGB(colour, Color.WHITE, lit));
        drawGlyph(canvas, box.centerX(), box.centerY(), Math.min(box.width(), box.height()) * 0.22f);
    }

    // A circle, a diamond, a triangle and a star, so the colours aren't the only difference
    private void drawGlyph(Canvas canvas, float x, float y, float r) {
        glyph.reset();
        switch (ingredient) {
            case 0:
                canvas.drawCircle(x, y, r, shape);
                return;
            case 1:
                glyph.moveTo(x, y - r * 1.2f);
                glyph.lineTo(x + r, y);
                glyph.lineTo(x, y + r * 1.2f);
                glyph.lineTo(x - r, y);
                break;
            case 2:
                glyph.moveTo(x, y - r * 1.1f);
                glyph.lineTo(x + r * 1.15f, y + r * 0.85f);
                glyph.lineTo(x - r * 1.15f, y + r * 0.85f);
                break;
            default:
                for (int i = 0; i < 10; i++) {
                    double angle = Math.PI * i / 5 - Math.PI / 2;
                    float radius = i % 2 == 0 ? r * 1.2f : r * 0.5f;
                    float px = x + (float) (Math.cos(angle) * radius);
                    float py = y + (float) (Math.sin(angle) * radius);
                    if (i == 0) glyph.moveTo(px, py);
                    else glyph.lineTo(px, py);
                }
        }
        glyph.close();
        canvas.drawPath(glyph, shape);
    }
}
