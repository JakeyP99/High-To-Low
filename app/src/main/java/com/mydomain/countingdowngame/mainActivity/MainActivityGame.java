package com.mydomain.countingdowngame.mainActivity;

import static android.content.ContentValues.TAG;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;
import static com.mydomain.countingdowngame.mainActivity.MainActivityCatastrophes.decreaseNumberByRandom;
import static com.mydomain.countingdowngame.mainActivity.MainActivityCatastrophes.increaseNumberByRandom;
import static com.mydomain.countingdowngame.mainActivity.MainActivityCatastrophes.reverseTurnOrder;
import static com.mydomain.countingdowngame.mainActivity.MainActivityCatastrophes.setCatastropheLimit;
import static com.mydomain.countingdowngame.mainActivity.MainActivityLogging.logPlayerInformation;
import static com.mydomain.countingdowngame.mainActivity.MainActivityLogging.logSelectedCardInfo;
import static com.mydomain.countingdowngame.mainActivity.classAbilities.ActiveAbilities.updateClassAbilityButton;
import static com.mydomain.countingdowngame.mainActivity.classAbilities.PassiveAbilities.characterPassiveClassAffects;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions;
import com.mydomain.countingdowngame.playerChoice.createPlayer.PlayerModelLocalStore;
import com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.game.GameEventType;
import com.mydomain.countingdowngame.mainActivity.classAbilities.ActiveAbilities;
import com.mydomain.countingdowngame.mainActivity.classAbilities.PassiveAbilities;
import com.mydomain.countingdowngame.mainActivity.wildCards.PowerUps;
import com.mydomain.countingdowngame.mainActivity.wildCards.WildCardDialogManager;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;
import com.mydomain.countingdowngame.wildCards.api.TriviaSessionManager;
import com.mydomain.countingdowngame.wildCards.wildCardTypes.WildCardRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import io.github.muddz.styleabletoast.StyleableToast;
import pl.droidsonroids.gif.GifImageView;

public class MainActivityGame extends SharedMainActivity {

    //-----------------------------------------------------Constants---------------------------------------------------//
    public static final int MAX_QUIZ_STREAK = 5;
    static final int BACK_PRESS_DELAY = 3000; // 3 seconds
    //-----------------------------------------------------Public ---------------------------------------------------//
    public static int drinkNumberCounterInt = 0;
    public static int catastropheLimit;
    public static boolean isFirstTurn;
    public static boolean repeatedTurn;
    public static int soldierActiveTurns = 0;
    public static boolean soldierRemoval;
    public static boolean catastrophesEnabled = true;
    public static boolean passivesEnabled = true;
    private static TextView numberCounterText;
    private static int turnCounter = 0;
    private static int catastropheTurnCounter = 0;
    private static boolean isGenerateButtonUnlocked = false;

    //-----------------------------------------------------Maps and Sets---------------------------------------------------//
    public WildCardProperties selectedWildCard;
    Game game = Game.getInstance();

    //-----------------------------------------------------Views---------------------------------------------------//
    private Button btnWildContinue;
    private RollButtonView btnGenerate;
    private View btnClassAbility, btnWild;
    private GifImageView muteGif, soundGif;
    private View btnMenu, gameMenu;
    private TextView menuMusicText;
    private ImageView playerImage, nextPlayerImage, classBadge;
    private View playerPhotoFrame;
    private View nextPlayerLayout;
    private Player shownPlayer;
    private TextView drinkNumberTextView, nextPlayerText, wildText, textWildCount;
    //-----------------------------------------------------Booleans---------------------------------------------------//
    private boolean doubleBackToExitPressedOnce = false;
    private boolean wasQuizCorrect = false;
    private WildCardDialogManager wildCardDialogManager;
    private int quizActiveQuestionsCount = 0;
    private int quizActiveCorrectCount = 0;
    private boolean isQuizActiveAbilitySession = false;
    private boolean isHomeScreenTriggered = false;
    //-----------------------------------------------------Array---------------------------------------------------//
    private MainActivityCatastrophes catastrophesManager;
    private MainActivityNumberGenerator numberGenerator;
    private ShatterView shatterView;

    public static void updateNumber(int updatedNumber) {
        Game.getInstance().setCurrentNumber(updatedNumber);
        updateNumberText();
    }

    public static void updateNumberText() {
        if (numberCounterText == null) return;
        int currentNumber = Game.getInstance().getCurrentNumber();

        String textToDisplay = String.valueOf(currentNumber);
        numberCounterText.setText(textToDisplay);
        SharedMainActivity.setTextViewSizeBasedOnInt(numberCounterText, textToDisplay);
        updateNumberColor();
    }

    public static String getDisplayNumber(int number) {
        return String.valueOf(number);
    }

