package com.mydomain.countingdowngame.mainActivity.wildCards;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.mainActivity.SharedMainActivity;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.utils.PopupFrame;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A game show question: lock in an answer, wait for it, then see the result. */
class WildCardQuiz extends WildCardPopup {
    private static final int[] TILES = {R.id.btnQuizAnswerTL, R.id.btnQuizAnswerTR, R.id.btnQuizAnswerBL, R.id.btnQuizAnswerBR};
    private static final int BEATS = 3;
    private static final int BEAT_TIME = 380;
    private static final int READING_TIME = 1300;

    private final Player player;
    private final boolean isQuizMagician;
    private final boolean isMultipleChoice;
    private final List<String> answers = new ArrayList<>();
    private boolean isAnswered;
    private boolean hasStopped;

    WildCardQuiz(MainActivityGame activity, WildCardProperties card, Player player, boolean isQuizMagician, boolean isMultipleChoice, Runnable onContinue) {
        super(activity, card, R.layout.game_wildcard_quiz, R.drawable.question, onContinue);
        this.player = player;
        this.isQuizMagician = isQuizMagician;
        this.isMultipleChoice = isMultipleChoice;
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, SharedMainActivity.TextSizeCalculatorQuizQuestion
                .calculateTextSizeBasedOnCharacterCount(card.getWildCard()));
        if (activity.isQuizActiveAbilitySession()) fillLadder(find(R.id.quizLadder), activity.getQuizActiveCorrectCount());

