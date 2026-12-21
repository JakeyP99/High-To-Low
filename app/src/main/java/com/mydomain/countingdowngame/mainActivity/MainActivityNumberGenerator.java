package com.mydomain.countingdowngame.mainActivity;

import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.NO_CLASS;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SURVIVOR;
import static com.mydomain.countingdowngame.mainActivity.classAbilities.PassiveAbilities.handleGamblerPassiveResult;
import static com.mydomain.countingdowngame.mainActivity.classAbilities.PassiveAbilities.handleSurvivorPassive;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.classAbilities.ActiveAbilities;
import com.mydomain.countingdowngame.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Handles the generation and animation of numbers in the main game activity.
 * Supports both a "Classic" slot machine reel and a "Class Hunt" roulette-style animation.
 */
public class MainActivityNumberGenerator {

    private static final int DANGER_NUMBER = 10;

    private final MainActivityGame activity;
    private final TextView numberCounterText;
    private final RecyclerView rouletteRecyclerView;
    private final Handler handler;
    private final RollButtonView rollButton;
    private final NumberReelView reel;
    private ValueAnimator rouletteAnimator;

    public MainActivityNumberGenerator(MainActivityGame activity, TextView numberCounterText) {
        this.activity = activity;
        this.numberCounterText = numberCounterText;
        this.rouletteRecyclerView = activity.findViewById(R.id.rouletteRecyclerView);
        this.rollButton = activity.findViewById(R.id.btnGenerate);
        this.reel = activity.findViewById(R.id.numberReel);
        rouletteRecyclerView.setClipToOutline(true); // Keeps the numbers inside the ring
        this.handler = new Handler(Looper.getMainLooper());
    }

    /**
     * Stops any roll in progress so it cannot advance the turn after the game has been left.
     */
    public void cancel() {
        handler.removeCallbacksAndMessages(null);
        reel.cancel();
        if (rouletteAnimator != null) {
            rouletteAnimator.removeAllListeners(); // cancel() would otherwise trigger onAnimationEnd
            rouletteAnimator.cancel();
            rouletteAnimator = null;
        }
    }

    /**
     * Entry point to start the number animation sequence.
     */
    public void startNumberShuffleAnimation() {
        activity.disableButtons();
        rollButton.setRolling(true);
        int originalNumber = Game.getInstance().getCurrentNumber();
        int targetNumber = Game.getInstance().nextNumber();

        Player currentPlayer = Game.getInstance().getCurrentPlayer();
        boolean hasAnyClass = currentPlayer != null && !NO_CLASS.equals(currentPlayer.getClassChoice());

        boolean showRoulette = false;
        Game.GameMode mode = Game.getInstance().getGameMode();

        if (mode == Game.GameMode.CLASS_HUNT && !hasAnyClass) {
            showRoulette = true;
        } else if (mode == Game.GameMode.CRAZY) {
            if (currentPlayer != null && !ActiveAbilities.getAwardableClasses(currentPlayer).isEmpty()) {
                showRoulette = true;
            }
        }

        if (showRoulette) {
            runRouletteMode(originalNumber, targetNumber);
        } else {
            runClassicMode(originalNumber, targetNumber);
        }
    }

    //------------------------------------------------------------------------------------------------------------------
    // CLASSIC MODE LOGIC
    //------------------------------------------------------------------------------------------------------------------

    private void runClassicMode(int originalNumber, int targetNumber) {
        // Clear any leftover class markers so they don't trigger accidentally
        Game.getInstance().getClassNumbers().clear();

        // Rolls take longer the closer the game is to ending
        int duration = (int) (1500 + 1200 * RollButtonView.getTension(originalNumber));
        numberCounterText.setVisibility(View.INVISIBLE);
        View drinks = activity.findViewById(R.id.textView_numberCounter);
        drinks.animate().alpha(0).setDuration(150); // The reel rolls past where it stands
        reel.spin(originalNumber, targetNumber, duration, () -> {
            numberCounterText.setVisibility(View.VISIBLE);
            drinks.animate().alpha(1).setDuration(200);
            revealFinalNumber(targetNumber);
        });
    }

    //------------------------------------------------------------------------------------------------------------------
    // ROULETTE MODE LOGIC
    //------------------------------------------------------------------------------------------------------------------

    private void runRouletteMode(int originalNumber, int targetNumber) {
        setupRouletteUI(true);

        List<Integer> rouletteNumbers = generateUniqueRoulettePool(originalNumber, targetNumber);
        List<Integer> dynamicClassMarkers = calculateDynamicClassMarkers(rouletteNumbers, targetNumber);

        setupRouletteRecyclerView(rouletteNumbers, dynamicClassMarkers);
        startRouletteScrollAnimation(targetNumber);
    }