    public static void updateNumberColor() {
        if (numberCounterText == null) return;
        int blueDark = ContextCompat.getColor(numberCounterText.getContext(), R.color.bluedark);
        numberCounterText.setTextColor(blueDark);
    }

    public static void resetStaticState() {
        drinkNumberCounterInt = 1;
        isFirstTurn = true;
        repeatedTurn = false;
        soldierActiveTurns = 0;
        soldierRemoval = false;
        turnCounter = 0;
        catastropheTurnCounter = 0;
        catastropheLimit = 0;
        isGenerateButtonUnlocked = false;
        catastrophesEnabled = true;
        passivesEnabled = true;
        PassiveAbilities.resetStaticState();
        ActiveAbilities.resetStaticState();
        PowerUps.reset();
    }

    //-----------------------------------------------------Lifecycle Methods---------------------------------------------------//
    @Override
    protected void onResume() {
        super.onResume();
        boolean isMuted = getMuteSoundState();
        AudioManager.updateMuteButton(isMuted, muteGif, soundGif);
    }

    @Override
    protected void onDestroy() {
        numberGenerator.cancel();
        super.onDestroy();
    }

    public void mendGlass(Runnable onEnd) {
        shatterView.mend(onEnd);
    }

    public boolean isGameClosed() {
        return isHomeScreenTriggered || isFinishing() || isDestroyed();
    }

    public void displayToastMessage(String message) {
        StyleableToast.makeText(this, message, R.style.newToast).show();
    }

