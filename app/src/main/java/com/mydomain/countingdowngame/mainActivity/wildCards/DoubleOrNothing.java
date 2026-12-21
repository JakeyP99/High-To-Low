package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.app.AlertDialog;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.utils.PopupFrame;

import java.util.Random;

/** Asks a loser holding the power-up whether to use it, then tosses a coin: one side clears the drinks, one doubles them. */
public class DoubleOrNothing {
    private final MainActivityGame activity;
    private final Runnable onDone;
    private final PopupFrame popup;
    private final AlertDialog dialog;
    private final CoinView coin;
    private final TextView message;
    private final int drinks = MainActivityGame.drinkNumberCounterInt;
    private boolean isTossed;

    private DoubleOrNothing(MainActivityGame activity, Runnable onDone) {
        this.activity = activity;
        this.onDone = onDone;
        popup = (PopupFrame) activity.getLayoutInflater().inflate(R.layout.game_double_or_nothing, null);
        dialog = createDialog(activity, popup);
        coin = popup.findViewById(R.id.coin);
        message = popup.findViewById(R.id.toss_message);

        coin.setSides("0", String.valueOf(drinks * 2));
        message.setText("Drink nothing, or drink " + drinks * 2 + "?");

        coin.setOnClickListener(v -> toss()); // The button gives the click and vibration
        activity.btnUtils.setButton(popup.findViewById(R.id.btn_toss), this::toss);
        activity.btnUtils.setButton(popup.findViewById(R.id.btn_finish), this::finish);
    }

    public static void show(MainActivityGame activity, Runnable onDone) {
        View offer = activity.getLayoutInflater().inflate(R.layout.game_double_or_nothing_offer, null);
        AlertDialog dialog = createDialog(activity, offer);
        int drinks = MainActivityGame.drinkNumberCounterInt;
        ((TextView) offer.findViewById(R.id.offer_text)).setText(
                "Toss a coin for a 50/50 chance to drink nothing, or drink " + drinks * 2 + " instead of " + drinks + ".");
        setAnswer(activity, dialog, offer.findViewById(R.id.btn_yes), () -> tossCoin(activity, onDone));
        setAnswer(activity, dialog, offer.findViewById(R.id.btn_no), onDone);
        dialog.show();
    }

    private static void setAnswer(MainActivityGame activity, AlertDialog dialog, View button, Runnable action) {
        activity.btnUtils.setButton(button, () -> {
            if (!dialog.isShowing()) return; // Ignore a double tap
            dialog.dismiss();
            action.run();
        });
    }

    private static void tossCoin(MainActivityGame activity, Runnable onDone) {
        DoubleOrNothing game = new DoubleOrNothing(activity, onDone);
        game.dialog.show();
        game.coin.showOff();
    }

    private static AlertDialog createDialog(MainActivityGame activity, View view) {
        return new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(view).setCancelable(false).create();
    }

    private void toss() {
        if (isTossed) return;
        isTossed = true;
        popup.findViewById(R.id.btn_toss).setVisibility(View.INVISIBLE);
        message.setText("");
        boolean isDouble = new Random().nextBoolean();
        coin.toss(isDouble, () -> showResult(isDouble));
    }

    private void showResult(boolean isDouble) {
        MainActivityGame.drinkNumberCounterInt = isDouble ? drinks * 2 : 0;
        message.setText(isDouble ? "Double! " + drinks * 2 + " drinks!" : "Nothing! Not a drop!");
        message.setTextSize(26);
        popIn(message);
        popIn(coin);
        popup.findViewById(R.id.btn_finish).setVisibility(View.VISIBLE);
        activity.btnUtils.vibrateDevice();
        if (isDouble) {
            popup.shake();
            return;
        }
        AudioManager.getInstance().playConfettiSound(activity);
        PopupFrame.throwConfetti(coin);
    }

    private void popIn(View view) {
        view.setScaleX(1.25f);
        view.setScaleY(1.25f);
        view.animate().scaleX(1).scaleY(1).setDuration(350).setInterpolator(new OvershootInterpolator(3));
    }

    private void finish() {
        if (!dialog.isShowing()) return; // Ignore a double tap
        dialog.dismiss();
        onDone.run();
    }
}
