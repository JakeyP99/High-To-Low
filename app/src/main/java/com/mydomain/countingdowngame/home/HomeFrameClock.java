package com.mydomain.countingdowngame.home;

import android.animation.ValueAnimator;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

/**
 * Timing for views that animate by redrawing themselves. They only redraw while on screen.
 */
public class HomeFrameClock {
    private long lastFrame;

    public float secondsSinceLastFrame() {
        long now = SystemClock.uptimeMillis();
        // Capped so nothing jumps when returning to the screen
        float seconds = lastFrame == 0 ? 0 : Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;
        return seconds;
    }

    public void scheduleNextFrame(View view) {
        // Stay still if the player has turned off animations on their phone
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()) {
            view.postInvalidateOnAnimation();
        }
    }
}
