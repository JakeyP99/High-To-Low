package com.mydomain.countingdowngame.playerChoice.drawing;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

/** Something to tap in the drawing tray: a pot of paint, a brush size or a sticker. The chosen one swells up. */
class DrawingTile extends View {
    interface Picture {
        /** Draws around 0,0 in a space 100 across. */
        void draw(Canvas canvas, Paint paint);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean hasRim;
    private final Picture picture;
    private final int navy;

    private DrawingTile(Context context, String description, boolean hasRim, Picture picture, Runnable onTap) {
        super(context);
        this.hasRim = hasRim;
        this.picture = picture;
        navy = ContextCompat.getColor(context, R.color.bluedark);
        setContentDescription(description);
        setOnClickListener(v -> {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            onTap.run();
        });
    }

    static DrawingTile paintPot(Context context, String name, int color, Runnable onTap) {
        return new DrawingTile(context, name, true, (canvas, paint) -> {
            paint.setColor(color);
            canvas.drawCircle(0, 0, 38, paint);
        }, onTap);
    }

    static DrawingTile rainbowPot(Context context, Runnable onTap) {
        int[] colors = {0xFFE5394B, 0xFFFFE14D, 0xFF46B35A, 0xFF3D7DFF, 0xFF9455D3, 0xFFE5394B};
        SweepGradient gradient = new SweepGradient(0, 0, colors, null);
        return new DrawingTile(context, "Any colour", true, (canvas, paint) -> {
            paint.setShader(gradient);
            canvas.drawCircle(0, 0, 38, paint);
            paint.setShader(null);
        }, onTap);
    }

    static DrawingTile size(Context context, String name, float radius, Runnable onTap) {
        return new DrawingTile(context, name, true, (canvas, paint) -> canvas.drawCircle(0, 0, radius, paint), onTap);
    }

    static DrawingTile sticker(Context context, Sticker sticker, Runnable onTap) {
        String name = sticker.name().toLowerCase().replace('_', ' ');
        return new DrawingTile(context, name, false, (canvas, paint) -> {
            float scale = 86 / Math.max(sticker.width, sticker.height);
            canvas.scale(scale, scale);
            sticker.draw(canvas);
        }, onTap);
    }

    void setChosen(boolean chosen) {
        if (chosen == isSelected()) return;
        setSelected(chosen);
        float size = chosen ? 1.18f : 1;
        animate().scaleX(size).scaleY(size).setDuration(180).setInterpolator(new OvershootInterpolator(3));
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float scale = Math.min(getWidth(), getHeight()) / 100f;
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(navy);
        canvas.save();
        picture.draw(canvas, paint);
        canvas.restore();
        if (!hasRim) return;

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(navy);
        paint.setStrokeWidth(isSelected() ? 9 : 3);
        canvas.drawCircle(0, 0, 38, paint);
    }
}
