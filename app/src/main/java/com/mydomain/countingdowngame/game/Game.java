package com.mydomain.countingdowngame.game;

import static androidx.constraintlayout.helper.widget.MotionEffect.TAG;

import android.content.ContentValues;
import android.content.Context;
import android.util.Log;

import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.player.PlayerEvent;
import com.mydomain.countingdowngame.player.PlayerEventListener;
import com.mydomain.countingdowngame.player.PlayerEventType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Game {

    //-----------------------------------------------------Start Game Functions---------------------------------------------------//

    private static final Game gameInstance = new Game();
    private final Map<Player, Integer> repeatingTurnsMap = new HashMap<>();
    private final List<String> playerNames = new ArrayList<>();
    private final List<GameTurns> turns = new ArrayList<>();
    private final List<Integer> classNumbers = new ArrayList<>();
    private int startingNumber = 0;
    private int currentNumber = 0;
    private int previousNumber = 0;
    private int currentPlayerId = 0;
    private int catastropheQuantity = 0;
    private GameEventListener gameEventListener;
    private ArrayList<Player> players = new ArrayList<>();
    private final List<Player> escapedPlayers = new ArrayList<>();
    private Boolean playerUsedWildcards = false;
    private Boolean quizWasTriggered = false;
    private Boolean numberWasGenerated = false;
    private Boolean gameStarted = false;
    private boolean playCards;
    private boolean reverseOrder = false;
    //-----------------------------------------------------Player Functions---------------------------------------------------//
    private final PlayerEventListener playerEventListener = e -> {
        if (e.type == PlayerEventType.SKIP) {
            setNumberWasGenerated(false);
            nextPlayer();
            Log.d(ContentValues.TAG, "Number Was Generated = false");
        }
    };
    private String splitTarget;
    private GameMode gameMode = GameMode.CLASSIC;
    private Player lastTurnPlayer;

    public static Game getInstance() {
        return gameInstance;
    }

    public List<Integer> getClassNumbers() {
        return classNumbers;
    }

    //-----------------------------------------------------Game Modes---------------------------------------------------//

    public GameMode getGameMode() {
        return gameMode;
    }

    public void setGameMode(GameMode mode) {
        this.gameMode = mode;
    }

    public boolean isPlayCards() {
        return playCards;
    }

    public void setPlayCards(boolean playCards) {
        this.playCards = playCards;
    }

    public void setPlayers(Context context, int playerAmount) {
        if (gameStarted) return;

        players = new ArrayList<>();

        for (int playerId = 0; playerId < playerAmount; playerId++) {
            players.add(new Player(context, null, null, null, null));
        }
    }

    public List<Player> getPlayers() {
        return players;
    }

    //-----------------------------------------------------In Game---------------------------------------------------//
    public void startGame(int startNum, GameEventListener listener) {
        if (gameStarted) return;

        if (players.isEmpty()) return;

        gameStarted = true;
        gameEventListener = listener;
        currentNumber = startNum;
        previousNumber = startNum;
        startingNumber = startNum;
        turns.clear();
        currentPlayerId = 0;
        splitTarget = null;
    }

    public void addUpdatedName(String currentPlayerName) {
        playerNames.add(currentPlayerName);
    }


    //-----------------------------------------------------Game Event---------------------------------------------------//
    public void activateRepeatingTurnForAllPlayers(int numberOfTurns) {
        for (Player player : players) {
            repeatingTurnsMap.put(player, numberOfTurns);
            Log.d(TAG, "activateRepeatingTurnForAllPlayers: Repeating turn was activated for Player " + player.getName() + ". Turns to go: " + numberOfTurns);
        }
    }

    public boolean isReverseOrder() {
        return reverseOrder;
    }

    public void setReverseOrder(boolean reverseOrder) {
        this.reverseOrder = reverseOrder;
    }

    //-----------------------------------------------------Player---------------------------------------------------//
    public void removePlayer(Player player) {
        int indexToRemove = players.indexOf(player);
        if (indexToRemove == -1) return;

        boolean removingCurrent = (indexToRemove == currentPlayerId);

        repeatingTurnsMap.remove(player);
        players.remove(indexToRemove);
        escapedPlayers.add(player);

        if (indexToRemove < playerNames.size()) {
            playerNames.remove(indexToRemove);
        }

        if (players.isEmpty()) {
            currentPlayerId = 0;
        } else if (removingCurrent) {
            // The next player has shifted into this index, unless play runs the other way
            currentPlayerId = reverseOrder
                    ? (currentPlayerId - 1 + players.size()) % players.size()
                    : currentPlayerId % players.size();
        } else if (indexToRemove < currentPlayerId) {
            currentPlayerId--;
        }

        if (gameEventListener != null) {
            gameEventListener.onGameEvent(new GameEvent(this, GameEventType.NEXT_PLAYER));
            setNumberWasGenerated(false);
            Log.d(ContentValues.TAG, "Number Was Generated = false");
        }
    }


    /**
     * Players who left the game early, such as an escaped Soldier.
     */
    public List<Player> getEscapedPlayers() {
        return escapedPlayers;
    }

    public void recordTurn(Player player, int number) {
        turns.add(new GameTurns(player.getName(), number));
        player.addNumberPlayed(number);
    }

    public Player getLastTurnPlayer() {
        return lastTurnPlayer;
    }

    public void setLastTurnPlayer(Player player) {
        this.lastTurnPlayer = player;
    }

    public Player getCurrentPlayer() {
        if (!players.isEmpty() && currentPlayerId >= 0 && currentPlayerId < players.size()) {
            return players.get(currentPlayerId);
        } else {
            return null;
        }
    }

    public int getRepeatingTurnsForPlayer(Player player) {
        return repeatingTurnsMap.getOrDefault(player, 0);
    }

    public void updateRepeatingTurns(Player player, int numberOfTurnsToAdd) {
        int currentTurns = repeatingTurnsMap.getOrDefault(player, 0);
        repeatingTurnsMap.put(player, currentTurns + numberOfTurnsToAdd);
    }

    public boolean getPlayerUsedWildcards() {
        return playerUsedWildcards;
    }

    public void setPlayerUsedWildcards(boolean didPlayerUseWildcard) {
        playerUsedWildcards = didPlayerUseWildcard;
    }

    /**
     * Who plays after this turn, following the same rules as nextPlayer().
     */
    public Player getUpcomingPlayer() {
        Player currentPlayer = getCurrentPlayer();
        if (currentPlayer == null) return null;

        Integer extraTurns = repeatingTurnsMap.get(currentPlayer);
        if (extraTurns != null && extraTurns > 0) return currentPlayer;
        int step = reverseOrder ? -1 : 1;
        return players.get((currentPlayerId + step + players.size()) % players.size());
    }

    public void nextPlayer() {

        Player currentPlayer = getCurrentPlayer();

        // The Troll's effects last one turn, however that turn ends
        if (currentPlayer != null) {
            currentPlayer.setClassConsumed(false);
            currentPlayer.setWildcardsConsumed(false);
        }

        if (MainActivityGame.soldierActiveTurns > 0) {
            MainActivityGame.soldierActiveTurns--;
        }

        if (currentPlayer != null && repeatingTurnsMap.containsKey(currentPlayer) && repeatingTurnsMap.get(currentPlayer) > 0) {
            repeatingTurnsMap.put(currentPlayer, repeatingTurnsMap.get(currentPlayer) - 1);
        } else {
            if (!players.isEmpty()) {
                if (reverseOrder) {
                    currentPlayerId = (currentPlayerId - 1 + players.size()) % players.size();
                } else {
                    currentPlayerId = (currentPlayerId + 1) % players.size();
                }
            }
        }

        if (currentPlayer != null && repeatingTurnsMap.containsKey(currentPlayer) && repeatingTurnsMap.get(currentPlayer) == 0) {
            repeatingTurnsMap.remove(currentPlayer);
        }
        MainActivityGame.isFirstTurn = false;

        if (gameEventListener != null) {
            gameEventListener.onGameEvent(new GameEvent(this, GameEventType.NEXT_PLAYER));
        }
    }

    public Player getRandomPlayerExcludingCurrent() {
        Player currentPlayer = getCurrentPlayer();
        List<Player> playersExcludingCurrent = new ArrayList<>(players);
        playersExcludingCurrent.remove(currentPlayer);

        Random random = new Random();
        if (!playersExcludingCurrent.isEmpty()) {
            int randomIndex = random.nextInt(playersExcludingCurrent.size());
            return playersExcludingCurrent.get(randomIndex);
        } else {
            return null;
        }

    }

    public void triggerPlayerEvent(PlayerEvent event) {
        playerEventListener.onPlayerEvent(event);
    }

    public int getPlayerAmount() {
        return players.size();
    }

    public void setPlayerList(List<Player> playerList) {
        players.clear();
        players.addAll(playerList);
        Log.d(TAG, "setPlayerList: " + playerList);
    }

    public int getCurrentNumber() {
        return currentNumber;
    }


    //-----------------------------------------------------Game Number---------------------------------------------------//

    public void setCurrentNumber(int number) {
        currentNumber = number;
    }

    public int nextNumber() {
        Random random = new Random();
        previousNumber = currentNumber; // Save current as previous before changing it
        int nextNumber = random.nextInt(currentNumber + 1);
        currentNumber = nextNumber;
        setNumberWasGenerated(true);
        Log.d(ContentValues.TAG, "Number Was Generated = true");
        return nextNumber;
    }

    public int getPreviousNumber() {
        return previousNumber;
    }

    public Boolean getNumberWasGenerated() {
        return numberWasGenerated;
    }

    public void setNumberWasGenerated(Boolean wasNumberGenerated) {
        numberWasGenerated = wasNumberGenerated;
    }

    //-----------------------------------------------------Stats ---------------------------------------------------//
    public String getCatastropheQuantityString() {
        return "Catastrophes occurred: " + catastropheQuantity;
    }

    public void incrementCatastropheQuantity() {
        catastropheQuantity++;
    }

    public String getPlayerWithMostWildcardsUsed() {
        Player topPlayer = null;
        int maxWildCards = 0;
        for (Player player : players) {
            int usedWildcards = player.getUsedWildcards(); 
            if (usedWildcards > maxWildCards) {
                maxWildCards = usedWildcards;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " used " + maxWildCards + " wildcards." : "No one used any wildcards.";
    }

    public Boolean getQuizWasTriggered() {
        return quizWasTriggered;
    }

    public void setQuizWasTriggered(Boolean wasQuizTriggered) {
        quizWasTriggered = wasQuizTriggered;
    }

    public void incrementPlayerQuizCorrectAnswers(Player player) {
        if (player != null) {
            setQuizWasTriggered(true);
            player.incrementCorrectQuizAnswers();
        }
    }

    public String getPlayerWithMostQuizCorrectAnswers() {
        Player topPlayer = null;
        int minCorrectAnswers = 0;
        for (Player player : players) {
            int correctAnswers = player.getCorrectQuizAnswers();
            if (correctAnswers > minCorrectAnswers) {
                minCorrectAnswers = correctAnswers;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " got the most quiz questions right with " + minCorrectAnswers + " correct answers." : "No one answered any quiz questions correctly.";
    }

    public void incrementPlayerQuizIncorrectAnswers(Player player) {
        if (player != null) {
            setQuizWasTriggered(true);
            player.incrementIncorrectQuizAnswers();
            Log.d(TAG, "incrementPlayerQuizIncorrectAnswers: " + player.getIncorrectQuizAnswers());
        }
    }

    public String getPlayerWithMostQuizIncorrectAnswers() {
        Player topPlayer = null;
        int minIncorrectAnswers = 0;
        for (Player player : players) {
            int correctAnswers = player.getIncorrectQuizAnswers();
            if (correctAnswers > minIncorrectAnswers) {
                minIncorrectAnswers = correctAnswers;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " got the most quiz questions wrong with " + minIncorrectAnswers + " incorrect answers." : "";
    }

    public boolean hasWitchClass() {
        for (Player player : players) {
            if (player.getClassChoices().contains("Witch")) { 
                return true;
            }
        }
        return false;
    }

    public String getWitchPlayerTotalDrinksHandedOut() {
        Player topPlayer = null;
        int maxDrinks = 0;
        for (Player player : players) {
            int totalDrinks = player.getDrinksHandedOutByWitch();
            if (totalDrinks > maxDrinks) {
                maxDrinks = totalDrinks;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " handed out " + maxDrinks + " drinks as a witch!" : "No one handed out any drinks as a witch.";
    }

    public String getWitchPlayerTotalDrinksTaken() {
        Player topPlayer = null;
        int maxDrinks = 0;
        for (Player player : players) {
            int totalDrinks = player.getDrinksTakenByWitch();
            if (totalDrinks > maxDrinks) {
                maxDrinks = totalDrinks;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " took " + maxDrinks + " drinks as a witch!" : "The witch did not take any drinks from her spell.";
    }

    public boolean hasGamblerClass() {
        for (Player player : players) {
            if (player.getClassChoices().contains("Gambler")) {
                return true;
            }
        }
        return false;
    }

    public String getGamblerPlayerTotalDrinksHandedOut() {
        Player topPlayer = null;
        int maxDrinks = 0;
        for (Player player : players) {
            int totalDrinks = player.getDrinksHandedOutByGambler();
            if (totalDrinks > maxDrinks) {
                maxDrinks = totalDrinks;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " handed out " + maxDrinks + " drinks as a gambler!" : "No one handed out any drinks as a gambler.";
    }

    public String getGamblerPlayerTotalDrinksTaken() {
        Player topPlayer = null;
        int maxDrinks = 0;
        for (Player player : players) {
            int totalDrinks = player.getDrinksTakenByGambler();
            if (totalDrinks > maxDrinks) {
                maxDrinks = totalDrinks;
                topPlayer = player;
            }
        }
        return topPlayer != null ? topPlayer.getName() + " took " + maxDrinks + " drinks as a gambler!" : "The gambler did not take any drinks from their bets.";
    }

    public String getSplitTarget() {
        return splitTarget;
    }

    public void setSplitTarget(String splitTarget) {
        this.splitTarget = splitTarget;
    }

    public void endGame(Context context) {
        gameStarted = false;
        setLastTurnPlayer(null);
        resetPlayers(context);
    }

    //-----------------------------------------------------End Game ---------------------------------------------------//

    public ArrayList<String> getPreviousNumbersFormatted() {
        ArrayList<String> formatted = new ArrayList<>();
        formatted.add("Starting Number: " + startingNumber);

        for (GameTurns turn : turns) {
            formatted.add(turn.getPlayerName() + "  ▸  " + turn.getNumber());
        }

        return formatted;
    }

    public void resetPlayers(Context context) {
        for (Player player : players) {
            if (player != null) {
                player.resetWildCardAmount(context);
                repeatingTurnsMap.clear();
                player.resetPassiveAbilityTurnCounter();
            }
        }
    }

    public void reset() {
        gameStarted = false;
        players.clear();
        escapedPlayers.clear();
        playerNames.clear();
        repeatingTurnsMap.clear();
        turns.clear();
        catastropheQuantity = 0;
        currentPlayerId = 0;
        playerUsedWildcards = false;
        quizWasTriggered = false;
        reverseOrder = false;
        lastTurnPlayer = null;
        splitTarget = null;
        classNumbers.clear();
    }

    public enum GameMode {
        CLASSIC, CLASS_HUNT, CRAZY, QUIZ_RUN
    }


}
