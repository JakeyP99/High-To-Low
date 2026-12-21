package com.mydomain.countingdowngame.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;

import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;

/**
 * The game card every popup sits on, with its picture in a badge on the top edge. It springs in when shown, or turns
 * over like a drawn card with popupFlip. popupDanger tints it red and shakes it.
 */
public class PopupFrame extends LinearLayout {
    private static final int BADGE_SIZE = 84;
    private static final int INSET = 10; // Room around the card so it can tilt without being cut off

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density = getResources().getDisplayMetrics().density;
    private final boolean hasBadge;
    private final boolean isFlip;
    private final boolean isDanger;
    private Drawable icon;
    private float restingTilt;
    private Confetti confetti;
    private ValueAnimator confettiFall;

    public PopupFrame(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        setClipToPadding(false);
        setClipChildren(false); // Lets cards inside tilt and slam

        TypedArray options = context.obtainStyledAttributes(attrs, R.styleable.PopupFrame);
        int iconId = options.getResourceId(R.styleable.PopupFrame_popupIcon, 0);
        isFlip = options.getBoolean(R.styleable.PopupFrame_popupFlip, false);
        isDanger = options.getBoolean(R.styleable.PopupFrame_popupDanger, false);
        options.recycle();
        hasBadge = iconId != 0;
        if (hasBadge) setIcon(iconId);

        fill.setColor(ContextCompat.getColor(context, isDanger ? R.color.redtransparent : R.color.white));
        outline.setColor(ContextCompat.getColor(context, isDanger ? R.color.reddark : R.color.bluedark));
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(3 * density);

        int inset = (int) (INSET * density);
        int top = hasBadge ? (int) ((BADGE_SIZE - 10) * density) : inset;
        setPadding(getPaddingLeft() + inset, getPaddingTop() + top, getPaddingRight() + inset, getPaddingBottom() + inset);
    }

    public void setIcon(int iconId) {
        icon = AppCompatResources.getDrawable(getContext(), iconId);
        invalidate();
    }

    /**
     * How far the card leans once it has landed, for cards waiting further down a pile.
     */
    public void setRestingTilt(float degrees) {
        restingTilt = degrees;
    }

    public void straighten() {
        animate().rotation(0).setDuration(260).setInterpolator(new OvershootInterpolator(3));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = INSET * density;
        float badgeRadius = BADGE_SIZE * density / 2 - 2 * density;
        float centerY = BADGE_SIZE * density / 2;
        float top = hasBadge ? centerY : inset;
        float corner = 28 * density;
        canvas.drawRoundRect(inset, top, getWidth() - inset, getHeight() - inset, corner, corner, fill);
        canvas.drawRoundRect(inset, top, getWidth() - inset, getHeight() - inset, corner, corner, outline);
        if (!hasBadge) return;

        float centerX = getWidth() / 2f;
        int fillColor = fill.getColor();
        fill.setColor(ContextCompat.getColor(getContext(), R.color.white));
        canvas.drawCircle(centerX, centerY, badgeRadius, fill);
        fill.setColor(fillColor);
        canvas.drawCircle(centerX, centerY, badgeRadius, outline);
        int half = (int) (badgeRadius * 0.62f);
        icon.setBounds((int) centerX - half, (int) centerY - half, (int) centerX + half, (int) centerY + half);
        icon.draw(canvas);
    }

    /** Bursts confetti out of a view, over the whole popup it is in. */
    public static void throwConfetti(View from) {
        ViewParent parent = from.getParent();
        while (parent != null && !(parent instanceof PopupFrame)) parent = parent.getParent();
        if (parent != null) ((PopupFrame) parent).burstFrom(from);
    }

    private void burstFrom(View view) {
        if (confettiFall != null) confettiFall.cancel();
        Rect area = new Rect(0, 0, view.getWidth(), view.getHeight());
        offsetDescendantRectToMyCoords(view, area);
        confetti = new Confetti(area.exactCenterX(), area.exactCenterY(), density);
        confettiFall = ValueAnimator.ofFloat(0, 1).setDuration(Confetti.DURATION);
        confettiFall.setInterpolator(new LinearInterpolator());
        confettiFall.addUpdateListener(a -> invalidate());
        confettiFall.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                confetti = null;
                invalidate();
            }
        });
        confettiFall.start();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (confetti != null) confetti.draw(canvas, (float) confettiFall.getAnimatedValue());
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (confettiFall != null) confettiFall.cancel();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        for (ViewParent parent = getParent(); parent instanceof ViewGroup; parent = parent.getParent()) {
            ((ViewGroup) parent).setClipChildren(false);
            ((ViewGroup) parent).setClipToPadding(false);
        }

        setAlpha(0);
        if (isFlip) {
            setCameraDistance(9000 * density);
            setRotationY(-90);
            animate().alpha(1).rotationY(0).setDuration(420).setInterpolator(new OvershootInterpolator(1.2f));
            return;
        }
        setScaleX(0.7f);
        setScaleY(0.7f);
        setRotation(restingTilt - 5);
        animate().alpha(1).scaleX(1).scaleY(1).rotation(restingTilt).setDuration(340)
                .setInterpolator(new OvershootInterpolator(1.8f)).withEndAction(isDanger ? this::shake : null);
    }

    public void shake() {
        float distance = 8 * density;
        ObjectAnimator.ofFloat(this, View.TRANSLATION_X,
                0, distance, -distance, distance * 0.6f, -distance * 0.6f, distance * 0.3f, 0).setDuration(420).start();
    }
}
