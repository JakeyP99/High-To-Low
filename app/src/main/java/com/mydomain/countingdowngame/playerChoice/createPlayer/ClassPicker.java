package com.mydomain.countingdowngame.playerChoice.createPlayer;

import android.app.AlertDialog;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import java.util.List;
import java.util.function.Consumer;

/**
 * A character select screen: the chosen class on a stage with its abilities, and a portrait of every class to pick from.
 */
public class ClassPicker {
    private final ButtonUtilsActivity activity;
    private final AlertDialog dialog;
    private final View view;
    private final GridLayout grid;
    private CharacterClassStore chosenClass;

    public ClassPicker(ButtonUtilsActivity activity, List<CharacterClassStore> classes, Consumer<CharacterClassStore> onChosen) {
        this.activity = activity;
        view = activity.getLayoutInflater().inflate(R.layout.player_choice_class_picker, null);
        grid = view.findViewById(R.id.classGrid);
        dialog = new AlertDialog.Builder(activity, R.style.CustomAlertDialogTheme).setView(view).create();

        for (CharacterClassStore characterClass : classes) {
            addPortrait(characterClass);
        }
        choose(classes.get(0));
        View confirmButton = view.findViewById(R.id.btnConfirmClass);
        confirmButton.setActivated(true); // A class is always chosen, so never faint
        activity.btnUtils.setStyledButton(confirmButton, () -> {
            if (!dialog.isShowing()) return; // Ignore a double tap
            dialog.dismiss();
            onChosen.accept(chosenClass);
        });
    }

    public void show() {
        dialog.show();
    }

    public boolean isShowing() {
        return dialog.isShowing();
    }

    private void addPortrait(CharacterClassStore characterClass) {
        // A plain ImageView shows the GIFs as still pictures, so only the class on the stage moves
        ImageView portrait = (ImageView) activity.getLayoutInflater().inflate(R.layout.player_choice_class_tile, grid, false);
        portrait.setImageResource(characterClass.getImageResource());
        portrait.setContentDescription(characterClass.getClassName());
        portrait.setTag(characterClass);

        GridLayout.LayoutParams params = (GridLayout.LayoutParams) portrait.getLayoutParams();
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, GridLayout.CENTER, 1f); // Spread out evenly
        activity.btnUtils.setStyledButton(portrait, () -> {
            if (characterClass != chosenClass) choose(characterClass);
        });
        grid.addView(portrait);
    }

    private void choose(CharacterClassStore characterClass) {
        chosenClass = characterClass;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View portrait = grid.getChildAt(i);
            boolean isChosen = portrait.getTag() == characterClass;
            portrait.setActivated(isChosen);
            portrait.animate().scaleX(isChosen ? 1.12f : 1).scaleY(isChosen ? 1.12f : 1).setDuration(150);
        }

        boolean hasClass = !CharacterClassDescriptions.NO_CLASS.equals(characterClass.getClassName());
        ImageView image = view.findViewById(R.id.classImage);
        image.setImageResource(characterClass.getImageResource());
        setText(view, R.id.className, characterClass.getClassName());
        setText(view, R.id.classQuote, characterClass.getQuote());
        setText(view, R.id.btnConfirmClass, hasClass ? "Play as " + characterClass.getClassName() : "Play without a class");

        View active = view.findViewById(R.id.classActive);
        View passive = view.findViewById(R.id.classPassive);
        showAbility(active, hasClass, R.drawable.class_active_icon, "Active", characterClass.getCharacterActiveDescriptions(), characterClass.getCooldown());
        showAbility(passive, hasClass, R.drawable.class_passive_icon, "Passive", characterClass.getCharacterPassiveDescriptions(), 0);

        // The class jumps onto the stage, the ring spins, then the abilities slide in
        image.setScaleX(0.4f);
        image.setScaleY(0.4f);
        image.animate().scaleX(1).scaleY(1).setDuration(350).setInterpolator(new OvershootInterpolator(2.5f));
        View ring = view.findViewById(R.id.classRing);
        ring.setRotation(0);
        ring.animate().rotation(180).setDuration(700).setInterpolator(new DecelerateInterpolator(2));
        slideIn(active, 60);
        slideIn(passive, 130);
    }

    private void showAbility(View card, boolean isVisible, int icon, String label, String description, int cooldown) {
        card.setVisibility(isVisible ? View.VISIBLE : View.INVISIBLE);
        if (!isVisible) return;

        card.<ImageView>findViewById(R.id.abilityIcon).setImageResource(icon);
        setText(card, R.id.abilityLabel, label);
        setText(card, R.id.abilityDescription, description);
        setText(card, R.id.abilityCooldown, cooldown + " turn cooldown");
        card.findViewById(R.id.abilityCooldown).setVisibility(cooldown > 0 ? View.VISIBLE : View.GONE);
    }

    private void slideIn(View card, long delay) {
        card.setAlpha(0);
        card.setTranslationX(40 * activity.getResources().getDisplayMetrics().density);
        card.animate().alpha(1).translationX(0).setStartDelay(delay).setDuration(220).setInterpolator(new DecelerateInterpolator());
    }

    private static void setText(View parent, int textViewId, String text) {
        parent.<TextView>findViewById(textViewId).setText(text);
    }
}
