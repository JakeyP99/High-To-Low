package com.mydomain.countingdowngame.mainActivity.classAbilities;

import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;

import android.app.AlertDialog;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.utils.PopupFrame;

import java.util.Random;

/**
 * The Gambler's active: bet some drinks, then play one of three card games against another player.
 */
class GamblerGames {
    private static final int[] CHIP_IDS = {R.id.btn_bet_1, R.id.btn_bet_2, R.id.btn_bet_3, R.id.btn_bet_4, R.id.btn_bet_5};

    private final MainActivityGame activity;
    private final Player gambler;
    private final Player opponent;
    private final Random random = new Random();
    private int bet;

    // The card table, shared by all three games
    private View table;
    private View choices;
    private View finishButton;
    private TextView message;
    private TextView gamblerDrinks;
    private TextView opponentDrinks;
    private PlayingCardView gamblerCard;
    private PlayingCardView opponentCard;
    private final TextView[] choiceButtons = new TextView[3];

    GamblerGames(MainActivityGame activity, Player gambler, Player opponent) {
        this.activity = activity;
        this.gambler = gambler;
        this.opponent = opponent;
    }

    //-----------------------------------------------------Setting Up---------------------------------------------------//

    void chooseGame() {
        View view = activity.getLayoutInflater().inflate(R.layout.game_gambler_game_selection, null);
        showPlayers(view);
        setBet(view, 1);
        for (int i = 0; i < CHIP_IDS.length; i++) {
            int drinks = i + 1;
            activity.btnUtils.setStyledButton(view.findViewById(CHIP_IDS[i]), () -> setBet(view, drinks));
        }

        AlertDialog dialog = createDialog(view, true);
        setGame(view, R.id.btn_high_card, dialog, this::playHighCardDuel);
        setGame(view, R.id.btn_the_odds, dialog, this::playHigherOrLower);
        setGame(view, R.id.btn_red_black, dialog, this::playRedOrBlack);
        dialog.show();
    }

    private void setBet(View view, int drinks) {
        bet = drinks;
        for (int i = 0; i < CHIP_IDS.length; i++) {
            boolean isChosen = i + 1 == drinks;
            View chip = view.findViewById(CHIP_IDS[i]);
            chip.setActivated(isChosen);
            chip.animate().scaleX(isChosen ? 1.15f : 1).scaleY(isChosen ? 1.15f : 1).setDuration(200)
                    .setInterpolator(new OvershootInterpolator(4));
        }
        ((TextView) view.findViewById(R.id.bet_text)).setText("Bet " + countDrinks(drinks));
    }

    private void setGame(View view, int buttonId, AlertDialog dialog, Runnable game) {
        activity.btnUtils.setStyledButton(view.findViewById(buttonId), () -> {
            ActiveAbilities.hideAbilityButton();
            dialog.dismiss();
            AudioManager.getInstance().playSoundEffects(activity, GAMBLER);
            game.run();
        });
    }

    private void openTable(String title) {
        table = activity.getLayoutInflater().inflate(R.layout.game_gambler_table, null);
        showPlayers(table);
        ((TextView) table.findViewById(R.id.table_title)).setText(title);
        choices = table.findViewById(R.id.choices);
        finishButton = table.findViewById(R.id.btn_finish);
        message = table.findViewById(R.id.table_message);
        gamblerDrinks = table.findViewById(R.id.gambler_drinks);
        opponentDrinks = table.findViewById(R.id.opponent_drinks);
        gamblerCard = table.findViewById(R.id.gambler_card);
        opponentCard = table.findViewById(R.id.opponent_card);
        choiceButtons[0] = table.findViewById(R.id.choice_1);
        choiceButtons[1] = table.findViewById(R.id.choice_2);
        choiceButtons[2] = table.findViewById(R.id.choice_3);

        AlertDialog dialog = createDialog(table, false);
        activity.btnUtils.setStyledButton(finishButton, () -> {
            dialog.dismiss();
            ActiveAbilities.markAbilityUsed(GAMBLER, gambler);
            ActiveAbilities.updateClassAbilityButton(gambler);
            AudioManager.getInstance().playSoundEffects(activity, GAMBLER);
        });
        dialog.show();
    }

