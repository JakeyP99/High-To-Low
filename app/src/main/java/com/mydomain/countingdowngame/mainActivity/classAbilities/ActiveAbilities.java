package com.mydomain.countingdowngame.mainActivity.classAbilities;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.mydomain.countingdowngame.R.id.editCurrentNumberTextView;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ARCHER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GOBLIN;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.QUIZ_MAGICIAN;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SCIENTIST;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SOLDIER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SURVIVOR;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.TROLL;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.WITCH;
import static com.mydomain.countingdowngame.mainActivity.MainActivityGame.drinkNumberCounterInt;
import static com.mydomain.countingdowngame.mainActivity.MainActivityGame.isFirstTurn;
import static com.mydomain.countingdowngame.mainActivity.classAbilities.RuneTracingView.generateRandomRune;

import android.app.AlertDialog;
import android.graphics.Path;
import android.os.CountDownTimer;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.mainActivity.wildCards.PowerUps;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;
import com.mydomain.countingdowngame.wildCards.api.RiddleSessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;


public class ActiveAbilities extends ButtonUtilsActivity {
    static Game game = Game.getInstance();
    private static MainActivityGame activity;
    private static boolean startMiniGame = false;

    public static void setActivity(MainActivityGame activityInstance) {
        activity = activityInstance;
    }

    public static void resetStaticState() {
        startMiniGame = false;
    }


    static void hideAbilityButton() {
        if (activity != null) {
            View btnClassAbility = activity.findViewById(R.id.btnClassAbility);
            if (btnClassAbility != null) {
                btnClassAbility.setVisibility(View.GONE);
            }
        }
    }

    public static void handleScientistClass() {
        LayoutInflater inflater = activity.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.game_scientist_change_number, null);