    private void setupRouletteUI(boolean visible) {
        int rouletteVisibility = visible ? View.VISIBLE : View.GONE;
        int normalVisibility = visible ? View.INVISIBLE : View.VISIBLE;

        numberCounterText.setVisibility(normalVisibility);
        rouletteRecyclerView.setVisibility(rouletteVisibility);
    }

    private List<Integer> generateUniqueRoulettePool(int originalNumber, int targetNumber) {
        List<Integer> result = new ArrayList<>();
        Random random = new Random();

        // Avoid OOM when originalNumber is very large (e.g. 9 digits) by sampling instead of creating a full pool.
        if (originalNumber > 1000) {
            Set<Integer> uniquePicked = new HashSet<>();
            uniquePicked.add(targetNumber);
            while (uniquePicked.size() < 60) {
                uniquePicked.add(random.nextInt(originalNumber + 1));
            }
            result.addAll(uniquePicked);
            Collections.shuffle(result);

            // Swap targetNumber to index 50 to ensure it's at the winning position and unique in the list.
            int targetIdx = result.indexOf(targetNumber);
            Collections.swap(result, targetIdx, 50);
        } else {
            List<Integer> pool = new ArrayList<>();
            for (int i = 0; i <= originalNumber; i++) {
                pool.add(i);
            }
            Collections.shuffle(pool);

            while (result.size() < 60) {
                if (pool.isEmpty()) {
                    for (int i = 0; i <= originalNumber; i++) pool.add(i);
                    Collections.shuffle(pool);
                }
                result.add(pool.remove(0));
            }
        }

        // Force winning number at the center position (50) for consistency
        result.set(50, targetNumber);
        return result;
    }

    private List<Integer> calculateDynamicClassMarkers(List<Integer> numbers, int targetNumber) {
        List<Integer> markers = Game.getInstance().getClassNumbers();
        markers.clear();
        Random r = new Random();

        for (int num : numbers) {
            if (num > 0 && r.nextInt(getProbabilityChance(num)) == 0) {
                markers.add(num);
            }
        }

        // Ensure target is included if it rolled a success (consistency check)
        if (targetNumber > 0 && r.nextInt(getProbabilityChance(targetNumber)) == 0) {
            if (!markers.contains(targetNumber)) markers.add(targetNumber);
        }

        return markers;
    }

    private int getProbabilityChance(int number) {
        if (number > 1000) return 33; // ~3% chance
        if (number >= 500) return 20; // 5% chance
        if (number >= 100) return 10; // 10% chance
        if (number >= 10) return 2;   // 50% chance
        return 1; // 100% chance for < 10
    }

    private void setupRouletteRecyclerView(List<Integer> numbers, List<Integer> classMarkers) {
        RouletteAdapter adapter = new RouletteAdapter(numbers, classMarkers);
        LinearLayoutManager layoutManager = new LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false);

