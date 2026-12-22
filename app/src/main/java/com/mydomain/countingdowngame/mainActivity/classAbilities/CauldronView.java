package com.mydomain.countingdowngame.mainActivity.classAbilities;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.mydomain.countingdowngame.R;

/** The Witch's cauldron. It fills a level for each right ingredient, turns gold when full and turns to sludge on a mistake. */
public class CauldronView extends View {
    private static final int POTION = 0xFF8E4EC6;
    private static final int GOLD = 0xFFF5A524;
    private static final int SLUDGE = 0xFF8C9A6B;

    private final float density = getResources().getDisplayMetrics().density;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path bowl = new Path();
    private final RectF rect = new RectF();
    private final int navy;
    private float level;   // Ingredients shown in the pot, animated
    private float spoiled; // 0 = potion, 1 = sludge
    private ValueAnimator filling;

    public CauldronView(Context context, AttributeSet attrs) {
        super(context, attrs);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(3.5f * density);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setColor(navy);
    }

    public void fillTo(int ingredients) {
        if (filling != null) filling.cancel();
        filling = ValueAnimator.ofFloat(level, ingredients).setDuration(380);
        filling.setInterpolator(new DecelerateInterpolator());
        filling.addUpdateListener(a -> {
            level = (float) a.getAnimatedValue();
            invalidate();
        });
        filling.start();
    }

    public void spoil() {
        ValueAnimator turn = ValueAnimator.ofFloat(0, 1).setDuration(500);
        turn.addUpdateListener(a -> {
            spoiled = (float) a.getAnimatedValue();
            invalidate();
        });
        turn.start();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float potWidth = Math.min(w * 0.5f, h * 1.25f);
        float left = w / 2 - potWidth / 2;
        float right = left + potWidth;
        float rimTop = 4 * density, rimHeight = 12 * density;
        float rimBottom = rimTop + rimHeight;
        float bowlBottom = h - 12 * density;
        float depth = (bowlBottom - rimBottom) / 0.75f; // The curve below only reaches 3/4 of its control points

        bowl.reset();
        bowl.moveTo(left, rimBottom);
        bowl.cubicTo(left, rimBottom + depth, right, rimBottom + depth, right, rimBottom);
        bowl.close();

        // The potion, clipped to the bowl
        float top = rimBottom + 6 * density;
        float surface = bowlBottom - (bowlBottom - top) * Math.min(1, level / WitchMemoryGame.GODLIKE);
        int colour = level >= WitchMemoryGame.GODLIKE - 0.01f ? GOLD : POTION;
        fill.setColor(ColorUtils.blendARGB(colour, SLUDGE, spoiled));
        canvas.save();
        canvas.clipPath(bowl);
        if (level > 0) canvas.drawRect(left, surface, right, bowlBottom + line.getStrokeWidth(), fill);
        canvas.restore();

        // Feet, bowl and rim
        fill.setColor(navy);
        float foot = potWidth * 0.12f;
        rect.set(w / 2 - potWidth * 0.3f - foot / 2, bowlBottom - 6 * density, w / 2 - potWidth * 0.3f + foot / 2, h);
        canvas.drawRoundRect(rect, 4 * density, 4 * density, fill);
        rect.offset(potWidth * 0.6f, 0);
        canvas.drawRoundRect(rect, 4 * density, 4 * density, fill);
        canvas.drawPath(bowl, line);
        rect.set(left - 8 * density, rimTop, right + 8 * density, rimBottom);
        canvas.drawRoundRect(rect, rimHeight / 2, rimHeight / 2, fill);
    }
}