    private AlertDialog createDialog(View view, boolean isCancelable) {
        return new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(view).setCancelable(isCancelable).create();
    }

    private void showPlayers(View view) {
        MainActivityGame.showPhoto(view.findViewById(R.id.gambler_photo), gambler);
        MainActivityGame.showPhoto(view.findViewById(R.id.opponent_photo), opponent);
        ((TextView) view.findViewById(R.id.gambler_name)).setText(gambler.getName());
        ((TextView) view.findViewById(R.id.opponent_name)).setText(opponent.getName());
    }

    //-----------------------------------------------------High Card Duel---------------------------------------------------//

    private void playHighCardDuel() {
        openTable("High Card Duel");
        message.setText("Flip your cards!");
        int gamblerValue = random.nextInt(12) + 2; // 2 to King
        int opponentValue;
        do {
            opponentValue = random.nextInt(12) + 2;
        } while (opponentValue == gamblerValue);

        boolean gamblerWon = gamblerValue > opponentValue;
        setDuelCard(gamblerCard, opponentCard, gamblerValue, gamblerWon);
        setDuelCard(opponentCard, gamblerCard, opponentValue, gamblerWon);
    }

    private void setDuelCard(PlayingCardView card, PlayingCardView otherCard, int value, boolean gamblerWon) {
        activity.btnUtils.setStyledButton(card, () -> {
            card.setEnabled(false);
            card.flipTo(getCardName(value), random.nextBoolean(), () -> {
                if (!otherCard.isFaceUp()) return;
                payUp(gamblerWon, bet);
                showResult(gamblerWon, (gamblerWon ? gambler : opponent).getName() + " wins!\n"
                        + (gamblerWon ? opponent : gambler).getName() + " takes " + countDrinks(bet) + ".");
            });
        });
    }

    //-----------------------------------------------------Higher or Lower---------------------------------------------------//

    private void playHigherOrLower() {
        openTable("Higher or Lower");
        message.setText(opponent.getName() + "'s card, from 1 to 10, is...");
        int baseValue = random.nextInt(7) + 2; // 2 to 8
        gamblerCard.showFace(getCardName(baseValue), random.nextBoolean());

        // Guessing against the odds wins more and loses less
        int adjustment = Integer.compare(baseValue, 5);
        setHigherOrLowerChoice(0, "Higher", 1, baseValue, bet + adjustment, bet - adjustment);
        setHigherOrLowerChoice(1, "Equal", 0, baseValue, bet + 1, bet - 2);
        setHigherOrLowerChoice(2, "Lower", -1, baseValue, bet - adjustment, bet + adjustment);
        choices.setVisibility(View.VISIBLE);
    }

    private void setHigherOrLowerChoice(int index, String name, int guess, int baseValue, int win, int lose) {
        int winDrinks = Math.max(1, win);
        int loseDrinks = Math.max(1, lose);
        choiceButtons[index].setText(name + "\nWin " + winDrinks + "\nLose " + loseDrinks);
        activity.btnUtils.setStyledButton(choiceButtons[index], () -> {
            pickChoice(index);
            int value = random.nextInt(10) + 1;
            opponentCard.flipTo(getCardName(value), random.nextBoolean(), () -> {
                boolean isCorrect = Integer.compare(value, baseValue) == guess;
                int drinks = isCorrect ? winDrinks : loseDrinks;
                payUp(isCorrect, drinks);
                showResult(isCorrect, (isCorrect ? "Correct!\n" + opponent.getName() : "Wrong!\n" + gambler.getName())
                        + " takes " + countDrinks(drinks) + ".");
            });
        });
    }

    //-----------------------------------------------------Red or Black---------------------------------------------------//

    // The drinks start with the gambler, and each right guess passes one to the opponent
    private void playRedOrBlack() {
        openTable("Red or Black");
        opponentCard.setVisibility(View.GONE);
        choiceButtons[2].setVisibility(View.GONE);
        choiceButtons[0].setTextColor(activity.getColor(R.color.reddark));
        choiceButtons[0].setText("Red");
        choiceButtons[1].setText("Black");
        choices.setVisibility(View.VISIBLE);
        showDrinks(gamblerDrinks, bet);
        startRound(bet);
    }

