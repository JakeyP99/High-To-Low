package com.mydomain.countingdowngame.mainActivity.wildCards;

import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.QUIZ_MAGICIAN;

import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

public class WildCardDialogManager {
    private final MainActivityGame activity;
    private final Runnable onContinue;
    private WildCardPopup openCard;

    public WildCardDialogManager(MainActivityGame activity, Runnable onContinue) {
        this.activity = activity;
        this.onContinue = onContinue;
    }

    public void showWildCardDialog(WildCardProperties card, String type) {
        if (openCard != null) openCard.close();
        openCard = createCard(card, type);
        openCard.show();
    }

    private WildCardPopup createCard(WildCardProperties card, String type) {
        if (type.equals("Truth")) return new WildCardTruth(activity, card, onContinue);
        if (!card.hasAnswer()) return new WildCardTask(activity, card, onContinue);

        Player player = Game.getInstance().getCurrentPlayer();
        boolean isQuizMagician = player.getClassChoices().contains(QUIZ_MAGICIAN)
                || (player.getClassChoices().contains(ANGRY_JIM) && Game.getInstance().getCurrentNumber() < 50);
        boolean isMultipleChoice = isQuizMagician || GeneralSettingsLocalStore.fromContext(activity).isMultiChoice();
        return new WildCardQuiz(activity, card, player, isQuizMagician, isMultipleChoice, onContinue);
    }
}
