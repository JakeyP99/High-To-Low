package com.mydomain.countingdowngame.mainActivity.classAbilities;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.mydomain.countingdowngame.R;

/**
 * A playing card for the Gambler's games: a red heart or a navy spade, face down until it's turned over.
 */
public class PlayingCardView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path heart = new Path();
    private final float density = getResources().getDisplayMetrics().density;
    private final int navy;
    private final int red;
    private String label;
    private boolean isRed;

    public PlayingCardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        red = ContextCompat.getColor(context, R.color.reddark);
        paint.setTextAlign(Paint.Align.CENTER);
        // The font is downloaded, so it may not be on the phone yet
        ResourcesCompat.getFont(context, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                paint.setTypeface(typeface);
                invalidate();
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
                // The default font still shows the card
            }
        }, null);

        // One unit wide, centred on 0,0
        heart.moveTo(0, 0.45f);
        heart.cubicTo(-0.75f, -0.05f, -0.45f, -0.6f, 0, -0.22f);
        heart.cubicTo(0.45f, -0.6f, 0.75f, -0.05f, 0, 0.45f);
        heart.close();
    }

    public boolean isFaceUp() {
        return label != null;
    }

    public void showFace(String label, boolean isRed) {
        this.label = label;
        this.isRed = isRed;
        invalidate();
    }

    public void flipTo(String label, boolean isRed, Runnable onEnd) {
        turn(() -> showFace(label, isRed), onEnd);
    }

    public void flipFaceDown() {
        turn(() -> showFace(null, false), null);
    }

    private void turn(Runnable halfway, Runnable onEnd) {
        animate().scaleX(0).scaleY(1.12f).setDuration(200).withEndAction(() -> {
            halfway.run();
            animate().scaleX(1).scaleY(1).setDuration(200).withEndAction(onEnd);
        });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = 2 * density;
        float corner = 14 * density;
        drawCard(canvas, inset, corner, Paint.Style.FILL, ContextCompat.getColor(getContext(), R.color.white));
        drawCard(canvas, inset, corner, Paint.Style.STROKE, navy);
        if (isFaceUp()) {
            drawFace(canvas);
        } else {
            drawBack(canvas);
        }
    }

    private void drawCard(Canvas canvas, float inset, float corner, Paint.Style style, int color) {
        paint.setStyle(style);
        paint.setStrokeWidth(3 * density);
        paint.setColor(color);
        canvas.drawRoundRect(inset, inset, getWidth() - inset, getHeight() - inset, corner, corner, paint);
    }

    private void drawBack(Canvas canvas) {
        float edge = 11 * density;
        canvas.save();
        canvas.clipRect(edge, edge, getWidth() - edge, getHeight() - edge);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * density);
        paint.setColor(navy);
        paint.setAlpha(90);
        float gap = 13 * density;
        float size = getWidth() + getHeight();
        for (float x = -getHeight(); x < size; x += gap) {
            canvas.drawLine(x, 0, x + getHeight(), getHeight(), paint);
            canvas.drawLine(x, getHeight(), x + getHeight(), 0, paint);
        }
        canvas.restore();
        canvas.drawRect(edge, edge, getWidth() - edge, getHeight() - edge, paint);
    }

    private void drawFace(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isRed ? red : navy);
        paint.setTextSize(getHeight() * 0.36f);
        canvas.drawText(label, getWidth() / 2f, getHeight() * 0.5f, paint);
        drawSuit(canvas, getWidth() / 2f, getHeight() * 0.71f, getHeight() * 0.24f);

        drawCorner(canvas);
        canvas.save();
        canvas.rotate(180, getWidth() / 2f, getHeight() / 2f);
        drawCorner(canvas);
        canvas.restore();
    }

    private void drawCorner(Canvas canvas) {
        paint.setTextSize(getHeight() * 0.11f);
        float x = getWidth() * 0.16f;
        canvas.drawText(label, x, getHeight() * 0.15f, paint);
        drawSuit(canvas, x, getHeight() * 0.21f, getHeight() * 0.07f);
    }

    private void drawSuit(Canvas canvas, float x, float y, float size) {
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(size, isRed ? size : -size); // A spade is an upside-down heart on a stem
        canvas.drawPath(heart, paint);
        if (!isRed) canvas.drawRect(-0.06f, -0.5f, 0.06f, 0, paint);
        canvas.restore();
    }
}
