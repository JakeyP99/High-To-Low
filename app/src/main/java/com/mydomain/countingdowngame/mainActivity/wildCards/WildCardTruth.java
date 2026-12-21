package com.mydomain.countingdowngame.mainActivity.wildCards;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

/** The player confesses, or is stamped innocent. Truths that aren't a yes or no just get Done. */
class WildCardTruth extends WildCardPopup {
    private static final String CONFESSION = "Give out a drink if you have [^.]*\\.?\\s*"; // Not ones with a second rule after it

    WildCardTruth(MainActivityGame activity, WildCardProperties card, Runnable onContinue) {
        super(activity, card, R.layout.game_wildcard_truth, R.drawable.truth_icon, onContinue);
        boolean isConfession = card.getWildCard().matches(CONFESSION);
        show(find(R.id.truthAnswers), isConfession);
        show(find(R.id.btnTruthDone), !isConfession);
        activity.btnUtils.setStyledButton(find(R.id.btnTruthDone), () -> stampAndFinish("DONE"));
        activity.btnUtils.setStyledButton(find(R.id.btnNever), () -> stampAndFinish("INNOCENT"));
        activity.btnUtils.setStyledButton(find(R.id.btnGuilty), () -> showDrinks("Guilty!", 1, true, false));
    }
}
