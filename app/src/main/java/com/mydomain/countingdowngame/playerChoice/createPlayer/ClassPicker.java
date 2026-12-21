package com.mydomain.countingdowngame.playerChoice.createPlayer;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import java.util.List;
import java.util.function.Consumer;

/**
 * A page with every class, then a page with the abilities of the one that was tapped.
 */
public class ClassPicker {
    private static final int CLASSES_PER_ROW = 3;

    private final ButtonUtilsActivity activity;
    private final Consumer<CharacterClassStore> onChosen;
    private final AlertDialog dialog;
    private final View view;
    private final LinearLayout list;
    private final View details;

    public ClassPicker(ButtonUtilsActivity activity, List<CharacterClassStore> classes, Consumer<CharacterClassStore> onChosen) {
        this.activity = activity;
        this.onChosen = onChosen;
        view = activity.getLayoutInflater().inflate(R.layout.player_choice_class_picker, null);
        list = view.findViewById(R.id.classList);
        details = view.findViewById(R.id.classDetails);
        dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(view).create();

        LinearLayout row = null;
        for (int i = 0; i < classes.size(); i++) {
            if (i % CLASSES_PER_ROW == 0) row = addRow();
            addClass(row, classes.get(i));
        }

        activity.btnUtils.setStyledButton(view.findViewById(R.id.btnBackToClasses), this::showList);
        dialog.setOnKeyListener((d, key, event) -> {
            if (key != KeyEvent.KEYCODE_BACK || details.getVisibility() != View.VISIBLE) return false;
            if (event.getAction() == KeyEvent.ACTION_UP) showList();
            return true;
        });
    }

    public void show() {
        dialog.show();
    }

    public boolean isShowing() {
        return dialog.isShowing();
    }

    //-----------------------------------------------------Every Class---------------------------------------------------//

    private LinearLayout addRow() {
        LinearLayout row = new LinearLayout(activity);
        row.setWeightSum(CLASSES_PER_ROW);
        row.setGravity(Gravity.CENTER_HORIZONTAL); // Centres the last row when it isn't full
        row.setBaselineAligned(false);
        list.addView(row);
        return row;
    }

    private void addClass(LinearLayout row, CharacterClassStore characterClass) {
        View tile = activity.getLayoutInflater().inflate(R.layout.player_choice_class_tile, row, false);
        tile.<ImageView>findViewById(R.id.classTileIcon).setImageResource(characterClass.getImageResource());
        setText(tile, R.id.classTileName, characterClass.getClassName());
        boolean hasAbilities = !CharacterClassDescriptions.NO_CLASS.equals(characterClass.getClassName());
        activity.btnUtils.setStyledButton(tile, () -> {
            if (hasAbilities) showDetails(characterClass);
            else confirm(characterClass);
        });
        row.addView(tile);
    }

    private void showList() {
        details.setVisibility(View.GONE);
        list.setVisibility(View.VISIBLE);
        slideIn(list, -40, 0);
    }

    private void confirm(CharacterClassStore characterClass) {
        if (!dialog.isShowing()) return; // Ignore a double tap
        dialog.dismiss();
        onChosen.accept(characterClass);
    }

    //-----------------------------------------------------One Class---------------------------------------------------//

    private void showDetails(CharacterClassStore characterClass) {
        if (details.getVisibility() == View.VISIBLE) return; // Two classes tapped at once
        list.setVisibility(View.INVISIBLE); // Still there, so the popup doesn't shrink
        details.setVisibility(View.VISIBLE);

        ImageView image = view.findViewById(R.id.classImage);
        image.setImageResource(characterClass.getImageResource());
        setText(view, R.id.className, characterClass.getClassName());
        View active = view.findViewById(R.id.classActive);
        View passive = view.findViewById(R.id.classPassive);
        fillAbility(active, R.drawable.class_active_icon, "Active", characterClass.getCharacterActiveDescriptions(), characterClass.getCooldown());
        fillAbility(passive, R.drawable.class_passive_icon, "Passive", characterClass.getCharacterPassiveDescriptions(), 0);
        TextView confirmButton = view.findViewById(R.id.btnConfirmClass);
        confirmButton.setText("Play as " + characterClass.getClassName());
        activity.btnUtils.setStyledButton(confirmButton, () -> confirm(characterClass));

        // The class jumps onto the stage, the ring spins, then the abilities slide in
        image.setScaleX(0.4f);
        image.setScaleY(0.4f);
        image.animate().scaleX(1).scaleY(1).setDuration(350).setInterpolator(new OvershootInterpolator(2.5f));
        View ring = view.findViewById(R.id.classRing);
        ring.setRotation(0);
        ring.animate().rotation(180).setDuration(700).setInterpolator(new DecelerateInterpolator(2));
        slideIn(active, 40, 60);
        slideIn(passive, 40, 130);
    }

    private static void fillAbility(View ability, int icon, String label, String description, int cooldown) {
        ability.<ImageView>findViewById(R.id.abilityIcon).setImageResource(icon);
        setText(ability, R.id.abilityLabel, label);
        setText(ability, R.id.abilityDescription, description);
        setText(ability, R.id.abilityCooldown, cooldown + " turn cooldown");
        ability.findViewById(R.id.abilityCooldown).setVisibility(cooldown > 0 ? View.VISIBLE : View.GONE);
    }

    private void slideIn(View part, int distance, long delay) {
        part.setAlpha(0);
        part.setTranslationX(distance * activity.getResources().getDisplayMetrics().density);
        part.animate().alpha(1).translationX(0).setStartDelay(delay).setDuration(220).setInterpolator(new DecelerateInterpolator());
    }

    private static void setText(View parent, int textViewId, String text) {
        parent.<TextView>findViewById(textViewId).setText(text);
    }
}