        rouletteRecyclerView.setLayoutManager(layoutManager);
        rouletteRecyclerView.setAdapter(adapter);
    }

    private void startRouletteScrollAnimation(int targetNumber) {
        float density = activity.getResources().getDisplayMetrics().density;
        int itemWidthPx = (int) (160 * density);
        int inset = activity.getResources().getDimensionPixelSize(R.dimen.roulette_inset);
        int containerWidth = rollButton.getWidth() - 2 * inset; // The strip itself hasn't been laid out yet
        int centerOffset = containerWidth / 2;

        int totalScroll = 50 * itemWidthPx + (itemWidthPx / 2) - centerOffset;

        ValueAnimator animator = ValueAnimator.ofInt(0, totalScroll);
        animator.setDuration(5000);
        animator.setInterpolator(new PathInterpolator(0.0f, 0.0f, 0.15f, 1.0f));

        animator.addUpdateListener(animation -> {
            int currentScroll = (int) animation.getAnimatedValue();
            LinearLayoutManager lm = (LinearLayoutManager) rouletteRecyclerView.getLayoutManager();
            // Scrolling from the nearest number means only the ones on screen are drawn
            if (lm != null) lm.scrollToPositionWithOffset(currentScroll / itemWidthPx, -(currentScroll % itemWidthPx));
        });

        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                setupRouletteUI(false);
                revealFinalNumber(targetNumber);
            }
        });

        rouletteAnimator = animator;
        animator.start();
    }

    //------------------------------------------------------------------------------------------------------------------
    // SHARED FINALIZATION
    //------------------------------------------------------------------------------------------------------------------

    private void revealFinalNumber(int targetNumber) {
        int previousNumber = Game.getInstance().getPreviousNumber();
        Player currentPlayer = Game.getInstance().getCurrentPlayer();

        Game.getInstance().recordTurn(currentPlayer, targetNumber);

        String display = MainActivityGame.getDisplayNumber(targetNumber);
        numberCounterText.setText(display);
        SharedMainActivity.setTextViewSizeBasedOnInt(numberCounterText, display);

        MainActivityGame.updateNumberColor();
        rollButton.setRolling(false);
        long holdMillis = showLanding(previousNumber, targetNumber);

        // Delay the logic that shows prompts/effects so the user "lands" on the number first
        handler.postDelayed(() -> {
            applyPassiveAbilities(currentPlayer, targetNumber, previousNumber);

            Game.GameMode mode = Game.getInstance().getGameMode();
            boolean hasNoClass = NO_CLASS.equals(currentPlayer.getClassChoice());
            boolean isClassLanded = Game.getInstance().getClassNumbers().contains(targetNumber);

            boolean shouldAwardClass = false;
            if (isClassLanded) {
                if (mode == Game.GameMode.CLASS_HUNT && hasNoClass) {
                    shouldAwardClass = true;
                } else if (mode == Game.GameMode.CRAZY) {
                    if (!ActiveAbilities.getAwardableClasses(currentPlayer).isEmpty()) {
                        shouldAwardClass = true;
                    }
                }
            }

            if (shouldAwardClass) {
                handleClassAwardSequence(currentPlayer, targetNumber);
            } else {
                finalizeTurn(targetNumber);
            }
        }, holdMillis);
    }

    // Slams the number down and returns how long to hold it on screen, which is longer when 0 was more likely
    private long showLanding(int previousNumber, int targetNumber) {
        float tension = RollButtonView.getTension(previousNumber);
        float drop = previousNumber == 0 ? 0 : 1 - (float) targetNumber / previousNumber;

        float slamSize = 1.2f + 0.8f * drop;
        numberCounterText.setScaleX(slamSize);
        numberCounterText.setScaleY(slamSize);
        numberCounterText.animate().scaleX(1).scaleY(1).setDuration(300).setInterpolator(new OvershootInterpolator(2));
        rollButton.slam();
        if (drop > 0.8f || tension > 0.6f) activity.btnUtils.vibrateDevice();
        if (drop > 0.8f) shakeScreen();

        if (targetNumber == 0) {
            return 400; // The losing animation follows straight away
        }

        String callout = getCallout(previousNumber, targetNumber, drop);
        // Long enough to read a callout, and longer when it's tense
        long holdMillis = (long) ((callout == null ? 500 : 1000) + (callout == null ? 1000 : 500) * tension);
        if (callout != null) showCallout(callout, holdMillis);
        return holdMillis;
    }

    // A reaction to the memorable rolls, or null for an ordinary one
    private static String getCallout(int previousNumber, int targetNumber, float drop) {
        if (targetNumber == 69) return "Nice.";
        if (targetNumber == previousNumber) return targetNumber == 1 ? "Still alive!" : "Didn't budge!";
        if (targetNumber == 1) return "One left!";
        if (previousNumber <= DANGER_NUMBER) return "Phew!";
        if (drop > 0.9f) return "Timber!";
        if (targetNumber <= DANGER_NUMBER) return "Uh oh...";
        return null;
    }

    private void showCallout(String message, long holdMillis) {
        TextView callout = activity.findViewById(R.id.calloutText);
        callout.setText(message);
        callout.setRotation(-14);
        callout.setScaleX(0.3f);
        callout.setScaleY(0.3f);
        callout.animate().alpha(1).scaleX(1).scaleY(1).rotation(-5).setStartDelay(120).setDuration(220)
                .setInterpolator(new OvershootInterpolator(3))
                .withEndAction(() -> callout.animate().alpha(0).setStartDelay(holdMillis - 540).setDuration(150));
    }

    private void shakeScreen() {
        float distance = 9 * activity.getResources().getDisplayMetrics().density;
        ObjectAnimator.ofFloat(activity.findViewById(R.id.root), View.TRANSLATION_X,
                0, distance, -distance, distance * 0.6f, -distance * 0.6f, distance * 0.3f, 0).setDuration(380).start();
    }

    private void applyPassiveAbilities(Player player, int target, int previous) {
        List<String> classes = player.getClassChoices();

        if (target == 1 && previous <= 1) {
            if (classes.contains(SURVIVOR) || classes.contains(ANGRY_JIM)) {
                handleSurvivorPassive(player);
            }
        }

        if (classes.contains(GAMBLER) || (classes.contains(ANGRY_JIM) && previous < 50)) {
            handleGamblerPassiveResult(target);
        }
    }

    private void handleClassAwardSequence(Player player, int targetNumber) {
        activity.disableButtons();
        int customYellow = ContextCompat.getColor(activity, R.color.custom_yellow);
        numberCounterText.setTextColor(customYellow);

        ActiveAbilities.awardRandomClass(player);
        finalizeTurn(targetNumber);
        // Clear markers so it's only awarded once
        Game.getInstance().getClassNumbers().remove(Integer.valueOf(targetNumber));
    }

    private void finalizeTurn(int targetNumber) {
        activity.renderCurrentNumber(targetNumber, activity::gotoGameEnd, numberCounterText);
        if (targetNumber != 0) {
            activity.enableButtons();
        }
    }
}