    //-----------------------------------------------------Start Game Functions---------------------------------------------------//
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.game_main_activity);

        initializeViews();
        PassiveAbilities.setActivity(this);
        ActiveAbilities.setActivity(this);
        PowerUps.setActivity(this);
        setupAudioManagerForMuteButtons(muteGif, soundGif);
        setupButtons();
        startGame();
        initializeCatastrophe();
        wildCardDialogManager = new WildCardDialogManager(this, this::wildCardContinue);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (gameMenu.getVisibility() == View.VISIBLE) {
                    closeMenu();
                    return;
                }
                if (doubleBackToExitPressedOnce) {
                    isHomeScreenTriggered = true;
                    numberGenerator.cancel();
                    game.endGame(MainActivityGame.this);
                    gotoHomeScreen();
                    return;
                }
                doubleBackToExitPressedOnce = true;
                displayToastMessage("Press back again to go to the home screen");
                new Handler().postDelayed(() -> doubleBackToExitPressedOnce = false, BACK_PRESS_DELAY);
            }
        });
    }

    private void initializeViews() {
        muteGif = findViewById(R.id.muteGif);
        soundGif = findViewById(R.id.soundGif);
        btnMenu = findViewById(R.id.btnMenu);
        gameMenu = findViewById(R.id.gameMenu);
        menuMusicText = findViewById(R.id.menuMusicText);
        playerPhotoFrame = findViewById(R.id.playerPhotoFrame);
        classBadge = findViewById(R.id.classBadge);
        playerImage = findViewById(R.id.playerImage);
        nextPlayerImage = findViewById(R.id.nextPlayerImage);
        nextPlayerLayout = findViewById(R.id.nextPlayerLayout);
        numberCounterText = findViewById(R.id.textView_NumberText);
        drinkNumberTextView = findViewById(R.id.textView_numberCounter);
        nextPlayerText = findViewById(R.id.textView_Number_Turn);
        btnWild = findViewById(R.id.btnWild);
        btnClassAbility = findViewById(R.id.btnClassAbility);
        btnGenerate = findViewById(R.id.btnGenerate);
        btnWildContinue = findViewById(R.id.btnBackWildCard);
        wildText = findViewById(R.id.textView_WildText);

        textWildCount = findViewById(R.id.textWildCount);
        btnGenerate.setNumberView(numberCounterText);
        shatterView = findViewById(R.id.shatterView);
        shatterView.setGlass(btnGenerate, drinkNumberTextView, numberCounterText);

        numberGenerator = new MainActivityNumberGenerator(this, numberCounterText);
    }

    private void startGame() {
        resetStaticState();
        game.reset();

        catastrophesEnabled = GeneralSettingsLocalStore.fromContext(this).isCatastrophesActivated();

        Bundle extras = getIntent().getExtras();
        if (extras == null) {
            throw new RuntimeException("Missing extras");
        }

        int startingNumber = extras.getInt("startingNumber");

        List<Player> playerList = PlayerModelLocalStore.fromContext(this).loadSelectedPlayers();
        if (!playerList.isEmpty()) {
            game.setPlayers(this, playerList.size());
            game.setPlayerList(playerList);

            for (Player player : playerList) {
                player.resetWildCardAmount(this);
                player.setGame(game);
                player.setUsedActiveAbility(false);
            }

        }

        game.startGame(startingNumber, (e) -> {
            if (e.type == GameEventType.NEXT_PLAYER) {
                renderPlayer(false);
            }
        });
        renderPlayer(false);
        updateDrinkNumberCounterTextView();
    }

    //-----------------------------------------------------Buttons---------------------------------------------------//

    public void initializeCatastrophe() {
        if (!catastrophesEnabled) {
            Log.d(TAG, "Catastrophes are disabled.");
            return;
        }
        catastrophesManager = new MainActivityCatastrophes();
        setCatastropheLimit();
        Log.d(TAG, "Catastrophes initialized and limit set.");
    }


    private void setupButtons() {
        btnWildContinue.setVisibility(View.INVISIBLE);

        setupButtonActions();
        setupMenu();
    }

    private void setupButtonActions() {
        btnUtils.setStyledButton(btnGenerate, this::handleGenerateClick);

        btnUtils.setStyledButton(playerImage, this::characterClassDescriptions);
        btnUtils.setButton(btnWildContinue, this::wildCardContinue);
        btnUtils.setStyledButton(btnClassAbility, ActiveAbilities::activateActiveAbility);

        btnUtils.setStyledButton(btnWild, this::wildCardActivate);
    }

    private void setupMenu() {
        // The whole row switches the music, not just its picture
        muteGif.setClickable(false);
        soundGif.setClickable(false);
        gameMenu.setOnClickListener(v -> closeMenu());
        btnUtils.setStyledButton(btnMenu, this::openMenu);
        btnUtils.setStyledButton(findViewById(R.id.menuHowToPlay), () -> {
            closeMenu();
            mainActivityDialog.showInstructionDialog();
        });
        btnUtils.setStyledButton(findViewById(R.id.menuMusic), () -> {
            (getMuteSoundState() ? muteGif : soundGif).performClick();
            updateMusicText();
        });
        btnUtils.setStyledButton(findViewById(R.id.btnExitGame), () -> {
            game.endGame(this);
            gotoHomeScreen();
        });
    }

    private void openMenu() {
        updateMusicText();
        gameMenu.setVisibility(View.VISIBLE);
        View card = findViewById(R.id.gameMenuCard);
        card.setPivotX(card.getLayoutParams().width); // Grows out of the menu button
        card.setPivotY(0);
        card.setScaleX(0.4f);
        card.setScaleY(0.4f);
        card.setAlpha(0);
        card.animate().scaleX(1).scaleY(1).alpha(1).setDuration(220).setInterpolator(new OvershootInterpolator(1.4f));
    }

    private void closeMenu() {
        gameMenu.setVisibility(View.GONE);
    }

    private void updateMusicText() {
        menuMusicText.setText(getMuteSoundState() ? "Music off" : "Music on");
    }


    //-----------------------------------------------------Render Player---------------------------------------------------//

    private void characterClassDescriptions() {
        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer != null) {
            mainActivityDialog.characterClassInformationDialog(currentPlayer);
        }
    }

    private void handleGenerateClick() {
        Player currentPlayer = game.getCurrentPlayer();
        int currentNum = game.getCurrentNumber();
        boolean isGambler = currentPlayer.getClassChoices().contains(GAMBLER);
        boolean isAngryJimUnder50 = currentPlayer.getClassChoices().contains(ANGRY_JIM) && currentNum < 50;

        if ((isGambler || isAngryJimUnder50) && currentNum > 5) {
            PassiveAbilities.showGamblerBetDialog(() -> {
                disableButtons();
                numberGenerator.startNumberShuffleAnimation();
            });
        } else {
            disableButtons();
            numberGenerator.startNumberShuffleAnimation();
        }
    }

    private void renderPlayer(boolean isPowerUp) {

        Player activePlayer = game.getCurrentPlayer();

        if (activePlayer == null) return;

        Log.d("GAME", "RENDER PLAYER = " + activePlayer.getName());

        if (!isPowerUp) activePlayer.collectWildCardsForTurn();

        updatePlayerInfo(activePlayer);
        updateClassAbilityButton(activePlayer);
        updateWildCardVisibilityIfNeeded(activePlayer);
        updateNumberText();

        if (!isPowerUp) {
            isGenerateButtonUnlocked = false;
            activePlayer.decrementCooldowns();
            activePlayer.setUsedActiveAbility(false);
            characterPassiveClassAffects();
            // Set after the passives, as Angry Jim's compares the previous turn's player with the current one
            game.setLastTurnPlayer(activePlayer);
            updateTurnText(activePlayer); // Passives can add turns
            PassiveAbilities.showCombinedPassives();
            PassiveAbilities.resetGoblinTrigger();
            isQuizActiveAbilitySession = false;
            quizActiveQuestionsCount = 0;
            quizActiveCorrectCount = 0;
            updateTurnCounter();
            updateCatastropheTurnCounter();
        }

        updateNextPlayer(); // Passives and catastrophes can change the turn order
        updateDrinkNumberCounterTextView(); // Refills the glass if someone was saved from losing
        logPlayerInformation(activePlayer);

        enableButtons();
    }

    //-----------------------------------------------------Update Player's Info---------------------------------------------------//

    public void renderCurrentNumber(int currentNumber, final Runnable onEnd, TextView generatedNumberTextView) {
        if (currentNumber == 0) {
            disableButtons();
            // Force reveal on lose
            generatedNumberTextView.setText(String.valueOf(currentNumber));

            shatterView.shatter(() -> {
                btnUtils.playSoundEffects();
                btnUtils.vibrateDevice();
            }, () -> {
                if (isHomeScreenTriggered) return;
                Player loser = game.getLastTurnPlayer();
                PowerUps.checkLosingPowerUps(loser, () -> {
                    if (isHomeScreenTriggered) return;
                    game.endGame(this);
                    onEnd.run();
                });
            });
        } else {
            updateNumberText(); // Use logic-aware display
            game.nextPlayer();
        }
    }

    /** Slices the number in two, then the new one lands in its place. */
    public void halveNumber() {
        disableButtons();
        NumberSliceView slice = findViewById(R.id.numberSlice);
        slice.slice(numberCounterText, () -> {
            numberCounterText.setVisibility(View.VISIBLE);
            numberCounterText.setScaleX(1.7f);
            numberCounterText.setScaleY(1.7f);
            btnGenerate.slam();
            btnUtils.vibrateDevice();
            numberCounterText.animate().scaleX(1).scaleY(1).setDuration(300).setInterpolator(new OvershootInterpolator(2)).withEndAction(() -> {
                enableButtons();
                btnClassAbility.setVisibility(View.GONE); // Just used, so its cooldown shows from the next turn
            });
        });
        numberCounterText.setVisibility(View.INVISIBLE);
        updateNumber(Math.max(game.getCurrentNumber() / 2, 1));
    }

    private void updateTurnCounter() {
        turnCounter++;
        Log.d(TAG, "updateTurnCounter: " + turnCounter);
        if (turnCounter == 4) {
            updateDrinkNumberCounter(1, false);
            turnCounter = 0;
        }
    }

    //-----------------------------------------------------Catastrophes---------------------------------------------------//

    private void updateCatastropheTurnCounter() {
        if (!catastrophesEnabled || catastrophesManager == null) return;
        catastropheTurnCounter++;
        Log.d(TAG, "updateCatastropheTurnCounter: " + catastropheTurnCounter);
        Log.d(TAG, "catastropheLimit: " + catastropheLimit);
        if (catastropheTurnCounter == catastropheLimit) {
            MainActivityCatastrophes.Catastrophe catastrophe = catastrophesManager.deployCatastrophe();
            Log.d(TAG, "catastropheTurnCounter = " + catastropheLimit);
            switch (catastrophe.getEffect()) {
                case 1:
                    drinkNumberCounterInt += 2;
                    updateDrinkNumberCounterTextView();
                    break;
                case 2:
                    drinkNumberCounterInt -= 2;
                    if (drinkNumberCounterInt < 0) {
                        drinkNumberCounterInt = 0; // Ensure the counter doesn't go below 0
                    }
                    updateDrinkNumberCounterTextView();
                    break;
                case 3:
                    increaseNumberByRandom();
                    break;
                case 4:
                    decreaseNumberByRandom();
                    break;
                case 5:
                    reverseTurnOrder();
                    break;
                case 6:
                    for (Player player : game.getPlayers()) {
                        player.gainWildCards(2);
                    }
                    renderPlayer(true);
                    break;
                case 7:
                    for (Player player : game.getPlayers()) {
                        player.loseWildCards(2);
                    }
                    renderPlayer(true);
                    break;
                case 9:
                    game.activateRepeatingTurnForAllPlayers(2);
                    renderPlayer(true);
                    // Apply the specified logic to drinkNumberCounterInt
                    if (drinkNumberCounterInt <= 1) {
                        updateDrinkNumberCounter(2, false);
                    } else if (drinkNumberCounterInt <= 3) {
                        updateDrinkNumberCounter(1, false);
                    } else if (drinkNumberCounterInt <= 5) {
                        updateDrinkNumberCounter(-1, false);
                    } else {
                        updateDrinkNumberCounter(-2, false);
                    }
                    break;
                default:
                    break;
            }
            Log.d(TAG, "Catastrophe message: " + catastrophe.getMessage());
            mainActivityDialog.showDialog(catastrophe.getMessage(), R.layout.game_catastrophe_dialog_box, R.id.dialogbox_textview);
            game.incrementCatastropheQuantity();
            catastropheTurnCounter = 0; // Reset the turn counter after reaching the limit

            // Generate a new random catastrophe limit
            setCatastropheLimit();
        }
    }

    private void updateWildCardVisibilityIfNeeded(Player currentPlayer) {
        if (!currentPlayer.getJustUsedWildCard()) {
            updateWildCardVisibility(currentPlayer);
        }

        TextView labelWild = findViewById(R.id.labelWild);
        TextView textWildCountView = findViewById(R.id.textWildCount);
        ImageView iconWild = findViewById(R.id.iconWild);

        if (currentPlayer.areWildcardsConsumed()) {
            if (currentPlayer.getWildCardAmount() > 0) {
                btnWild.setVisibility(View.VISIBLE);
                btnWild.setEnabled(false);
                btnWild.setAlpha(0.5f);
                labelWild.setText("The Troll ate your cards!");
                textWildCountView.setVisibility(View.GONE);
                iconWild.setImageResource(R.drawable.eat);
            } else {
                btnWild.setVisibility(View.GONE);
            }
            return;
        }

        // Reset to normal state if not consumed
        btnWild.setEnabled(true);
        btnWild.setAlpha(1.0f);

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            labelWild.setText("Quiz Question");
        } else {
            labelWild.setText("Wild Cards");
        }

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            textWildCountView.setVisibility(View.GONE);
        } else {
            textWildCountView.setVisibility(View.VISIBLE);
            textWildCountView.setText(String.valueOf(currentPlayer.getWildCardAmount()));
        }

        iconWild.setImageResource(R.drawable.playingcards);

        if (currentPlayer.getJustUsedWildCard()) {
            btnWild.setVisibility(View.GONE);
            currentPlayer.setJustUsedWildCard(false);
        }

        if (soldierActiveTurns > 0) {
            btnWild.setVisibility(View.GONE);
        }

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN && isGenerateButtonUnlocked) {
            btnWild.setVisibility(View.GONE);
        }
    }

    // Shrinks to fit beside the power-ups, and only the longest names need a second line
    private void fitTurnText(String name, String turns) {
        String text = name + " " + turns;
        int size = SharedMainActivity.TextSizeCalculatorPlayerName.calculateTextSizeBasedOnCharacterCount(text);
        nextPlayerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);

        DisplayMetrics screen = getResources().getDisplayMetrics();
        float space = screen.widthPixels - 115 * screen.density;
        float fit = Math.min(1, space / nextPlayerText.getPaint().measureText(text));
        boolean needsTwoLines = size * fit < 20;
        nextPlayerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, needsTwoLines ? 20 : size * fit);
        nextPlayerText.setText(needsTwoLines ? name + "\n" + turns : text);
    }

    private void updateTurnText(Player currentPlayer) {
        int turnCount = currentPlayer.getPlayerTurnCount();
        String turnText = turnCount == 1 ? "Turn" : "Turns";
        fitTurnText(currentPlayer.getName(), "has " + turnCount + " " + turnText);
    }

    private void updatePlayerInfo(Player currentPlayer) {
        String playerName = currentPlayer.getName();
        game.addUpdatedName(playerName);

        // Ensure hidden state is reflected on UI
        updateNumber(game.getCurrentNumber());

        int wildCardCount = currentPlayer.getWildCardAmount();

        updateTurnText(currentPlayer);
        textWildCount.setText(String.valueOf(wildCardCount));

        if (currentPlayer != shownPlayer) {
            shownPlayer = currentPlayer;
            swapPlayerPhoto(currentPlayer);
        } else {
            showClassBadge(currentPlayer); // Their class can change mid-turn
        }
        PowerUps.updatePowerUpIcons(currentPlayer);
    }

    // The old player slides off to the left while the next one swoops in from their waiting spot on the right
    private void swapPlayerPhoto(Player player) {
        float density = getResources().getDisplayMetrics().density;
        playerPhotoFrame.animate().translationX(-110 * density).scaleX(0.4f).scaleY(0.4f).alpha(0).setDuration(160)
                .setInterpolator(new AccelerateInterpolator()).withEndAction(() -> {
                    showPhoto(playerImage, player);
                    showClassBadge(player);
                    playerPhotoFrame.setTranslationX(100 * density);
                    playerPhotoFrame.animate().translationX(0).scaleX(1).scaleY(1).alpha(1).setDuration(320)
                            .setInterpolator(new OvershootInterpolator(1.4f));
                });
    }

    private void showClassBadge(Player player) {
        List<String> classes = new ArrayList<>(player.getClassChoices());
        classes.remove(CharacterClassDescriptions.NO_CLASS);
        classBadge.setVisibility(classes.isEmpty() ? View.GONE : View.VISIBLE);
        if (classes.isEmpty()) return;

        classBadge.setImageResource(classes.size() > 1 ? R.drawable.swissarmyknife : playerChoiceComplimentary.getClassIcon(classes.get(0)));
        classBadge.setContentDescription(String.join(", ", classes));
    }

    public static void showPhoto(ImageView imageView, Player player) {
        String photo = player.getPhoto();
        if (photo == null || photo.isEmpty()) {
            imageView.setImageResource(R.drawable.wine);
            return;
        }
        byte[] decodedString = Base64.decode(photo, Base64.DEFAULT);
        imageView.setImageBitmap(BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length));
    }

    private void updateNextPlayer() {
        Player nextPlayer = game.getUpcomingPlayer();
        boolean hasNext = nextPlayer != null && game.getPlayers().size() > 1;
        nextPlayerLayout.setVisibility(hasNext ? View.VISIBLE : View.INVISIBLE);
        if (!hasNext) return;

        showPhoto(nextPlayerImage, nextPlayer);
        nextPlayerLayout.setAlpha(0);
        nextPlayerLayout.animate().alpha(1).setStartDelay(250).setDuration(250);
    }

    //-----------------------------------------------------Update Drink Number Counter---------------------------------------------------//

    private void updateWildCardVisibility(Player currentPlayer) {
        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            btnWild.setVisibility(isGenerateButtonUnlocked ? View.GONE : View.VISIBLE);
        } else {
            btnWild.setVisibility(currentPlayer.getWildCardAmount() > 0 ? View.VISIBLE : View.GONE);
        }
    }

    public void updateDrinkNumberCounter(int drinkNumberCounterInput, boolean activatedByAbility) {
        int maxTotalDrinkAmount = GeneralSettingsLocalStore.fromContext(this).totalDrinkAmount();
        int potentialNewValue = drinkNumberCounterInt + drinkNumberCounterInput;
        // Increment the counter
        if (drinkNumberCounterInput > 0) {
            if (!activatedByAbility & potentialNewValue <= maxTotalDrinkAmount) {
                drinkNumberCounterInt = potentialNewValue;
            } else if (activatedByAbility) {
                drinkNumberCounterInt += drinkNumberCounterInput;

            }
        }
        // Decrement the counter
        else if (drinkNumberCounterInput < 0) {
            if (!activatedByAbility) {
                drinkNumberCounterInt = Math.max(potentialNewValue, 1);
            } else {
                drinkNumberCounterInt = Math.max(drinkNumberCounterInt + drinkNumberCounterInput, 1);
            }
        }

        updateDrinkNumberCounterTextView();
        // Update ability button visibility when drink counter changes
        updateClassAbilityButton(game.getCurrentPlayer());
    }

    private void updateDrinkNumberCounterTextView() {
        int maxTotalDrinkAmount = GeneralSettingsLocalStore.fromContext(this).totalDrinkAmount();

        String drinkNumberText;
        if (drinkNumberCounterInt <= maxTotalDrinkAmount) {
            if (drinkNumberCounterInt == 1) {
                drinkNumberText = "1 Drink";
            } else {
                drinkNumberText = drinkNumberCounterInt + " Drinks";
            }
        } else {
            drinkNumberText = maxTotalDrinkAmount + " (+" + (drinkNumberCounterInt - maxTotalDrinkAmount) + ") Drinks";
        }

        boolean hasChanged = !drinkNumberText.contentEquals(drinkNumberTextView.getText());
        drinkNumberTextView.setText(drinkNumberText);
        btnGenerate.setDrinks(drinkNumberCounterInt, maxTotalDrinkAmount);
        if (hasChanged) {
            drinkNumberTextView.setScaleX(1.5f);
            drinkNumberTextView.setScaleY(1.5f);
            drinkNumberTextView.animate().scaleX(1).scaleY(1).setDuration(450).setInterpolator(new OvershootInterpolator(3));
        }
    }


    //-----------------------------------------------------Shuffler---------------------------------------------------//

    public void disableButtons() {
        btnGenerate.setEnabled(false);
        btnWild.setEnabled(false);
        btnClassAbility.setEnabled(false);
        playerImage.setEnabled(false);
        btnMenu.setEnabled(false);
        findViewById(R.id.powerup_left).setEnabled(false);
        findViewById(R.id.powerup_right).setEnabled(false);
    }

    public void enableButtons() {
        btnGenerate.setEnabled(true);
        btnGenerate.setAlpha(1.0f);
        btnWild.setEnabled(true);
        btnWild.setAlpha(1.0f);

        playerImage.setEnabled(true);
        btnMenu.setEnabled(true);
        findViewById(R.id.powerup_left).setEnabled(true);
        findViewById(R.id.powerup_right).setEnabled(true);

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            btnGenerate.setEnabled(isGenerateButtonUnlocked);
            btnGenerate.setAlpha(isGenerateButtonUnlocked ? 1.0f : 0.3f);
            btnWild.setVisibility(isGenerateButtonUnlocked ? View.GONE : View.VISIBLE);
            btnWild.setEnabled(!isGenerateButtonUnlocked);
            btnWild.setAlpha(!isGenerateButtonUnlocked ? 1.0f : 0.3f);
        }

        Player currentPlayer = game.getCurrentPlayer();
        if (currentPlayer != null) {
            updateWildCardVisibilityIfNeeded(currentPlayer);
            updateClassAbilityButton(currentPlayer);
        }
    }

    //-----------------------------------------------------Active Effects---------------------------------------------------//

    public void renderPlayerUI(boolean isPowerUp) {
        renderPlayer(isPowerUp);
    }

    //-----------------------------------------------------Wild Card Functionality---------------------------------------------------//
    private void wildCardActivate() {

        wasQuizCorrect = false;

        Player currentPlayer = game.getCurrentPlayer();

        if (!isQuizActiveAbilitySession && Game.getInstance().getGameMode() != Game.GameMode.QUIZ_RUN) {
            btnWild.setVisibility(View.GONE);
            currentPlayer.useWildCard();
            currentPlayer.incrementUsedWildcards();
            game.setPlayerUsedWildcards(true);
        } else if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            btnWild.setEnabled(false);
            btnWild.setAlpha(0.3f);
        }

        Runnable proceedToWildCard = () -> {

            WildCardRepository repository = new WildCardRepository(this);

            WildCardProperties[] allQuizCards = repository.loadQuizCards();
            WildCardProperties[] quizWildCards = Arrays.stream(allQuizCards).filter(WildCardProperties::isEnabled).toArray(WildCardProperties[]::new);
            // Quiz Run cannot progress without questions, so ignore the quiz setting if it disabled them all
            if (quizWildCards.length == 0 && Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
                quizWildCards = allQuizCards;
            }
            WildCardProperties[] taskWildCards = Arrays.stream(repository.loadTaskCards()).filter(WildCardProperties::isEnabled).toArray(WildCardProperties[]::new);
            WildCardProperties[] truthWildCards = Arrays.stream(repository.loadTruthCards()).filter(WildCardProperties::isEnabled).toArray(WildCardProperties[]::new);

            WildCardProperties[] selectedType = selectWildCardType(quizWildCards, taskWildCards, truthWildCards);

            if (selectedType == null) {
                currentPlayer.useSkip();
                return;
            }

            WildCardProperties selectedCard;
            if (selectedType == quizWildCards) {
                selectedCard = TriviaSessionManager.getInstance().getNextQuestion();
                if (selectedCard == null) {
                    selectedCard = WildCardRepository.getRandom(selectedType);
                }
            } else {
                selectedCard = WildCardRepository.getRandom(selectedType);
            }

            handleSelectedCard(selectedCard, getWildCardType(selectedType, quizWildCards, taskWildCards));
        };

        PassiveAbilities.checkGoblinPassive(currentPlayer, proceedToWildCard);
    }

    private WildCardProperties[] selectWildCardType(WildCardProperties[] quizWildCards, WildCardProperties[] taskWildCards, WildCardProperties[] truthWildCards) {
        GeneralSettingsLocalStore settings = GeneralSettingsLocalStore.fromContext(this);

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            return quizWildCards.length > 0 ? quizWildCards : null;
        }

        if (isQuizActiveAbilitySession) {
            return quizWildCards.length > 0 ? quizWildCards : null;
        }

        List<WildCardProperties[]> enabledTypes = new ArrayList<>();
        if (settings.isQuizActivated() && quizWildCards.length > 0) enabledTypes.add(quizWildCards);
        if (settings.isTaskActivated() && taskWildCards.length > 0) enabledTypes.add(taskWildCards);
        if (settings.isTruthActivated() && truthWildCards.length > 0)
            enabledTypes.add(truthWildCards);

        if (enabledTypes.isEmpty()) {
            return null;
        }

        Random random = new Random();
        return enabledTypes.get(random.nextInt(enabledTypes.size()));
    }


    private String getWildCardType(WildCardProperties[] selectedType, WildCardProperties[] quizWildCards, WildCardProperties[] taskWildCards) {
        if (selectedType == quizWildCards) return "Quiz";
        if (selectedType == taskWildCards) return "Task";
        return "Truth";
    }

    public void setWasQuizCorrect(boolean correct) {
        this.wasQuizCorrect = correct;
    }

    public boolean isQuizActiveAbilitySession() {
        return isQuizActiveAbilitySession;
    }

    public int getQuizActiveCorrectCount() {
        return quizActiveCorrectCount;
    }

    public void stopQuizMagicianStreak() {
        quizActiveQuestionsCount++;
        if (wasQuizCorrect) {
            quizActiveCorrectCount++;
        }
        finalizeQuizMagicianActive();
    }

    public void startQuizMagicianActiveSession() {
        isQuizActiveAbilitySession = true;
        quizActiveQuestionsCount = 0;
        quizActiveCorrectCount = 0;
        wildCardActivate();
    }

    private void finalizeQuizMagicianActive() {
        boolean failedAfterStreak = quizActiveQuestionsCount > 0 && !wasQuizCorrect;
        isQuizActiveAbilitySession = false;
        Player currentPlayer = game.getCurrentPlayer();

        if (quizActiveCorrectCount > 0) {
            int drinksToHandOut = calculateQuizMagicianDrinks(quizActiveCorrectCount);
            String drinkText = (drinksToHandOut == 1) ? "drink" : "drinks";
            String message = "Streak Over! \n\n" + currentPlayer.getName() + " got " + quizActiveCorrectCount + " correct!\n\n";

            if (failedAfterStreak) {
                message += "But because you failed the question, you can't hand out any drinks!";
            } else {
                message += "Hand out " + drinksToHandOut + " " + drinkText + " to everyone!";
            }

            mainActivityDialog.showMainDialog(message, this::wildCardContinue);
        } else {
            mainActivityDialog.showMainDialog("Streak Over! \n\n" + currentPlayer.getName() + " got none correct. \n\nTake a drink for not getting any right!", this::wildCardContinue);
        }
    }

    private int calculateQuizMagicianDrinks(int correct) {
        return correct;
    }

    public void handleSelectedCard(WildCardProperties selectedCard, String wildCardType) {
        if (selectedCard == null) return;

        selectedWildCard = selectedCard;
        wildCardDialogManager.showWildCardDialog(selectedCard, wildCardType);
        logSelectedCardInfo(selectedCard, wildCardType);
    }


    //-----------------------------------------------------Specific WildCard Functions---------------------------------------------------//

    public void wildCardContinue() {
        Player currentPlayer = game.getCurrentPlayer();

        if (Game.getInstance().getGameMode() == Game.GameMode.QUIZ_RUN) {
            if (wasQuizCorrect) {
                currentPlayer.useSkip();
                resetUIAfterWildCard();
            } else {
                isGenerateButtonUnlocked = true;
                enableButtons();
                resetUIAfterWildCard();
            }
            return;
        }

        if (isQuizActiveAbilitySession) {
            quizActiveQuestionsCount++;
            if (wasQuizCorrect) {
                quizActiveCorrectCount++;
            }

            if (quizActiveQuestionsCount < MAX_QUIZ_STREAK && wasQuizCorrect) {
                wildCardActivate();
                return;
            } else {
                finalizeQuizMagicianActive();
                return;
            }
        }

        // Logic for ending the turn and potentially awarding a power-up
        boolean isQuiz = selectedWildCard != null && selectedWildCard.hasAnswer();
        boolean successfulTurn = !isQuiz || wasQuizCorrect;
        boolean powerupsEnabled = GeneralSettingsLocalStore.fromContext(this).arePowerupsActivated();
        boolean canReceivePowerUp = successfulTurn && currentPlayer.getPowerUps().size() < 2 && powerupsEnabled && quizActiveQuestionsCount == 0;

        Runnable finishWildCard = () -> {
            if (successfulTurn) {
                PowerUps.updatePowerUpIcons(currentPlayer);
            }
            if (quizActiveQuestionsCount == 0) {
                currentPlayer.useSkip();
            } else {
                quizActiveQuestionsCount = 0;
            }
            resetUIAfterWildCard();
        };

        if (canReceivePowerUp) {
            PowerUps.getPowerUp(finishWildCard);
        } else {
            finishWildCard.run();
        }
    }

    private void resetUIAfterWildCard() {
        btnGenerate.setVisibility(View.VISIBLE);
        drinkNumberTextView.setVisibility(View.VISIBLE);
        numberCounterText.setVisibility(View.VISIBLE);
        nextPlayerText.setVisibility(View.VISIBLE);
        wildText.setVisibility(View.INVISIBLE);
        btnWildContinue.setVisibility(View.INVISIBLE);
    }
}