        if (isMultipleChoice) {
            setUpChoices();
        } else {
            show(find(R.id.btnAnswer), true);
            activity.btnUtils.setStyledButton(find(R.id.btnAnswer), this::showAnswer);
        }
    }

    //-----------------------------------------------------Asking---------------------------------------------------//

    private void setUpChoices() {
        List<String> wrong = new ArrayList<>();
        for (String answer : new String[]{card.getWrongAnswer1(), card.getWrongAnswer2(), card.getWrongAnswer3()}) {
            if (answer != null && !answer.trim().isEmpty()) wrong.add(answer);
        }
        Collections.shuffle(wrong);
        answers.addAll(isQuizMagician && wrong.size() > 1 ? wrong.subList(0, 1) : wrong);
        answers.add(card.getAnswer());
        Collections.shuffle(answers);

        show(find(R.id.quizTopRow), true);
        show(find(R.id.quizBottomRow), answers.size() > 2);
        for (int i = 0; i < TILES.length; i++) {
            TextView tile = find(TILES[i]);
            boolean isUsed = i < answers.size();
            ((View) tile.getParent()).setVisibility(isUsed ? View.VISIBLE : View.INVISIBLE);
            if (!isUsed) continue;
            int index = i;
            tile.setText(answers.get(i));
            ((View) tile.getParent()).setAlpha(0); // Until the card has landed
            activity.btnUtils.setStyledButton(tile, () -> lockIn(index));
        }
    }

    @Override
    void show() {
        super.show();
        for (int i = 0; i < answers.size(); i++) popIn((View) find(TILES[i]).getParent(), 450 + i * 130);
    }

    // Everyone decides for themselves whether it was right
    private void showAnswer() {
        text.setText(card.getAnswer());
        popIn(text, 0);
        show(find(R.id.btnAnswer), false);
        show(find(R.id.quizJudge), true);
        activity.btnUtils.setStyledButton(find(R.id.btnWasRight), () -> settle(true));
        activity.btnUtils.setStyledButton(find(R.id.btnWasWrong), () -> settle(false));
    }

    //-----------------------------------------------------Answering---------------------------------------------------//

    // The chosen tile beats harder and harder before the answer is shown
    private void lockIn(int chosen) {
        if (isAnswered) return;
        isAnswered = true;
        for (int i = 0; i < answers.size(); i++) {
            TextView tile = find(TILES[i]);
            tile.setClickable(false);
            if (i != chosen) ((View) tile.getParent()).animate().alpha(0.4f).setStartDelay(0).setDuration(200);
        }
        View tile = (View) find(TILES[chosen]).getParent();
        tile.animate().cancel();
        tile.setAlpha(1);
        for (int beat = 0; beat < BEATS; beat++) {
            float size = 1.05f + beat * 0.04f;
            later(beat * BEAT_TIME, () -> {
                tile.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                ObjectAnimator.ofPropertyValuesHolder(tile, PropertyValuesHolder.ofFloat(View.SCALE_X, 1, size, 1),
                        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1, size, 1)).setDuration(BEAT_TIME - 60).start();
            });
        }
        later(BEATS * BEAT_TIME, () -> reveal(chosen));
    }

    private void reveal(int chosen) {
        boolean isCorrect = answers.get(chosen).equals(card.getAnswer());
        View right = find(TILES[answers.indexOf(card.getAnswer())]);
        right.setBackgroundResource(R.drawable.buttonhighlightgreen);
        ((View) right.getParent()).animate().alpha(1).setDuration(150);
        activity.btnUtils.vibrateDevice();
        if (isCorrect) {
            celebrate(right);
        } else {
            find(TILES[chosen]).setBackgroundResource(R.drawable.buttonhighlightred);
            popup.shake();
        }
        record(isCorrect);
        later(READING_TIME, () -> finishQuestion(isCorrect));
    }

    private void settle(boolean isCorrect) {
        if (isAnswered) return;
        isAnswered = true;
        record(isCorrect);
        if (isCorrect) celebrate(find(R.id.btnWasRight));
        finishQuestion(isCorrect);
    }

    private void celebrate(View from) {
        PopupFrame.throwConfetti(from);
        AudioManager.getInstance().playConfettiSound(activity);
    }

    private void record(boolean isCorrect) {
        if (isCorrect) {
            Game.getInstance().incrementPlayerQuizCorrectAnswers(player);
        } else {
            Game.getInstance().incrementPlayerQuizIncorrectAnswers(player);
        }
    }

    //-----------------------------------------------------Result---------------------------------------------------//

    private void finishQuestion(boolean isCorrect) {
        if (activity.isQuizActiveAbilitySession()) {
            int streak = activity.getQuizActiveCorrectCount() + 1;
            if (isCorrect && streak < MainActivityGame.MAX_QUIZ_STREAK) {
                offerNextStep(streak);
            } else {
                stopStreak(isCorrect);
            }
            return;
        }

        String answer = isMultipleChoice ? "It was " + card.getAnswer() : "Better luck next time";
        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            showResult(isCorrect ? "That's right!" : answer, isCorrect ? "Skip!" : "Roll!", isCorrect);
            ImageView picture = find(R.id.resultPicture);
            picture.setImageResource(isCorrect ? R.drawable.result_skip : R.drawable.dice);
            show(picture, true);
            popIn(picture, 100);
        } else if (isCorrect) {
            showDrinks(isQuizMagician ? "To everyone!" : "That's right!", isQuizMagician ? 2 : 1, true, true);
        } else {
            showDrinks(answer, 1, false, false);
        }
    }

    // Quiz Magician's ability: bank the drinks, or risk them on another question
    private void offerNextStep(int streak) {
        int next = streak + 1;
        showResult("That's right!", "Streak of " + streak, true);
        TextView note = find(R.id.resultNote);
        note.setText("One wrong answer loses the lot");
        show(note, true);
        fillLadder(find(R.id.resultLadder), streak);

        TextView goOn = find(R.id.btnBackWildCard);
        TextView bank = find(R.id.btnBank);
        goOn.setText("Go for " + next);
        bank.setText("Give " + streak + " now");
        show(bank, true);
        activity.btnUtils.setStyledButton(goOn, () -> finish(true));
        activity.btnUtils.setStyledButton(bank, () -> stopStreak(true));
    }

    private void stopStreak(boolean isCorrect) {
        if (hasStopped) return; // Ignore a double tap
        hasStopped = true;
        close();
        activity.setWasQuizCorrect(isCorrect);
        activity.stopQuizMagicianStreak();
    }

    private void fillLadder(ViewGroup ladder, int done) {
        show(ladder, true);
        ladder.removeAllViews();
        for (int step = 1; step <= MainActivityGame.MAX_QUIZ_STREAK; step++) {
            TextView rung = (TextView) activity.getLayoutInflater().inflate(R.layout.game_quiz_rung, ladder, false);
            rung.setText(String.valueOf(step));
            rung.setSelected(step <= done);
            if (step > done + 1) rung.setAlpha(0.35f);
            ladder.addView(rung);
        }
    }
}
