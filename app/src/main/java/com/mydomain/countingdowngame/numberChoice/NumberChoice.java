package com.mydomain.countingdowngame.numberChoice;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivityRoulette.MainActivityRoulette;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import pl.droidsonroids.gif.GifImageView;

/**
 * Picks the starting number, or the number of chambers in Roulette Mode.
 */
public class NumberChoice extends ButtonUtilsActivity {
    private static final int MIN_CHAMBERS = 2; // With only one, the first shot always hits
    private static final int MAX_CHAMBERS = 9;

    private boolean isRoulette;
    private boolean isStartingGame = false;
    private int chosenNumber; // 0 until one is chosen

    private EditText numberField;
    private TextView gameLengthText;
    private GridLayout options;
    private View btnStart;
    private GifImageView muteGif;
    private GifImageView soundGif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.number_choice_main_activity);
        isRoulette = Game.getInstance().isPlayCards();

        muteGif = findViewById(R.id.muteGif);
        soundGif = findViewById(R.id.soundGif);
        numberField = findViewById(R.id.EditTextView_numberchoice);
        gameLengthText = findViewById(R.id.gameLengthTextView);
        options = findViewById(R.id.numberOptions);
        btnStart = findViewById(R.id.btnSubmitNumbers);

        setupAudioManagerForMuteButtons(muteGif, soundGif);
        btnUtils.setStyledButton(btnStart, this::onStartClicked);

        if (isRoulette) {
            setupChambers();
        } else {
            setupNumbers();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        isStartingGame = false;
        AudioManager.updateMuteButton(getMuteSoundState(), muteGif, soundGif);
    }

    //-----------------------------------------------------Setup---------------------------------------------------//

    private void setupNumbers() {
        options.setColumnCount(3);
        addOption("Quick\n10", 10);
        addOption("Normal\n100", 100);
        addOption("Long\n5000", 5000);

        numberField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                // Shrink long numbers so all nine digits fit
                numberField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, Math.min(60f, 300f / Math.max(1, text.length())));
                chooseNumber(text.length() == 0 ? 0 : Integer.parseInt(text.toString()));
            }
        });

        int lastNumber = GeneralSettingsLocalStore.fromContext(this).startingNumber();
        if (lastNumber > 0) {
            showNumber(lastNumber);
        } else {
            chooseNumber(0);
        }
    }

    private void setupChambers() {
        TextView title = findViewById(R.id.TextView_GameTitle);
        title.setText("How many chambers?");
        numberField.setVisibility(View.GONE);
        gameLengthText.setVisibility(View.GONE);

        options.setColumnCount(4);
        for (int chambers = MIN_CHAMBERS; chambers <= MAX_CHAMBERS; chambers++) {
            addOption(String.valueOf(chambers), chambers);
        }

        int lastCount = GeneralSettingsLocalStore.fromContext(this).chamberCount();
        chooseNumber(lastCount >= MIN_CHAMBERS && lastCount <= MAX_CHAMBERS ? lastCount : 0);
    }

    private void addOption(String label, int number) {
        Button option = (Button) getLayoutInflater().inflate(R.layout.number_choice_option, options, false);
        option.setText(label);
        option.setTag(number);

        GridLayout.LayoutParams params = (GridLayout.LayoutParams) option.getLayoutParams();
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); // Equal widths
        btnUtils.setStyledButton(option, () -> onOptionClicked(number));
        options.addView(option);
    }

    //-----------------------------------------------------Choosing---------------------------------------------------//

    private void onOptionClicked(int number) {
        if (isRoulette) {
            chooseNumber(number);
            return;
        }
        hideKeyboard();
        showNumber(number);
    }

    private void showNumber(int number) {
        numberField.setText(String.valueOf(number));
        numberField.setSelection(numberField.length());
    }

    private void chooseNumber(int number) {
        chosenNumber = number;
        boolean isReady = number > 0;
        btnStart.setActivated(isReady);
        btnStart.setEnabled(isReady); // No sound or vibration while it is faint
        gameLengthText.setText(isReady ? "About " + averageRolls(number) + " rolls" : "");

        for (int i = 0; i < options.getChildCount(); i++) {
            View option = options.getChildAt(i);
            option.setActivated(option.getTag().equals(number));
        }
    }

    // Every roll lands anywhere from 0 to the current number, so reaching 0 takes 1 + (1/1 + 1/2 + ... + 1/number)
    // rolls on average. This is the usual shortcut for that sum.
    static long averageRolls(int number) {
        return Math.round(1 + Math.log(number) + 0.5772 + 0.5 / number);
    }

    private void hideKeyboard() {
        numberField.clearFocus();
        InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        keyboard.hideSoftInputFromWindow(numberField.getWindowToken(), 0);
    }

    //-----------------------------------------------------Start Game---------------------------------------------------//

    private void onStartClicked() {
        if (isStartingGame) return;

        isStartingGame = true; // Ignore taps until this screen is shown again
        hideKeyboard();
        GeneralSettingsLocalStore settings = GeneralSettingsLocalStore.fromContext(this);
        if (isRoulette) {
            settings.setChamberCount(chosenNumber);
            startActivity(new Intent(this, MainActivityRoulette.class).putExtra("chamberNumberCount", chosenNumber));
        } else {
            settings.setStartingNumber(chosenNumber);
            gotoGame(chosenNumber);
        }
    }
}
