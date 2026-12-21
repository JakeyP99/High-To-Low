package com.mydomain.countingdowngame.mainActivity.classAbilities;

import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ARCHER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GOBLIN;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SCIENTIST;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SOLDIER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SURVIVOR;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.TROLL;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.WITCH;
import static com.mydomain.countingdowngame.mainActivity.MainActivityGame.drinkNumberCounterInt;
import static com.mydomain.countingdowngame.mainActivity.MainActivityGame.isFirstTurn;
import static com.mydomain.countingdowngame.mainActivity.MainActivityGame.soldierRemoval;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.MainActivityDialog;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PassiveAbilities extends ButtonUtilsActivity {
    private static final List<PassiveMessage> pendingPassiveMessages = new ArrayList<>();
    private static final List<Runnable> pendingActions = new ArrayList<>();
    static Game game = Game.getInstance();
    private static MainActivityGame activity;
    private static boolean goblinTriggeredThisTurn = false;
    private static String gamblerBet = "";

    public static void setActivity(MainActivityGame activityInstance) {
        activity = activityInstance;
    }

    public static void resetStaticState() {
        pendingPassiveMessages.clear();
        pendingActions.clear();
        gamblerBet = "";
        goblinTriggeredThisTurn = false;
    }

    private static void addPassiveMessage(String className, String message) {
        pendingPassiveMessages.add(new PassiveMessage(className, message));
    }

    private static void addPassiveAction(Runnable action) {
        pendingActions.add(action);
    }

    public static void showCombinedPassives() {
        showCombinedPassives(null);
    }

    public static void showCombinedPassives(Runnable onDone) {
        if (pendingPassiveMessages.isEmpty()) {
            runPendingActions(onDone);
            return;
        }

        if (pendingPassiveMessages.size() == 1) {
            PassiveMessage pm = pendingPassiveMessages.get(0);
            activity.mainActivityDialog.showMainDialog(pm.className + "'s Passive:\n\n" + pm.message, () -> {
                pendingPassiveMessages.clear();
                runPendingActions(onDone);
            });
            return;
        }

        activity.mainActivityDialog.showNotificationStackDialog(pendingPassiveMessages, () -> {
            pendingPassiveMessages.clear();
            runPendingActions(onDone);
        });
    }

    private static void runPendingActions(Runnable onDone) {
        List<Runnable> actionsToRun = new ArrayList<>(pendingActions);
        pendingActions.clear();
        for (Runnable action : actionsToRun) {
            action.run();
        }
        if (onDone != null) onDone.run();
    }

    public static void handleWitchPassive(Player currentPlayer) {
        if (!isFirstTurn) {
            if (game.getCurrentNumber() % 2 == 0) {
                addPassiveMessage(WITCH, currentPlayer.getName() + " hand 1 drink.");
                currentPlayer.incrementDrinksHandedOutByWitch(1);
            } else {
                addPassiveMessage(WITCH, currentPlayer.getName() + " take 1 drink.");
                currentPlayer.incrementDrinksTakenByWitch(1);
            }
        }
    }

    public static void handleSoldierPassive() {
        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer == null) return;

        int currentNumber = game.getCurrentNumber();
        int minRange = 10;
        int maxRange = 15;

        if (!isFirstTurn) {
            if (!soldierRemoval && currentNumber >= minRange && currentNumber <= maxRange) {
                soldierRemoval = true;
                addPassiveMessage(SOLDIER, currentPlayer.getName() + " has escaped the game as the soldier.");
                currentPlayer.setRemoved(true);
                addPassiveAction(() -> game.removePlayer(currentPlayer));
            } else if (soldierRemoval && currentNumber >= minRange && currentNumber <= maxRange) {
                addPassiveMessage(SOLDIER, "Sorry " + currentPlayer.getName() + ", a soldier has already escaped the game.");

            }
        }
    }

    public static void handleSurvivorPassive(Player currentPlayer) {
        String drinksText = (drinkNumberCounterInt == 1) ? "drink" : "drinks";
        addPassiveMessage(SURVIVOR, currentPlayer.getName() + " survived, hand out " + drinkNumberCounterInt + " " + drinksText);
    }

    public static void resetGoblinTrigger() {
        goblinTriggeredThisTurn = false;
    }

    public static void checkGoblinPassive(Player wildcardUser, Runnable onDone) {
        if (goblinTriggeredThisTurn || (activity != null && activity.isQuizActiveAbilitySession())) {
            onDone.run();
            return;
        }

        boolean wildcardUserHasGoblinPassive = wildcardUser.getClassChoices().contains(GOBLIN) ||
                (wildcardUser.getClassChoices().contains(ANGRY_JIM) && game.getCurrentNumber() < 50);

        if (wildcardUserHasGoblinPassive) {
            onDone.run();
            return;
        }

        for (Player player : game.getPlayers()) {
            boolean hasGoblinPassive = player.getClassChoices().contains(GOBLIN) ||
                    (player.getClassChoices().contains(ANGRY_JIM) && game.getCurrentNumber() < 50);

            if (hasGoblinPassive && !player.equals(wildcardUser)) {
                addPassiveMessage(GOBLIN, "Drink once for using a wildcard!");
                goblinTriggeredThisTurn = true;
                break;
            }
        }

        showCombinedPassives(onDone);
    }

    public static void handleScientistPassive(Player currentPlayer) {
        if (!isFirstTurn) {
            int currentNumber = game.getCurrentNumber();
            int skipChance = (currentNumber < 10) ? 20 : (currentNumber < 100 ? 15 : 10);
            int chance = new Random().nextInt(100);

            if (chance < skipChance) {
                addPassiveMessage(SCIENTIST, currentPlayer.getName() + "'s turn was skipped.");
                addPassiveAction(currentPlayer::useSkip);
            }
        }
    }

    public static void handleAngryJimPassive(Player currentPlayer) {
        boolean numberBelow50 = game.getCurrentNumber() < 50;
        Player lastPlayer = game.getLastTurnPlayer();
        boolean isFirstAngryJimTurn = lastPlayer == null || !lastPlayer.equals(currentPlayer);

        if (numberBelow50 && isFirstAngryJimTurn) {
            game.updateRepeatingTurns(currentPlayer, 1);
        }

        if (numberBelow50 && game.getNumberWasGenerated()) {
            handleSoldierPassive();
            if (currentPlayer.isRemoved()) return;
            handleArcherPassive(currentPlayer);
            handleWitchPassive(currentPlayer);
            handleScientistPassive(currentPlayer);
        }
    }

    public static void handleArcherPassive(Player currentPlayer) {
        currentPlayer.incrementPassiveAbilityTurnCounter();

        if (currentPlayer.getPassiveAbilityTurnCounter() == 3) {
            currentPlayer.resetPassiveAbilityTurnCounter();
            int chance = new Random().nextInt(100);
            if (chance < 60) {
                activity.updateDrinkNumberCounter(2, true);
                addPassiveMessage(ARCHER, "Drinking number increased by 2!");
            } else {
                activity.updateDrinkNumberCounter(-2, true);
                addPassiveMessage(ARCHER, "Drinking number decreased by 2!");
            }
        }
    }

    public static void handleTrollPassive(Player currentPlayer) {
        if (isFirstTurn) return;

        if (!currentPlayer.isRemoved()) {
            int chance = new Random().nextInt(100);

            if (chance < 10) {
                // THE FEAST (10%)
                for (Player p : game.getPlayers()) {
                    if (!p.equals(currentPlayer)) {
                        p.setClassConsumed(true);
                        p.setWildcardsConsumed(true);
                    }
                }
                addPassiveMessage(TROLL, "The feast! Every other player's class and wildcards are eaten for one turn!");
            } else if (chance < 25) {
                // PERMANENT SCRAP (15%)
                List<Player> targets = new ArrayList<>();
                for (Player p : game.getPlayers()) {
                    if (!p.equals(currentPlayer) && !p.isRemoved() && p.getWildCardAmount() > 0) {
                        targets.add(p);
                    }
                }
                if (!targets.isEmpty()) {
                    Player target = targets.get(new Random().nextInt(targets.size()));
                    target.loseWildCards(1);
                    addPassiveMessage(TROLL, "Greedy Troll! The troll ate one of " + target.getName() + "'s wildcards, and it is gone forever!");
                } else {
                    handleNormalSnack(currentPlayer);
                }
            } else if (chance >= 65) {
                // THE SNACK (35%)
                handleNormalSnack(currentPlayer);
            }
            // 25 to 64 (40%) implicitly does nothing
        }
    }

    public static void characterPassiveClassAffects() {
        Player currentPlayer = game.getCurrentPlayer();
        List<String> classes = currentPlayer.getClassChoices();

        boolean isAngryJimActive = classes.contains(ANGRY_JIM) && game.getCurrentNumber() < 50;

        if (classes.contains(SOLDIER) && game.getNumberWasGenerated() && !isAngryJimActive) {
            handleSoldierPassive();
            // An escaped soldier has no turn, and a queued skip would skip the next player instead
            if (currentPlayer.isRemoved()) return;
        }

        if (classes.contains(WITCH) && game.getNumberWasGenerated() && !isAngryJimActive) {
            handleWitchPassive(currentPlayer);
        }

        if (classes.contains(SCIENTIST) && !isAngryJimActive) {
            handleScientistPassive(currentPlayer);
        }

        if (classes.contains(ANGRY_JIM)) {
            handleAngryJimPassive(currentPlayer);
        }

        if (classes.contains(ARCHER) && !isAngryJimActive) {
            handleArcherPassive(currentPlayer);
        }

        if (classes.contains(TROLL) || isAngryJimActive) {
            handleTrollPassive(currentPlayer);
        }
    }

    private static void handleNormalSnack(Player currentPlayer) {
        List<Player> targets = new ArrayList<>();
        for (Player p : game.getPlayers()) {
            if (!p.equals(currentPlayer) && !p.isRemoved()) {
                targets.add(p);
            }
        }

        if (targets.isEmpty()) return;

        Player target = targets.get(new Random().nextInt(targets.size()));
        int snackType = new Random().nextInt(2);

        switch (snackType) {
            case 0: // Eat Class
                target.setClassConsumed(true);
                break;
            case 1: // Eat Wildcards
                target.setWildcardsConsumed(true);
                break;
        }
    }

    public static void showGamblerBetDialog(Runnable onBetPlaced) {
        View dialogView = activity.getLayoutInflater().inflate(R.layout.game_gambler_over_under, null);
        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView).setCancelable(false).create();

        int currentNumber = game.getCurrentNumber();
        int middle = currentNumber / 2;
        boolean isEven = currentNumber % 2 == 0;
        ((TextView) dialogView.findViewById(R.id.text_over)).setText("Over " + middle);
        ((TextView) dialogView.findViewById(R.id.text_equal)).setText("Exactly " + middle);
        // An odd number has no exact middle, so landing on the rounded one counts as under
        ((TextView) dialogView.findViewById(R.id.text_under)).setText(isEven ? "Under " + middle : middle + " or under");
        dialogView.findViewById(R.id.btn_equal).setVisibility(isEven ? View.VISIBLE : View.GONE);

        Runnable onPicked = () -> {
            dialog.dismiss();
            if (!activity.isGameClosed()) onBetPlaced.run();
        };
        setBetSpot(dialogView, R.id.btn_over, R.id.chip_over, "OVER", 1, onPicked);
        setBetSpot(dialogView, R.id.btn_equal, R.id.chip_equal, "EQUAL", 3, onPicked);
        setBetSpot(dialogView, R.id.btn_under, R.id.chip_under, "UNDER", 1, onPicked);
        dialog.show();
    }

    // The chip slams down on the chosen spot before the roll starts
    private static void setBetSpot(View dialogView, int spotId, int chipId, String bet, int drinks, Runnable onPicked) {
        TextView chip = dialogView.findViewById(chipId);
        chip.setText(String.valueOf(drinks));
        activity.btnUtils.setStyledButton(dialogView.findViewById(spotId), () -> {
            gamblerBet = bet;
            for (int id : new int[]{R.id.btn_over, R.id.btn_equal, R.id.btn_under}) {
                View spot = dialogView.findViewById(id);
                spot.setEnabled(false);
                if (id != spotId) spot.animate().alpha(0.3f).setDuration(150);
            }
            chip.setActivated(true);
            chip.setScaleX(2.2f);
            chip.setScaleY(2.2f);
            chip.animate().scaleX(1).scaleY(1).setDuration(260).setInterpolator(new OvershootInterpolator(3));
            chip.postDelayed(onPicked, 650);
        });
    }

    public static void handleGamblerPassiveResult(int targetNumber) {
        if (gamblerBet.isEmpty()) return;

        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer == null) return;

        int previousNumber = game.getPreviousNumber();
        int middle = previousNumber / 2;
        boolean won = false;
        boolean isEven = previousNumber % 2 == 0;

        if (gamblerBet.equals("OVER") && targetNumber > middle) {
            won = true;
        } else if (gamblerBet.equals("EQUAL") && targetNumber == middle) {
            won = true;
        } else if (gamblerBet.equals("UNDER")) {
            if (isEven) {
                if (targetNumber < middle) won = true;
            } else {
                if (targetNumber <= middle) won = true;
            }
        }

        String message;
        if (won) {
            if (gamblerBet.equals("EQUAL")) {
                message = currentPlayer.getName() + " won their bet! Hand out 3 drinks.";
                currentPlayer.incrementDrinksHandedOutByGambler(3);
            } else {
                message = currentPlayer.getName() + " won their bet! Hand out 1 drink.";
                currentPlayer.incrementDrinksHandedOutByGambler(1);
            }
        } else {
            message = currentPlayer.getName() + " lost their bet! Take 1 drink.";
            currentPlayer.incrementDrinksTakenByGambler(1);
        }

        addPassiveMessage(GAMBLER, message);
        gamblerBet = "";
    }

    private static class PassiveMessage implements MainActivityDialog.NotificationProvider {
        String className;
        String message;

        PassiveMessage(String className, String message) {
            this.className = className;
            this.message = message;
        }

        @Override
        public String getTitle() {
            return className + "'s Passive";
        }

        @Override
        public String getMessage() {
            return message;
        }
    }
}
