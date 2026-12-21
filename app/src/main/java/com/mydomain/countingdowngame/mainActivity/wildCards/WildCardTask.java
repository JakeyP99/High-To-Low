package com.mydomain.countingdowngame.mainActivity.wildCards;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

/** Something to do, stamped once it's done. */
class WildCardTask extends WildCardPopup {
    WildCardTask(MainActivityGame activity, WildCardProperties card, Runnable onContinue) {
        super(activity, card, R.layout.game_wildcard_task, R.drawable.target, onContinue);
        activity.btnUtils.setStyledButton(find(R.id.btnTaskDone), () -> stampAndFinish("DONE"));
    }
}
