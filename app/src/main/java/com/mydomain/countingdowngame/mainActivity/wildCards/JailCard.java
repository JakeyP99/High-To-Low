package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;

/** Shows Get Out of Jail Free being used: it flies out from beside the player's name and is stamped where the glass was. */
class JailCard {
    private static final int FLY_TIME = 650;
    private static final int READING_TIME = 1100;

    static void use(MainActivityGame activity, View icon, Runnable onUsed) {
        View card = activity.findViewById(R.id.jailCard);
        View stamp = activity.findViewById(R.id.jailStamp);
        int[] from = new int[2];
        int[] to = new int[2];
        card.setTranslationX(0);
        card.setTranslationY(0);
        card.setScaleX(1);
        card.setScaleY(1);
        card.setRotationY(0);
        icon.getLocationInWindow(from);
        card.getLocationInWindow(to);

        float startSize = (float) icon.getWidth() / card.getWidth();
        card.setTranslationX(from[0] + icon.getWidth() / 2f - to[0] - card.getWidth() / 2f);
        card.setTranslationY(from[1] + icon.getHeight() / 2f - to[1] - card.getHeight() / 2f);
        card.setScaleX(startSize);
        card.setScaleY(startSize);
        card.setAlpha(1);
        card.setRotationY(-360);
        card.setCameraDistance(9000 * activity.getResources().getDisplayMetrics().density);
        stamp.setAlpha(0);
        icon.setVisibility(View.INVISIBLE); // The card has left its place
        card.setVisibility(View.VISIBLE);

        card.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).rotationY(0).setStartDelay(0).setDuration(FLY_TIME)
                .setInterpolator(new DecelerateInterpolator(1.8f)).withEndAction(() -> {
                    if (activity.isGameClosed()) return;
                    activity.btnUtils.vibrateDevice();
                    stamp.setScaleX(2.6f);
                    stamp.setScaleY(2.6f);
                    stamp.animate().alpha(1).scaleX(1).scaleY(1).setDuration(260).setInterpolator(new OvershootInterpolator(1.5f));
                    disappear(activity, card, onUsed);
                });
    }

    // Shrinks into the middle as the glass comes back together around it
    private static void disappear(MainActivityGame activity, View card, Runnable onUsed) {
        card.postDelayed(() -> {
            if (activity.isGameClosed()) return;
            onUsed.run();
            card.animate().scaleX(0.1f).scaleY(0.1f).alpha(0).rotationY(180).setDuration(450)
                    .setInterpolator(new AccelerateInterpolator()).withEndAction(() -> card.setVisibility(View.INVISIBLE));
        }, READING_TIME);
    }
}
