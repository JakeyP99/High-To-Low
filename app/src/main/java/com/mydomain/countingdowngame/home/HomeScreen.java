package com.mydomain.countingdowngame.home;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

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
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme);
        LayoutInflater inflater = getLayoutInflater();

        View dialogView = inflater.inflate(R.layout.home_screen_choose_mode, null);
        View btnClassic = dialogView.findViewById(R.id.btn_mode_classic);
        View btnHunt = dialogView.findViewById(R.id.btn_mode_class_hunt);
        View btnCrazy = dialogView.findViewById(R.id.btn_mode_crazy);
        View btnQuizRun = dialogView.findViewById(R.id.btn_mode_quiz_run);

        AlertDialog dialog = builder.setView(dialogView).create();

        btnUtils.setButton(btnClassic, () -> {
            Game.getInstance().setGameMode(Game.GameMode.CLASSIC);
            dialog.dismiss();
            gotoPlayerChoice();
        });

        btnUtils.setButton(btnHunt, () -> {
            Game.getInstance().setGameMode(Game.GameMode.CLASS_HUNT);
            dialog.dismiss();
            gotoPlayerChoice();
        });

        btnUtils.setButton(btnCrazy, () -> {
            Game.getInstance().setGameMode(Game.GameMode.CRAZY);
            dialog.dismiss();
            gotoPlayerChoice();
        });

        btnUtils.setButton(btnQuizRun, () -> {
            Game.getInstance().setGameMode(Game.GameMode.QUIZ_RUN);
            dialog.dismiss();
            gotoPlayerChoice();
        });

        dialog.show();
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
