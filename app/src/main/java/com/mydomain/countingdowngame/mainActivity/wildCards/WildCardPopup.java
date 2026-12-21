package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.utils.PopupFrame;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

/** A wildcard, which ends on a big result. Quiz, task and truth each fill in the front. */
abstract class WildCardPopup {
    private static final int STAMP_TIME = 900;

    final MainActivityGame activity;
    final WildCardProperties card;
    final PopupFrame popup;
    final TextView text;
    private final AlertDialog dialog;
    private final Runnable onContinue;

    WildCardPopup(MainActivityGame activity, WildCardProperties card, int frontLayout, int icon, Runnable onContinue) {
        this.activity = activity;
        this.card = card;
        this.onContinue = onContinue;
        popup = (PopupFrame) activity.getLayoutInflater().inflate(R.layout.game_wildcard, null);
        popup.setIcon(icon);
        activity.getLayoutInflater().inflate(frontLayout, find(R.id.wildcardFront), true);
        text = find(R.id.textView_WildText);
        text.setText(card.getWildCard());
        dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(popup).setCancelable(false).create();
    }

    final <T extends View> T find(int id) {
        return popup.findViewById(id);
    }

    void show() {
        dialog.show();
    }

    void close() {
        dialog.dismiss();
    }

    /** Closes the card and carries on with the game. */
    void finish(boolean isQuizCorrect) {
        if (!dialog.isShowing()) return; // Ignore a double tap
        dialog.dismiss();
        activity.setWasQuizCorrect(isQuizCorrect);
        onContinue.run();
    }

    void later(int delay, Runnable action) {
        popup.postDelayed(() -> {
            if (dialog.isShowing() && !activity.isGameClosed()) action.run();
        }, delay);
    }

    static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    static void popIn(View view, int delay) {
        view.setAlpha(0);
        view.setScaleX(0.4f);
        view.setScaleY(0.4f);
        view.animate().alpha(1).scaleX(1).scaleY(1).setStartDelay(delay).setDuration(300).setInterpolator(new OvershootInterpolator(2));
    }

    //-----------------------------------------------------Endings---------------------------------------------------//

    /** Swaps the front for a few big words, keeping the card the same size. */
    void showResult(String title, String big, boolean isQuizCorrect) {
        find(R.id.wildcardFront).setVisibility(View.INVISIBLE);
        find(R.id.wildcardResult).setVisibility(View.VISIBLE);
        ((TextView) find(R.id.resultTitle)).setText(title);
        TextView words = find(R.id.resultBig);
        words.setText(big);
        popIn(words, 0);
        activity.btnUtils.setStyledButton(find(R.id.btnBackWildCard), () -> finish(isQuizCorrect));
    }

    void showDrinks(String title, int drinks, boolean isGiven, boolean isQuizCorrect) {
        showResult(title, (isGiven ? "Give " : "Drink ") + drinks, isQuizCorrect);
        DrinkGlassesView glasses = find(R.id.resultGlasses);
        show(glasses, true);
        glasses.pour(drinks, isGiven);
    }

    /** Slams a word onto the card, then carries on. */
    void stampAndFinish(String word) {
        disable(find(R.id.wildcardFront));
        TextView stamp = find(R.id.wildcardStamp);
        stamp.setText(word);
        stamp.setVisibility(View.VISIBLE);
        stamp.setAlpha(0);
        stamp.setScaleX(2.6f);
        stamp.setScaleY(2.6f);
        stamp.animate().alpha(1).scaleX(1).scaleY(1).setDuration(260).setInterpolator(new OvershootInterpolator(1.5f));
        later(STAMP_TIME, () -> finish(false));
    }

    private static void disable(View view) {
        view.setEnabled(false);
        if (!(view instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) disable(((ViewGroup) view).getChildAt(i));
    }
}
