package com.mydomain.countingdowngame.home;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;

import com.mydomain.countingdowngame.wildCards.api.RiddleSessionManager;
import com.mydomain.countingdowngame.wildCards.api.TriviaSessionManager;

import io.github.muddz.styleabletoast.StyleableToast;
import pl.droidsonroids.gif.GifImageView;

public class HomeScreen extends playerChoiceComplimentary {

    private GifImageView muteGif;
    private GifImageView soundGif;
    private GifImageView drinkGif;
    private GifImageView infoGif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home_screen_main_activity);

        initViews();
        setupAudioManagerForMuteButtons(muteGif, soundGif);
        setupButtons();
        setupDrinkGif();

        // Preload trivia questions from API
        TriviaSessionManager.getInstance().preloadQuestions(20);
        RiddleSessionManager.getInstance().preloadRiddles(10);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioManager.updateMuteButton(getMuteSoundState(), muteGif, soundGif);
    }

    private void initViews() {
        muteGif = findViewById(R.id.muteGif);
        soundGif = findViewById(R.id.soundGif);
        drinkGif = findViewById(R.id.drinkGif);
        infoGif = findViewById(R.id.informationGif);
    }

    private void setupButtons() {
        setGameButton(R.id.quickplay, false);
        setGameButton(R.id.playCards, true);

        btnUtils.setButton(findViewById(R.id.btn_settings), this::gotoSettings);
        btnUtils.setButton(findViewById(R.id.button_Statistics), this::gotoStatistics);
        btnUtils.setButton(infoGif, this::gotoInstructions);
    }

    private void setGameButton(int buttonId, boolean playCards) {
        View button = findViewById(buttonId);
        btnUtils.setButton(button, () -> {
            Game.getInstance().setPlayCards(playCards);
            if (playCards) {
                gotoPlayerChoice();
            } else {
                showGameModeDialog();
            }
        });
    }

    private void showGameModeDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.home_screen_choose_mode, null);
        AlertDialog dialog = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme).setView(dialogView).create();
        GridLayout grid = dialogView.findViewById(R.id.modeGrid);

        addModeCard(grid, dialog, Game.GameMode.CLASSIC, R.drawable.selection, "Standard", "Everyone picks\na class");
        addModeCard(grid, dialog, Game.GameMode.CLASS_HUNT, R.drawable.target, "Class Hunt", "Win a class\nas you play");
        addModeCard(grid, dialog, Game.GameMode.CRAZY, R.drawable.crazy, "Crazy", "Keep stacking\nclasses");
        addModeCard(grid, dialog, Game.GameMode.QUIZ_RUN, R.drawable.question, "Quiz Run", "Answer right\nor roll");

        dialog.show();
    }

    private void addModeCard(GridLayout grid, AlertDialog dialog, Game.GameMode mode, int icon, String name, String description) {
        View card = getLayoutInflater().inflate(R.layout.home_screen_mode_card, grid, false);
        card.<ImageView>findViewById(R.id.modeIcon).setImageResource(icon);
        card.<TextView>findViewById(R.id.modeName).setText(name);
        card.<TextView>findViewById(R.id.modeDescription).setText(description);

        GridLayout.LayoutParams params = (GridLayout.LayoutParams) card.getLayoutParams();
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); // Equal widths
        params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL); // Equal heights in a row

        btnUtils.setStyledButton(card, () -> {
            Game.getInstance().setGameMode(mode);
            dialog.dismiss();
            gotoPlayerChoice();
        });

        // Pop in one after another
        card.setAlpha(0);
        card.setScaleX(0.8f);
        card.setScaleY(0.8f);
        card.animate().alpha(1).scaleX(1).scaleY(1).setDuration(220).setStartDelay(60L * grid.getChildCount());
        grid.addView(card);
    }

    private void setupDrinkGif() {
        CountdownWheelView countdownWheel = findViewById(R.id.countdownWheel);
        drinkGif.setOnClickListener(v -> {
            countdownWheel.spin();
            if (!getMuteSoundState()) {
                AudioManager.getInstance().playNextSong();
            }
        });

        drinkGif.setOnLongClickListener(v -> {
            if (!getMuteSoundState()) {
                toggleSoundEffects();
                return true;
            }
            return false; // no action when muted
        });
    }


    private void toggleSoundEffects() {
        GeneralSettingsLocalStore settings = GeneralSettingsLocalStore.fromContext(this);
        boolean regularSound = settings.shouldPlayRegularSound();

        settings.setShouldPlayRegularSound(!regularSound);
        btnUtils.playSoundEffects();
        btnUtils.vibrateDevice();

        String message = regularSound ? "Burp sound effects activated!" : "Bop sound effects activated!";

        StyleableToast.makeText(this, message, R.style.newToast).show();
    }

}