    private void startRound(int drinksLeft) {
        message.setText("Pick a colour!");
        setColourChoice(0, true, drinksLeft);
        setColourChoice(1, false, drinksLeft);
    }

    private void setColourChoice(int index, boolean guessedRed, int drinksLeft) {
        choiceButtons[index].setEnabled(true);
        choiceButtons[index].animate().alpha(1).setDuration(150);
        activity.btnUtils.setStyledButton(choiceButtons[index], () -> {
            pickChoice(index);
            boolean isRed = random.nextBoolean();
            int value = random.nextInt(13) + 1;
            gamblerCard.flipTo(value == 1 ? "A" : getCardName(value), isRed, () -> {
                if (guessedRed == isRed) {
                    passDrink(drinksLeft - 1);
                } else {
                    loseRedOrBlack(drinksLeft);
                }
            });
        });
    }

    private void passDrink(int drinksLeft) {
        opponent.incrementDrinksTakenByGambler(1);
        gambler.incrementDrinksHandedOutByGambler(1);
        showDrinks(gamblerDrinks, drinksLeft);
        showDrinks(opponentDrinks, bet - drinksLeft);
        PopupFrame.throwConfetti(gamblerCard);
        table.postDelayed(() -> {
            if (drinksLeft == 0) {
                showResult(true, "Perfect win!\n" + opponent.getName() + " takes " + countDrinks(bet) + ".");
            } else {
                gamblerCard.flipFaceDown();
                startRound(drinksLeft);
            }
        }, 1300);
    }

    private void loseRedOrBlack(int drinksLeft) {
        gambler.incrementDrinksTakenByGambler(drinksLeft);
        int passed = bet - drinksLeft;
        String text = "Wrong!\n" + gambler.getName() + " takes " + countDrinks(drinksLeft) + ".";
        if (passed > 0) text += "\n" + opponent.getName() + " takes " + countDrinks(passed) + ".";
        showResult(false, text);
    }

    //-----------------------------------------------------Results---------------------------------------------------//

    private void payUp(boolean gamblerWon, int drinks) {
        if (gamblerWon) {
            opponent.incrementDrinksTakenByGambler(drinks);
            gambler.incrementDrinksHandedOutByGambler(drinks);
        } else {
            gambler.incrementDrinksTakenByGambler(drinks);
        }
        showDrinks(gamblerWon ? opponentDrinks : gamblerDrinks, drinks);
    }

    private void showResult(boolean gamblerWon, String text) {
        choices.setVisibility(View.GONE);
        finishButton.setVisibility(View.VISIBLE);
        message.setText(text);
        popIn(message);
        popIn(table.findViewById(gamblerWon ? R.id.gambler_photo : R.id.opponent_photo));
        if (opponentCard.getVisibility() == View.VISIBLE) {
            PlayingCardView losingCard = gamblerWon ? opponentCard : gamblerCard;
            losingCard.animate().rotation(gamblerWon ? 9 : -9).alpha(0.4f).setDuration(300);
        }
        if (gamblerWon) PopupFrame.throwConfetti(gamblerCard);
        activity.btnUtils.vibrateDevice();
    }

    private void pickChoice(int chosen) {
        for (int i = 0; i < choiceButtons.length; i++) {
            choiceButtons[i].setEnabled(false);
            choiceButtons[i].animate().alpha(i == chosen ? 1 : 0.3f).setDuration(150);
        }
    }

    private void showDrinks(TextView chip, int drinks) {
        chip.setVisibility(drinks > 0 ? View.VISIBLE : View.INVISIBLE);
        chip.setText(String.valueOf(drinks));
        popIn(chip);
    }

    private void popIn(View view) {
        view.setScaleX(1.6f);
        view.setScaleY(1.6f);
        view.animate().scaleX(1).scaleY(1).setDuration(350).setInterpolator(new OvershootInterpolator(3));
    }

    private static String countDrinks(int drinks) {
        return drinks + (drinks == 1 ? " drink" : " drinks");
    }

    private static String getCardName(int value) {
        if (value == 11) return "J";
        if (value == 12) return "Q";
        if (value == 13) return "K";
        return String.valueOf(value);
    }
}