        EditText editCurrentNumberText = dialogView.findViewById(editCurrentNumberTextView);
        Button submitButton = dialogView.findViewById(R.id.btn_submit);

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.GamePopupTheme);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        activity.btnUtils.setButton(submitButton, () -> {
            try {
                String userInput = editCurrentNumberText.getText().toString();
                int newNumber = Integer.parseInt(userInput);
                if (newNumber > 999999999) {
                    activity.displayToastMessage("That number was too high!");
                } else if (newNumber == 0) {
                    activity.displayToastMessage("You cannot choose 0 as your number.");
                } else {

                    Player currentPlayer = game.getCurrentPlayer();

                    Game.getInstance().setCurrentNumber(newNumber);
                    markAbilityUsed(SCIENTIST, currentPlayer);
                    MainActivityGame.updateNumber(newNumber);
                    AudioManager.getInstance().playSoundEffects(activity, SCIENTIST);
                    dialog.dismiss(); // Close the dialog on success
                    hideAbilityButton();
                }
            } catch (NumberFormatException e) {
                activity.displayToastMessage("Invalid number input");
            }
        });

        dialog.show();
    }

    public static void handleSoldierClass(Player currentPlayer) {
        if (!isFirstTurn) {
            if (game.getCurrentNumber() <= 10) {
                markAbilityUsed(SOLDIER, currentPlayer);
                game.updateRepeatingTurns(currentPlayer, 1);
                MainActivityGame.soldierActiveTurns = 2;
                activity.renderPlayerUI(true); // Same turn, so don't re-run turn start effects
                activity.updateDrinkNumberCounter(4, true);
                AudioManager.getInstance().playSoundEffects(activity, SOLDIER);
                hideAbilityButton();
            } else {
                activity.displayToastMessage("The +4 ability can only be activated when the number is below 10.");
            }
        } else {
            activity.displayToastMessage("Cannot activate on the first turn.");

        }
    }

    public static void handleQuizMagicianClass(Player currentPlayer) {
        markAbilityUsed(QUIZ_MAGICIAN, currentPlayer);
        activity.startQuizMagicianActiveSession();
        AudioManager.getInstance().playSoundEffects(activity, QUIZ_MAGICIAN);
        hideAbilityButton();
    }

    public static void handleGoblinClass(Player currentPlayer) {
        if (currentPlayer.getWildCardAmount() <= 0) {
            Toast.makeText(activity, "You need at least one wildcard to sacrifice!", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Player> eligiblePlayers = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            if (!player.equals(currentPlayer) && player.getWildCardAmount() > 0) {
                eligiblePlayers.add(player);
            }
        }

        if (eligiblePlayers.isEmpty()) {
            Toast.makeText(activity, "All other players have no wildcards", Toast.LENGTH_SHORT).show();
            return;
        }

        Player randomPlayer = eligiblePlayers.get(new Random().nextInt(eligiblePlayers.size()));
        int wildcardsBefore = randomPlayer.getWildCardAmount();
        randomPlayer.removeWildCard(randomPlayer, 2);

        int wildcardsLeft = randomPlayer.getWildCardAmount();
        String lostText = wildcardsBefore - wildcardsLeft == 1 ? "one wildcard" : "two wildcards";
        String wildcardText = wildcardsLeft == 0 ? "no more wildcards" : (wildcardsLeft == 1 ? "1 wildcard left" : wildcardsLeft + " wildcards left");

        activity.mainActivityDialog.showMainDialog(GOBLIN + "'s Active: \n\n" + randomPlayer.getName() + " lost " + lostText + ".\n\n" + randomPlayer.getName() + " now has " + wildcardText + ".");
        currentPlayer.loseWildCards(1);
        markAbilityUsed(GOBLIN, currentPlayer);
        activity.renderPlayerUI(true);
        AudioManager.getInstance().playSoundEffects(activity, GOBLIN);
        hideAbilityButton();
    }

    public static void handleAngryJimClass(Player currentPlayer) {
        Player randomPlayer = game.getRandomPlayerExcludingCurrent();
        if (randomPlayer == null) {
            activity.displayToastMessage("There is no one else left to target!");
            return;
        }
        game.updateRepeatingTurns(randomPlayer, 1);
        activity.mainActivityDialog.showMainDialog(ANGRY_JIM + "'s Active: \n\n" + randomPlayer.getName() + " must repeat their turn.");
        markAbilityUsed(ANGRY_JIM, currentPlayer);
        AudioManager.getInstance().playSoundEffects(activity, ANGRY_JIM);
        hideAbilityButton();
    }

    public static void handleSurvivorClass(Player currentPlayer) {
        if (Game.getInstance().getCurrentNumber() > 1) {
            halveCurrentNumber();
            markAbilityUsed(SURVIVOR, currentPlayer);
            AudioManager.getInstance().playSoundEffects(activity, SURVIVOR);
            hideAbilityButton();
        }
    }

    public static void halveCurrentNumber() {
        int currentNumber = game.getCurrentNumber();
        int updatedNumber = Math.max(currentNumber / 2, 1);
        MainActivityGame.updateNumber(updatedNumber);
    }

    public static void handleArcherClass(Player currentPlayer) {
        if (drinkNumberCounterInt >= 2) {
            activity.mainActivityDialog.showMainDialog(ARCHER + "'s Active: \n\n" + currentPlayer.getName() + " hand out two drinks!");
            markAbilityUsed(ARCHER, currentPlayer);
            activity.updateDrinkNumberCounter(-2, true);
            AudioManager.getInstance().playSoundEffects(activity, ARCHER);
            hideAbilityButton();
        }
    }
    //-----------------------------------------------------Troll---------------------------------------------------//

    public static void handleTrollClass(Player currentPlayer) {
        List<Player> players = game.getPlayers();
        List<Player> targets = new ArrayList<>();

        if (players.size() <= 2) {
            for (Player p : players) {
                if (!p.equals(currentPlayer)) {
                    targets.add(p);
                }
            }
        } else {
            List<Player> others = new ArrayList<>(players);
            others.remove(currentPlayer);
            Random r = new Random();
            targets.add(others.remove(r.nextInt(others.size())));
            targets.add(others.remove(r.nextInt(others.size())));
        }

        if (targets.isEmpty()) return;

        showTrollRiddleDialog(currentPlayer, targets);
        AudioManager.getInstance().playSoundEffects(activity, TROLL);
        hideAbilityButton();
    }

    /**
     * The classes a player could still be awarded.
     */
    public static List<String> getAwardableClasses(Player player) {
        String[] allPossibleClasses = {
                CharacterClassDescriptions.ANGRY_JIM, CharacterClassDescriptions.ARCHER, CharacterClassDescriptions.GAMBLER, CharacterClassDescriptions.GOBLIN, CharacterClassDescriptions.QUIZ_MAGICIAN,
                CharacterClassDescriptions.SCIENTIST, CharacterClassDescriptions.SOLDIER, CharacterClassDescriptions.SURVIVOR, CharacterClassDescriptions.TROLL, CharacterClassDescriptions.WITCH
        };

        boolean quizzesEnabled = GeneralSettingsLocalStore.fromContext(activity).isQuizActivated();
        List<String> currentClasses = player.getClassChoices();
        List<String> availableClasses = new ArrayList<>();
        for (String c : allPossibleClasses) {
            if (QUIZ_MAGICIAN.equals(c) && !quizzesEnabled) continue;
            if (!currentClasses.contains(c)) {
                availableClasses.add(c);
            }
        }
        return availableClasses;
    }

    public static void awardRandomClass(Player player) {
        List<String> availableClasses = getAwardableClasses(player);
        if (availableClasses.isEmpty()) return;

        String chosenClass = availableClasses.get(new Random().nextInt(availableClasses.size()));

        if (game.getGameMode() == Game.GameMode.CRAZY) {
            player.addClassChoice(chosenClass);
        } else {
            player.setClassChoice(chosenClass);
        }

        player.setUsedActiveAbility(false);
        player.setJustUsedActiveAbility(false);
        AbilityComplimentary.assignActiveAbilityCooldown(player);

        activity.mainActivityDialog.showMainDialog("Class Obtained \n\n" + player.getName() + " obtained the " + chosenClass + " Class!");
    }


    private static void showTrollRiddleDialog(Player currentPlayer, List<Player> targets) {
        String[] riddle = getRandomRiddle();
        View dialogView = inflateTrollDialog();

        // Step 1 UI
        View step1 = dialogView.findViewById(R.id.step1_container);
        TextView targetsTv = dialogView.findViewById(R.id.troll_targets);
        TextView riddleTv = dialogView.findViewById(R.id.troll_riddle_text);
        Button btnReveal = dialogView.findViewById(R.id.btn_reveal_answer);

        // Step 2 UI
        View step2 = dialogView.findViewById(R.id.step2_container);
        TextView answerTv = dialogView.findViewById(R.id.troll_answer_text);
        Button btnPlayer1Correct = dialogView.findViewById(R.id.btn_player1_correct);
        Button btnPlayer2Correct = dialogView.findViewById(R.id.btn_player2_correct);
        Button btnBothWrong = dialogView.findViewById(R.id.btn_both_wrong);

        setupTrollDialogInitialState(targets, riddle, targetsTv, riddleTv, answerTv, btnPlayer1Correct, btnPlayer2Correct, btnBothWrong);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> {
            targetsTv.setSelected(true);
            targetsTv.requestFocus();
        });

        activity.btnUtils.setButton(btnReveal, () -> {
            step1.setVisibility(GONE);
            step2.setVisibility(VISIBLE);
            btnPlayer1Correct.postDelayed(() -> {
                btnPlayer1Correct.setSelected(true);
                btnPlayer1Correct.requestFocus();
            }, 100);
            if (targets.size() > 1) {
                btnPlayer2Correct.postDelayed(() -> {
                    btnPlayer2Correct.setSelected(true);
                    btnPlayer2Correct.requestFocus();
                }, 100);
            }
        });

        setupTrollResultButtons(dialog, currentPlayer, targets, btnPlayer1Correct, btnPlayer2Correct, btnBothWrong);

        dialog.show();
    }

    private static String[] getRandomRiddle() {
        String[] apiRiddle = RiddleSessionManager.getInstance().getNextRiddle();
        if (apiRiddle != null) {
            return apiRiddle;
        }

        String[][] riddlePool = {
                {"I speak without a mouth and hear without ears. I have no body, but I come alive with wind. What am I?", "Echo"},
                {"You measure my life in hours and I serve you by expiring. I'm quick when I'm thin and slow when I'm fat. The wind is my enemy.", "Candle"},
                {"I have cities, but no houses. I have mountains, but no trees. I have water, but no fish. What am I?", "Map"},
                {"What is seen in the middle of March and April that can’t be seen at the beginning or end of either month?", "The Letter R"},
                {"You see a boat filled with people. It has not sunk, but when you look again you don’t see a single person on the boat. Why?", "Married"},
                {"What has keys, but no locks; space, but no room; and you can enter, but never leave?", "Keyboard"},
                {"I have branches, but no fruit, trunk or leaves. What am I?", "Bank"},
                {"What can travel around the world while staying in a corner?", "Stamp"},
                {"What has a neck but no head?", "Bottle"},
                {"The more of this there is, the less you see. What is it?", "Darkness"}};
        return riddlePool[new Random().nextInt(riddlePool.length)];
    }

    private static View inflateTrollDialog() {
        return activity.getLayoutInflater().inflate(R.layout.game_troll_active_riddle, null);
    }

    private static void setupTrollDialogInitialState(List<Player> targets, String[] riddle, TextView targetsTv, TextView riddleTv, TextView answerTv, Button btnP1, Button btnP2, Button btnNone) {
        riddleTv.setText(riddle[0]);
        answerTv.setText(riddle[1]);

        String targetNames = targets.size() == 1 ? targets.get(0).getName() : targets.get(0).getName() + " & " + targets.get(1).getName();
        targetsTv.setText("This riddle is for: " + targetNames);

        btnP1.setText(targets.get(0).getName());

        if (targets.size() > 1) {
            btnP2.setText(targets.get(1).getName());
        } else {
            btnP2.setVisibility(GONE);
            btnNone.setText("No one!");
        }
    }

    private static void setupTrollResultButtons(AlertDialog dialog, Player currentPlayer, List<Player> targets, Button btnP1, Button btnP2, Button btnNone) {
        activity.btnUtils.setButton(btnP1, () -> {
            dialog.dismiss();
            finalizeTrollResult(currentPlayer, targets.get(0), targets.size() > 1 ? targets.get(1) : null);
        });

        activity.btnUtils.setButton(btnP2, () -> {
            dialog.dismiss();
            finalizeTrollResult(currentPlayer, targets.get(1), targets.get(0));
        });

        activity.btnUtils.setButton(btnNone, () -> {
            dialog.dismiss();
            markAbilityUsed(TROLL, currentPlayer);
            String description = targets.size() == 1
                    ? targets.get(0).getName() + " failed! Take 3 drinks."
                    : "Both failed! " + targets.get(0).getName() + " and " + targets.get(1).getName() + " take 3 drinks.";
            activity.mainActivityDialog.showDialog("Troll's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
        });
    }

    private static void finalizeTrollResult(Player troll, Player winner, Player loser) {
        markAbilityUsed(TROLL, troll);
        String description;
        if (winner != null && loser != null) {
            description = winner.getName() + " was safe! " + loser.getName() + " take 3 drinks.";
            activity.mainActivityDialog.showDialog("Troll's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
        } else if (winner != null) {
            description = winner.getName() + " answered correctly! Safe!";
            activity.mainActivityDialog.showDialog("Troll's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
        }
    }

    private static void flashButton(View view) {
        view.animate().alpha(1.0f).setDuration(200).withEndAction(() -> view.animate().alpha(0.4f).setDuration(200).start()).start();
    }

    //-----------------------------------------------------Witch---------------------------------------------------//

    public static void handleWitchClass(Player currentPlayer) {
        Random random = new Random();
        int gameChoice = random.nextInt(3);
        AudioManager.getInstance().playSoundEffects(activity, WITCH);

        if (gameChoice == 0) {
            handleWitchMathGame(currentPlayer);
        } else if (gameChoice == 1) {
            handleWitchMemoryGame(currentPlayer);
        } else {
            handleWitchRuneGame(currentPlayer);
        }

        hideAbilityButton();
    }

    //-----------------------------------------------------Witch Math---------------------------------------------------//

    private static void handleWitchMathGame(Player currentPlayer) {
        markAbilityUsed(WITCH, currentPlayer);

        int[] problem = generateMathProblem();
        int correctAnswer = problem[2];

        View dialogView = createMathDialog();
        TextView mathProblemTv = dialogView.findViewById(R.id.math_problem);
        ProgressBar timerProgress = dialogView.findViewById(R.id.timer_progress);
        EditText answerEt = dialogView.findViewById(R.id.math_answer);
        Button actionBtn = dialogView.findViewById(R.id.btn_action);

        answerEt.setVisibility(GONE);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        final boolean[] started = {false};
        final CountDownTimer[] timer = new CountDownTimer[1];

        activity.btnUtils.setButton(actionBtn, () -> {
            if (!started[0]) {
                startWitchMathMiniGame(started, actionBtn, answerEt, mathProblemTv, problem, timerProgress, timer, dialog, currentPlayer);
            } else {
                handleMathAnswerSubmission(answerEt, timer, dialog, currentPlayer, correctAnswer);
            }
        });

        dialog.show();
    }

    private static int[] generateMathProblem() {
        Random random = new Random();
        int num1 = random.nextInt(90) + 10;
        int num2 = random.nextInt(90) + 10;
        return new int[]{num1, num2, num1 * num2};
    }

    private static View createMathDialog() {
        LayoutInflater inflater = activity.getLayoutInflater();
        return inflater.inflate(R.layout.game_witch_potion_math, null);
    }

    private static void startWitchMathMiniGame(boolean[] started, Button actionBtn, EditText answerEt, TextView mathProblemTv, int[] problem, ProgressBar timerProgress, CountDownTimer[] timer, AlertDialog dialog, Player currentPlayer) {
        answerEt.setVisibility(VISIBLE);
        answerEt.setEnabled(true);
        answerEt.requestFocus();
        started[0] = true;
        actionBtn.setText("Submit");
        startMiniGame = true;

        mathProblemTv.setText(problem[0] + " x " + problem[1] + " = ?");
        timerProgress.setVisibility(VISIBLE);

        timer[0] = new CountDownTimer(15000, 50) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerProgress.setProgress((int) millisUntilFinished);
            }

            @Override
            public void onFinish() {
                timerProgress.setProgress(0);
                dialog.dismiss();
                processPotionResult(currentPlayer, -1, problem[2]);
            }
        }.start();
    }

    private static void handleMathAnswerSubmission(EditText answerEt, CountDownTimer[] timer, AlertDialog dialog, Player currentPlayer, int correctAnswer) {
        String input = answerEt.getText().toString();
        if (input.isEmpty()) return;

        try {
            int userAnswer = Integer.parseInt(input);
            if (timer[0] != null) timer[0].cancel();
            dialog.dismiss();
            processPotionResult(currentPlayer, userAnswer, correctAnswer);
        } catch (NumberFormatException ignored) {
        }
    }


    private static void processPotionResult(Player player, int userAnswer, int correctAnswer) {
        player.setUsedActiveAbility(true);
        String description;

        if (userAnswer == -1) {
            description = "Time's up! The potion exploded. \n\n" + player.getName() + " take 2 drinks!";
            activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
            player.incrementDrinksTakenByWitch(2);
            return;
        }

        if (userAnswer == correctAnswer) {
            description = "PERFECT! \n\n" + player.getName() + " is now immune to landing on 0 once!";
            activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
            PowerUps.gainImmunity(player);
            return;
        }

        int difference = Math.abs(userAnswer - correctAnswer);
        double percentageOff = ((double) difference / correctAnswer) * 100;

        if (percentageOff <= 5) {
            description = "Close enough (Within 5%)! Correct was " + correctAnswer + ".\n\n" + player.getName() + " hand out 3 drinks!";
            player.incrementDrinksHandedOutByWitch(3);
        } else if (percentageOff <= 10) {
            description = "Not bad (Within 10%)! Correct was " + correctAnswer + ".\n\n" + player.getName() + " hand out 2 drinks!";
            player.incrementDrinksHandedOutByWitch(2);
        } else if (percentageOff <= 20) {
            description = "Not bad (Within 20%)! Correct was " + correctAnswer + ".\n\n" + player.getName() + " hand out 1 drink!";
            player.incrementDrinksHandedOutByWitch(1);
        } else {
            description = "Way off! Correct was " + correctAnswer + ".\n\n" + player.getName() + " take 2 drinks!";
            player.incrementDrinksTakenByWitch(2);
        }

        activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);

    }


    //-----------------------------------------------------Witch Rune Game---------------------------------------------------//

    private static void handleWitchRuneGame(Player currentPlayer) {
        markAbilityUsed(WITCH, currentPlayer);
        LayoutInflater inflater = activity.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.game_witch_potion_rune, null);

        RuneTracingView runeView = dialogView.findViewById(R.id.rune_tracing_view);
        Button actionBtn = dialogView.findViewById(R.id.btn_action);
        TextView statusTv = dialogView.findViewById(R.id.rune_status);

        // Initial State: Empty board
        final Path[] targetRune = {generateRandomRune()};
        runeView.setDrawingEnabled(false);
        actionBtn.setText("Start");
        statusTv.setText("Study the magical rune!");

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        final boolean[] canSubmit = {false};

        activity.btnUtils.setButton(actionBtn, () -> {
            if (!canSubmit[0]) {
                // Phase 1: Memorize (Rune visible for 3s)
                actionBtn.setEnabled(false);
                actionBtn.setAlpha(0.5f);
                actionBtn.setText("Watch...");
                runeView.setRune(targetRune[0]);
                runeView.setDrawingEnabled(false);
                statusTv.setText("Memorize the rune!");

                new Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    if (dialog.isShowing()) {
                        // Phase 2: Draw from memory (Rune hidden)
                        canSubmit[0] = true;
                        runeView.hideTargetRune();
                        runeView.setDrawingEnabled(true);
                        actionBtn.setEnabled(true);
                        actionBtn.setAlpha(1.0f);
                        actionBtn.setText("Cast Spell");
                        statusTv.setText("Now draw it from memory!");
                    }
                }, 3000);
            } else {
                // Phase 3: Submission
                float similarity = runeView.calculateSimilarity();
                dialog.dismiss();
                processRuneResult(currentPlayer, similarity);
            }
        });

        dialog.show();
    }


    private static void processRuneResult(Player player, float similarity) {
        String description;
        if (similarity >= 95) {
            description = "Perfect Cast (" + String.format("%.1f", similarity) + "%)! \n\n" + player.getName() + " is now immune to landing on 0 once!";
            PowerUps.gainImmunity(player);
        } else if (similarity >= 80) {
            description = "Strong Spell (" + String.format("%.1f", similarity) + "%)! \n\n" + player.getName() + " hand out 3 drinks!";
            player.incrementDrinksHandedOutByWitch(3);
        } else if (similarity >= 60) {
            description = "Weak Spell (" + String.format("%.1f", similarity) + "%)! \n\n" + player.getName() + " hand out 1 drink.";
            player.incrementDrinksHandedOutByWitch(1);
        } else {
            description = "Fumbled the Spell (" + String.format("%.1f", similarity) + "%)! \n\n" + player.getName() + " take 2 drinks!";
            player.incrementDrinksTakenByWitch(2);
        }
        activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
    }

    //-----------------------------------------------------Witch Memory---------------------------------------------------//

    private static void handleWitchMemoryGame(Player currentPlayer) {
        markAbilityUsed(WITCH, currentPlayer);
        View dialogView = createMemoryDialog();
        TextView statusTv = dialogView.findViewById(R.id.memory_status);
        TextView timerTv = dialogView.findViewById(R.id.memory_timer);
        View[] buttons = getMemoryButtons(dialogView);
        AlertDialog dialog = showMemoryDialog(dialogView);
        List<Integer> sequence = generateInitialSequence();
        List<Integer> playerSequence = new ArrayList<>();
        int[] score = {0};
        boolean[] isPlayerTurn = {false};

        Button btnStart = dialogView.findViewById(R.id.btn_start);

        activity.btnUtils.setButton(btnStart, () -> {
            btnStart.setVisibility(GONE);
            startMiniGame = true;
            CountDownTimer timer = startMemoryTimer(dialog, timerTv, currentPlayer, score);
            setupMemoryButtons(buttons, sequence, playerSequence, score, isPlayerTurn, statusTv, dialog, currentPlayer, timer);
            startNextRound(sequence, playerSequence, buttons, statusTv, isPlayerTurn);
            timer.start();
        });
    }

    private static View createMemoryDialog() {
        LayoutInflater inflater = activity.getLayoutInflater();
        return inflater.inflate(R.layout.game_witch_potion_memory, null);
    }

    private static AlertDialog showMemoryDialog(View view) {
        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(view).setCancelable(false).create();
        dialog.show();
        return dialog;
    }

    private static View[] getMemoryButtons(View view) {
        return new View[]{view.findViewById(R.id.btn_red), view.findViewById(R.id.btn_blue), view.findViewById(R.id.btn_green), view.findViewById(R.id.btn_yellow)};
    }

    private static List<Integer> generateInitialSequence() {
        List<Integer> sequence = new ArrayList<>();
        Random random = new Random();
        for (int i = 0; i < 3; i++) {
            sequence.add(random.nextInt(4));
        }
        return sequence;
    }

    private static CountDownTimer startMemoryTimer(AlertDialog dialog, TextView timerTv, Player currentPlayer, int[] score) {
        return new CountDownTimer(300000, 1000) {
            @Override
            public void onTick(long millis) {
                timerTv.setText("Score: " + score[0]);
            }

            @Override
            public void onFinish() {
                dialog.dismiss();
                processMemoryResult(currentPlayer, score[0]);
            }

        };
    }

    private static void processMemoryResult(Player currentPlayer, int score) {
        String description;
        if (score < 2) {
            description = "Failed! The potion turned into sludge (Score: " + score + ").\n\n" + currentPlayer.getName() + " take 2 drinks!";
            currentPlayer.incrementDrinksTakenByWitch(2);
        } else if (score <= 4) {
            description = "Weak Potion (Score: " + score + ")!\n\n" + currentPlayer.getName() + " hand out 1 drink.";
            currentPlayer.incrementDrinksHandedOutByWitch(1);
        } else if (score <= 6) {
            description = "Strong Potion (Score: " + score + ")!\n\n" + currentPlayer.getName() + " hand out 3 drinks!";
            currentPlayer.incrementDrinksHandedOutByWitch(3);
        } else {
            description = "GODLIKE BREW! (Score: " + score + ")!\n\n" + currentPlayer.getName() + " is immune to landing on 0 once!";
            PowerUps.gainImmunity(currentPlayer);
        }
        activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
    }

    private static void setupMemoryButtons(View[] buttons, List<Integer> sequence, List<Integer> playerSequence, int[] score, boolean[] playerTurn, TextView status, AlertDialog dialog, Player player, CountDownTimer timer) {

        for (int i = 0; i < buttons.length; i++) {
            int index = i;
            buttons[i].setOnClickListener(v -> {
                if (!playerTurn[0]) return;
                flashButton(buttons[index]);
                playerSequence.add(index);

                if (playerSequence.size() > sequence.size()) return;

                boolean correct = sequence.get(playerSequence.size() - 1).equals(index);

                if (!correct) {
                    timer.cancel(); // Otherwise onFinish applies the result a second time
                    dialog.dismiss();
                    processMemoryResult(player, score[0]);
                    return;
                }

                if (playerSequence.size() == sequence.size()) {
                    playerTurn[0] = false; // Prevent further clicks until next round starts
                    score[0]++;
                    new Handler(android.os.Looper.getMainLooper()).postDelayed(() -> startNextRound(sequence, playerSequence, buttons, status, playerTurn), 500);
                }

            });
        }
    }

    private static void startNextRound(List<Integer> sequence, List<Integer> playerSequence, View[] buttons, TextView status, boolean[] playerTurn) {
        playerTurn[0] = false;
        playerSequence.clear();

        int newLength = sequence.size() + 1;
        sequence.clear();
        Random random = new Random();
        for (int i = 0; i < newLength; i++) {
            sequence.add(random.nextInt(4));
        }

        status.setText("Watch carefully!");
        playSequence(sequence, buttons, status, playerTurn);
    }

    private static void playSequence(List<Integer> sequence, View[] buttons, TextView status, boolean[] playerTurn) {
        Handler handler = new Handler(android.os.Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            int step = 0;

            @Override
            public void run() {
                if (step < sequence.size()) {
                    flashButton(buttons[sequence.get(step)]);
                    step++;
                    handler.postDelayed(this, 600);

                } else {
                    status.setText("Your turn! Repeat it!");
                    playerTurn[0] = true;
                }
            }
        }, 1000);
    }

    //-----------------------------------------------------Gambler---------------------------------------------------//
    public static void handleGamblerClass() {

        List<Player> opponents = game.getPlayers().stream().filter(p -> !p.equals(game.getCurrentPlayer())).collect(Collectors.toList());

        if (opponents.size() == 1) {
            showGamblerGameSelection(opponents.get(0));
            return;
        }

        showOpponentDialog(opponents);
    }

    private static void showOpponentDialog(List<Player> opponents) {
        activity.mainActivityDialog.showOpponentDialog("Pick your rival", opponents, ActiveAbilities::showGamblerGameSelection);
    }

    private static void showGamblerGameSelection(Player opponent) {
        new GamblerGames(activity, game.getCurrentPlayer(), opponent).chooseGame();
    }

    public static void activateActiveAbility() {
        Player currentPlayer = game.getCurrentPlayer();
        List<String> availableClasses = getAvailableAbilities(currentPlayer);

        if (availableClasses.size() > 1) {
            showActiveAbilitySelector(currentPlayer, availableClasses);
        } else if (availableClasses.size() == 1) {
            triggerSpecificActiveAbility(availableClasses.get(0), currentPlayer);
        }
    }

    public static List<String> getAvailableAbilities(Player player) {
        List<String> available = new ArrayList<>();
        if (player.getUsedActiveAbility()) return available;

        for (String classChoice : player.getClassChoices()) {
            if (isAbilityAvailable(player, classChoice)) {
                available.add(classChoice);
            }
        }
        return available;
    }

    public static boolean isAbilityAvailable(Player player, String classChoice) {
        if (CharacterClassDescriptions.NO_CLASS.equals(classChoice)) return false;
        if (player.getClassCooldown(classChoice) > 0) return false;
        // These need another player to target
        if (ANGRY_JIM.equals(classChoice) || GAMBLER.equals(classChoice) || TROLL.equals(classChoice)) {
            return game.getPlayerAmount() > 1;
        }
        if (ARCHER.equals(classChoice)) return drinkNumberCounterInt >= 2;
        if (SOLDIER.equals(classChoice)) return !isFirstTurn && game.getCurrentNumber() <= 10;
        if (QUIZ_MAGICIAN.equals(classChoice)) return player.getWildCardAmount() >= 1;
        if (SURVIVOR.equals(classChoice)) return game.getCurrentNumber() > 1;
        if (GOBLIN.equals(classChoice)) {
            boolean othersHaveWildcards = false;
            for (Player p : game.getPlayers()) {
                if (!p.equals(player) && p.getWildCardAmount() > 0) {
                    othersHaveWildcards = true;
                    break;
                }
            }
            return othersHaveWildcards && player.getWildCardAmount() >= 1;
        }
        return true; // Default for others like Scientist, Witch, etc.
    }

    public static void updateClassAbilityButton(Player currentPlayer) {
        View btnClassAbility = activity.findViewById(R.id.btnClassAbility);
        if (MainActivityGame.soldierActiveTurns > 0 || Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            btnClassAbility.setVisibility(View.GONE);
            return;
        }

        TextView labelAbilityTitle = activity.findViewById(R.id.labelAbilityTitle);
        TextView labelAbilityCooldown = activity.findViewById(R.id.labelAbilityCooldown);
        ImageView iconAbility = activity.findViewById(R.id.iconAbility);

        labelAbilityCooldown.setVisibility(View.GONE);

        if (currentPlayer.isClassConsumed()) {
            List<String> available = getAvailableAbilities(currentPlayer);
            if (available.isEmpty()) {
                btnClassAbility.setVisibility(View.GONE);
            } else {
                btnClassAbility.setVisibility(View.VISIBLE);
                labelAbilityTitle.setText("The Troll ate your active!");
                iconAbility.setImageResource(R.drawable.eat);
                btnClassAbility.setEnabled(false);
                btnClassAbility.setAlpha(0.5f);
            }
            return;
        }

        btnClassAbility.setEnabled(true);
        btnClassAbility.setAlpha(1.0f);
        List<String> availableClasses = getAvailableAbilities(currentPlayer);

        if (availableClasses.isEmpty()) {
            showCooldown(currentPlayer, btnClassAbility, labelAbilityTitle, labelAbilityCooldown, iconAbility);
            return;
        }

        if (availableClasses.size() > 1) {
            labelAbilityTitle.setText("Choose an ability");
            iconAbility.setImageResource(R.drawable.swissarmyknife);
        } else {
            String classChoice = availableClasses.get(0);
            labelAbilityTitle.setText(getClassActiveButtonText(classChoice));
            iconAbility.setImageResource(com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary.getClassIcon(classChoice));
        }

        btnClassAbility.setVisibility(View.VISIBLE);
    }

    // Fades the card with the turns left on it, or hides it if no ability is coming back
    private static void showCooldown(Player player, View card, TextView title, TextView badge, ImageView icon) {
        String nextClass = null;
        for (String classChoice : player.getClassChoices()) {
            int turns = player.getClassCooldown(classChoice);
            boolean comesBack = AbilityComplimentary.getClassCooldown(classChoice) < AbilityComplimentary.ONCE_PER_GAME;
            if (turns > 0 && comesBack && (nextClass == null || turns < player.getClassCooldown(nextClass))) {
                nextClass = classChoice;
            }
        }
        if (nextClass == null) {
            card.setVisibility(View.GONE);
            return;
        }

        int turns = player.getClassCooldown(nextClass);
        title.setText(getClassActiveButtonText(nextClass));
        badge.setText(turns == 1 ? "1 turn" : turns + " turns");
        badge.setVisibility(View.VISIBLE);
        icon.setImageResource(com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary.getClassIcon(nextClass));
        card.setVisibility(View.VISIBLE);
        card.setEnabled(false);
        card.setAlpha(0.5f);
    }

    public static String getClassActiveButtonText(String classChoice) {
        if (classChoice == null) return "";
        switch (classChoice) {
            case ARCHER:
                return CharacterClassDescriptions.archerActiveButtonText;
            case WITCH:
                return CharacterClassDescriptions.witchActiveButtonText;
            case SCIENTIST:
                return CharacterClassDescriptions.scientistActiveButtonText;
            case SOLDIER:
                return CharacterClassDescriptions.soldierActiveButtonText;
            case QUIZ_MAGICIAN:
                return CharacterClassDescriptions.quizMagicianActiveButtonText;
            case SURVIVOR:
                return CharacterClassDescriptions.survivorActiveButtonText;
            case ANGRY_JIM:
                return CharacterClassDescriptions.angryJimActiveButtonText;
            case GOBLIN:
                return CharacterClassDescriptions.goblinActiveButtonText;
            case GAMBLER:
                return CharacterClassDescriptions.gamblerActiveButtonText;
            case TROLL:
                return CharacterClassDescriptions.trollActiveButtonText;
            default:
                return "";
        }
    }

    private static void showActiveAbilitySelector(Player currentPlayer, List<String> classes) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.GamePopupTheme);
        LayoutInflater inflater = activity.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.game_grid_selection_dialog, null); // Reuse opponent layout (it's a grid/list)
        TextView titleTextView = dialogView.findViewById(R.id.title_text_view);
        titleTextView.setText("Choose an ability");

        RecyclerView recyclerView = dialogView.findViewById(R.id.listViewOpponents);
        recyclerView.setLayoutManager(new androidx.recyclerview.widget.GridLayoutManager(activity, 2));

        AlertDialog dialog = builder.setView(dialogView).create();

        // Create a simple adapter for ability selection
        recyclerView.setAdapter(new RecyclerView.Adapter<AbilityVH>() {
            @androidx.annotation.NonNull
            @Override
            public AbilityVH onCreateViewHolder(@androidx.annotation.NonNull android.view.ViewGroup parent, int viewType) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.game_gambler_player_choice_adaptor, parent, false);
                return new AbilityVH(v);
            }

            @Override
            public void onBindViewHolder(@androidx.annotation.NonNull AbilityVH holder, int position) {
                String className = classes.get(position);
                holder.name.setText(className);
                holder.desc.setText(getClassActiveButtonText(className));

                holder.name.postDelayed(() -> holder.name.setSelected(true), 1000);
                holder.desc.postDelayed(() -> holder.desc.setSelected(true), 1000);

                holder.icon.setImageResource(com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary.getClassIcon(className));

                holder.itemView.setOnClickListener(v -> {
                    dialog.dismiss();
                    triggerSpecificActiveAbility(className, currentPlayer);
                });
            }

            @Override
            public int getItemCount() {
                return classes.size();
            }
        });

        dialog.show();
    }

    private static void triggerSpecificActiveAbility(String className, Player currentPlayer) {
        switch (className) {
            case SCIENTIST:
                handleScientistClass();
                break;
            case ARCHER:
                handleArcherClass(currentPlayer);
                break;
            case WITCH:
                handleWitchClass(currentPlayer);
                break;
            case SOLDIER:
                handleSoldierClass(currentPlayer);
                break;
            case QUIZ_MAGICIAN:
                handleQuizMagicianClass(currentPlayer);
                break;
            case SURVIVOR:
                handleSurvivorClass(currentPlayer);
                break;
            case GOBLIN:
                handleGoblinClass(currentPlayer);
                break;
            case ANGRY_JIM:
                handleAngryJimClass(currentPlayer);
                break;
            case GAMBLER:
                handleGamblerClass();
                break;
            case TROLL:
                handleTrollClass(currentPlayer);
                break;
        }
    }

    static void markAbilityUsed(String className, Player player) {
        player.setUsedActiveAbility(true);
        player.setClassCooldown(className, AbilityComplimentary.getClassCooldown(className));
    }

    static class AbilityVH extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView name, desc;

        AbilityVH(View v) {
            super(v);
            icon = v.findViewById(R.id.playerPhotoImageView);
            name = v.findViewById(R.id.playerNameTextView);
            desc = v.findViewById(R.id.playerClassTextView);
        }
    }
}
