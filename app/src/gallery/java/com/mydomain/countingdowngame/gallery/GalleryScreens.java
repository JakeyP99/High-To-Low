package com.mydomain.countingdowngame.gallery;

import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.*;
import static com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary.getClassIcon;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.Base64;

import com.google.gson.Gson;
import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.endGame.EndActivityGame;
import com.mydomain.countingdowngame.endGame.EndRouletteGame;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.home.HomeScreen;
import com.mydomain.countingdowngame.instructions.InstructionsToPlay;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.mainActivity.RollButtonView;
import com.mydomain.countingdowngame.mainActivity.SharedMainActivity;
import com.mydomain.countingdowngame.mainActivity.classAbilities.ActiveAbilities;
import com.mydomain.countingdowngame.mainActivity.classAbilities.PassiveAbilities;
import com.mydomain.countingdowngame.mainActivity.wildCards.PowerUps;
import com.mydomain.countingdowngame.mainActivityRoulette.MainActivityRoulette;
import com.mydomain.countingdowngame.numberChoice.NumberChoice;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.playerChoice.PlayerChoice;
import com.mydomain.countingdowngame.playerChoice.createPlayer.PlayerModelLocalStore;
import com.mydomain.countingdowngame.playerChoice.drawing.DrawingPlayerModels;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.settings.SettingsMenu;
import com.mydomain.countingdowngame.settings.WildCardSettingsLocalStore;
import com.mydomain.countingdowngame.statistics.PlayerStatistic;
import com.mydomain.countingdowngame.statistics.Statistics;
import com.mydomain.countingdowngame.wildCards.WildCardProperties;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Everything the gallery can show. To add a screen or popup, add one line to the matching group below. */
class GalleryScreens {
    private static final String[] NAMES = {"Jake", "Priya", "Sam", "Mia", "Leo", "Zoe", "Max"};
    private static final int[] FACE_COLOURS = {0xFFFFE0B2, 0xFFC8E6C9, 0xFFFFCDD2, 0xFFD1C4E9, 0xFFFFF9C4, 0xFFBBDEFB, 0xFFD7CCC8};
    private static final Runnable DO_NOTHING = () -> {
    };

    private final List<GalleryScreen> screens = new ArrayList<>();
    private String category;
    private int categoryIcon;
    private String group;
    private int icon;

    static List<GalleryScreen> all() {
        return new GalleryScreens().screens;
    }

    private GalleryScreens() {
        category("Menus", R.drawable.shots);
        group("Home", R.drawable.shots);
        screen("Home", HomeScreen.class, (c, i) -> pretendPlayers(c, 4));
        screen("Choose mode", HomeScreen.class, (c, i) -> pretendPlayers(c, 4), a -> call(a, "showGameModeDialog"));
        screen("Choose number", NumberChoice.class, (c, i) -> {
            pretendPlayers(c, 4);
            Game.getInstance().setPlayCards(false);
        });
        screen("How to play", InstructionsToPlay.class, (c, i) -> {
        });

        group("Settings", R.drawable.pencil);
        settings("All settings", null);
        settings("Game limits", "showLimitsDialog");
        settings("Quiz format", "showQuizDialog");
        settings("Wild card pool", "showContentDialog");
        settings("Game events", "showEventsDialog");
        settings("API connection", "showApiDialog");
        settings("Reset everything", "showResetDialog");

        group("Statistics", R.drawable.books);
        statistics("All players", a -> {
        });
        statistics("Player options", a -> call(a, "showOptionsDialog", statistic()));
        statistics("Edit statistics", a -> call(a, "showEditDialog", statistic()));
        statistics("Delete statistics", a -> call(a, "showDeleteConfirmationDialog", NAMES[0]));

        category("Players", R.drawable.selection);
        group("Table", R.drawable.selection);
        screen("Empty table", PlayerChoice.class, (c, i) -> choosePlayers(c));
        screen("4 seated", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> seat(a, 4));
        screen("7 seated", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> seat(a, 7));
        screen("Choose class", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> call(a, "chooseClass", 2));
        screen("Class abilities", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> {
            call(a, "chooseClass", 2);
            call(field(a, "classPicker"), "showDetails", ((PlayerChoice) a).generateCharacterClasses().get(8));
        });

        group("Create and edit", R.drawable.pencil);
        screen("New player", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> call(a, "chooseCharacterCreation"));
        screen("Edit player", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> call(a, "showEditPlayerOptionsDialog", firstPlayer(a)));
        screen("Edit name", PlayerChoice.class, (c, i) -> choosePlayers(c), a -> call(a, "showEditNameDialog", firstPlayer(a)));
        screen("Draw a portrait", DrawingPlayerModels.class, (c, i) -> {
        });
        screen("Random portrait", DrawingPlayerModels.class, (c, i) -> {
        }, a -> {
            a.findViewById(R.id.stickerTool).performClick();
            a.findViewById(R.id.rollFace).performClick();
        });

        category("Main game", R.drawable.dice);
        group("Rolls", R.drawable.dice);
        game("Normal", 100, SURVIVOR, a -> roll(a, 43));
        game("Tense", 8, SURVIVOR, a -> roll(a, 5));
        game("Lands on 0", 8, SURVIVOR, a -> {
            a.updateDrinkNumberCounter(3, true);
            roll(a, 0);
        });
        game("Saved from 0", 8, SURVIVOR, a -> {
            a.updateDrinkNumberCounter(3, true);
            PowerUps.gainPowerUp(current(), powerUp(PowerUps.GET_OUT_OF_JAIL));
            roll(a, 0);
        });

        group("Turns", R.drawable.tequila);
        game("New game", 100, SURVIVOR, a -> {
        });
        game("Getting tense", 12, SURVIVOR, a -> a.updateDrinkNumberCounter(7, true));
        game("One left", 1, SOLDIER, a -> a.updateDrinkNumberCounter(12, true));
        game("Glass overflowing", 500, SURVIVOR, a -> a.updateDrinkNumberCounter(GeneralSettingsLocalStore.fromContext(a).totalDrinkAmount() + 3, true));
        game("Two turns", 100, SURVIVOR, a -> {
            Game.getInstance().updateRepeatingTurns(current(), 1);
            a.renderPlayerUI(true);
        });
        game("Very long name", 100, SURVIVOR, a -> {
            current().setName("Bartholomew Wigglesworth");
            a.renderPlayerUI(true);
        });
        game("Ability cooling down", 100, ANGRY_JIM, a -> {
            current().setClassCooldown(ANGRY_JIM, 3);
            ActiveAbilities.updateClassAbilityButton(current());
        });
        game("Holding power-ups", 100, SURVIVOR, a -> {
            PowerUps.gainPowerUp(current(), powerUp(PowerUps.HIGH_STAKES));
            PowerUps.gainPowerUp(current(), powerUp(PowerUps.GET_OUT_OF_JAIL));
        });
        game("Several classes", 100, SURVIVOR, a -> {
            current().addClassChoice(SCIENTIST);
            a.renderPlayerUI(true);
        });

        group("Menu and help", R.drawable.books);
        game("Menu open", 100, SURVIVOR, a -> a.findViewById(R.id.btnMenu).performClick());
        game("Class details", 100, QUIZ_MAGICIAN, a -> a.mainActivityDialog.characterClassInformationDialog(current()));
        game("Class details, several", 100, SURVIVOR, a -> {
            current().addClassChoice(QUIZ_MAGICIAN);
            current().addClassChoice(GAMBLER);
            a.mainActivityDialog.characterClassInformationDialog(current());
        });
        game("How to play popup", 100, SURVIVOR, a -> a.mainActivityDialog.showInstructionDialog());

        group("Game modes", R.drawable.question);
        mode("Class Hunt", Game.GameMode.CLASS_HUNT);
        mode("Crazy", Game.GameMode.CRAZY);
        mode("Quiz Run", Game.GameMode.QUIZ_RUN);

        group("Events", R.drawable.tornado);
        game("One event", 100, SURVIVOR, a -> events("Archer: Drinking number increased by 2!"));
        game("Multiple events", 100, SURVIVOR, a -> events(
                "Witch: Jake hand 1 drink.",
                "Troll: The troll ate one of Priya's wildcards!",
                "Archer: Drinking number increased by 2!"));
        game("Catastrophe", 100, SURVIVOR, a -> a.mainActivityDialog.showDialog(
                "Every player must now complete two extra turns, and the drinking number is altered!",
                R.layout.game_catastrophe_dialog_box, R.id.dialogbox_textview));

        category("Wildcards and power-ups", R.drawable.playingcards);
        group("Wildcards", R.drawable.playingcards);
        quiz("Quiz: pick an answer", true);
        quiz("Quiz: say the answer", false);
        game("Quiz streak", 100, QUIZ_MAGICIAN, MainActivityGame::startQuizMagicianActiveSession);
        game("Task", 100, SURVIVOR, a -> a.handleSelectedCard(card("Try to balance a drink on your head for 5 seconds. Take 2 drinks if you fail.", null), "Task"));
        game("Truth", 100, SURVIVOR, a -> a.handleSelectedCard(card("Give out a drink if you have ever lied to get out of a date.", null), "Truth"));

        group("Power-ups", PowerUps.getPowerUpIcon(PowerUps.HIGH_STAKES));
        game("Win a power-up", 100, SURVIVOR, a -> PowerUps.getPowerUp(DO_NOTHING));
        game("Power-up details", 100, SURVIVOR, a -> PowerUps.showPowerUpDetails(powerUp(PowerUps.HIGH_STAKES), current()));
        game("Double or Nothing", 12, SURVIVOR, a -> {
            a.updateDrinkNumberCounter(5, true);
            PowerUps.gainPowerUp(current(), powerUp(PowerUps.DOUBLE_OR_NOTHING));
            roll(a, 0);
        });
        game("Split the Pain", 100, SURVIVOR, a -> call(PowerUps.class, "showSplitThePainRoulette", current(), DO_NOTHING));

        category("Classes", R.drawable.swissarmyknife);
        group("Gambler", getClassIcon(GAMBLER));
        game("Place a bet", 100, GAMBLER, a -> PassiveAbilities.showGamblerBetDialog(DO_NOTHING));
        game("Pick a rival", 100, GAMBLER, a -> ActiveAbilities.handleGamblerClass());
        gambler("Pick a game", "chooseGame");
        gambler("High Card Duel", "playHighCardDuel");
        gambler("Higher or Lower", "playHigherOrLower");
        gambler("Red or Black", "playRedOrBlack");

        group("Witch", getClassIcon(WITCH));
        game("Maths", 100, WITCH, a -> call(ActiveAbilities.class, "handleWitchMathGame", current()));
        game("Memory", 100, WITCH, a -> call(ActiveAbilities.class, "handleWitchMemoryGame", current()));
        game("Rune", 100, WITCH, a -> call(ActiveAbilities.class, "handleWitchRuneGame", current()));

        group("Other classes", R.drawable.swissarmyknife);
        game("Survivor halves the number", 100, SURVIVOR, a -> ActiveAbilities.handleSurvivorClass(current()));
        game("Troll's riddle", 100, TROLL, a -> ActiveAbilities.handleTrollClass(current()));
        game("Scientist", 100, SCIENTIST, a -> ActiveAbilities.handleScientistClass());
        game("Pick an ability", 100, SURVIVOR, a -> {
            current().addClassChoice(SCIENTIST);
            call(ActiveAbilities.class, "showActiveAbilitySelector", current(), current().getClassChoices());
        });

        category("Roulette", R.drawable.gunicon);
        group("Roulette", R.drawable.gunicon);
        screen("Choose chambers", NumberChoice.class, (c, i) -> {
            pretendPlayers(c, 4);
            Game.getInstance().setPlayCards(true);
        });
        roulette("Roulette game", a -> {
        });
        roulette("Accuse someone", a -> call(a, "bullshitActivity"));
        roulette("Safe", a -> ((SharedMainActivity) a).mainActivityDialog
                .showMainDialog("Safe! \n\nPriya dodged a bullet... Literally!\n\nYou have 5 bullets left!"));
        roulette("Eliminated", a -> call(a, "handleDeath", Game.getInstance().getPlayers().get(1)));

        category("Game over", R.drawable.drink);
        group("Game over", R.drawable.drink);
        gameOver("Game over", null);
        gameOver("Drinks split in two", NAMES[1]);
        screen("Roulette winner", EndRouletteGame.class, (c, i) -> {
            finishedGame(c);
            for (Player player : Game.getInstance().getPlayers()) {
                player.setTotalChamberNumberCount(6);
                player.setChamberList();
            }
            i.putExtra("VICTOR_NAME", NAMES[0]);
        });
    }

    /** A game set up with the choices made at the top of the gallery. */
    static GalleryScreen customGame(Game.GameMode mode, String currentPlayersClass, int number, int drinks, int players) {
        return new GalleryScreen("Set up a game", 0, "Set up a game", 0, "your game", MainActivityGame.class,
                (c, i) -> startGame(c, i, mode, number, currentPlayersClass, players),
                a -> ((MainActivityGame) a).updateDrinkNumberCounter(drinks - 1, true));
    }

    //-----------------------------------------------------Kinds of Screen---------------------------------------------------//

    private interface GameState {
        void run(MainActivityGame game) throws Exception;
    }

    /** A card on the gallery's first page. Its groups fold open inside it, unless there is only one. */
    private void category(String category, int icon) {
        this.category = category;
        categoryIcon = icon;
    }

    private void group(String group, int icon) {
        this.group = group;
        this.icon = icon;
    }

    private void screen(String name, Class<? extends Activity> activity, GalleryScreen.SetUp setUp) {
        screen(name, activity, setUp, a -> {
        });
    }

    private void screen(String name, Class<? extends Activity> activity, GalleryScreen.SetUp setUp, GalleryScreen.Show show) {
        screens.add(new GalleryScreen(category, categoryIcon, group, icon, name, activity, setUp, show));
    }

    private void game(String name, int startingNumber, String currentPlayersClass, GameState state) {
        screen(name, MainActivityGame.class,
                (c, i) -> startGame(c, i, Game.GameMode.CLASSIC, startingNumber, currentPlayersClass, 4),
                a -> state.run((MainActivityGame) a));
    }

    private void mode(String name, Game.GameMode mode) {
        screen(name, MainActivityGame.class, (c, i) -> startGame(c, i, mode, 100, NO_CLASS, 4));
    }

    private void quiz(String name, boolean multiChoice) {
        screen(name, MainActivityGame.class, (c, i) -> {
            startGame(c, i, Game.GameMode.CLASSIC, 100, SURVIVOR, 4);
            GeneralSettingsLocalStore.fromContext(c).setIsMultiChoice(multiChoice);
        }, a -> ((MainActivityGame) a).handleSelectedCard(card("Which planet has the most moons?", "Saturn"), "Quiz"));
    }

    private void gambler(String name, String gameMethod) {
        game(name, 100, GAMBLER, a -> {
            Class<?> type = Class.forName("com.mydomain.countingdowngame.mainActivity.classAbilities.GamblerGames");
            Constructor<?> constructor = type.getDeclaredConstructor(MainActivityGame.class, Player.class, Player.class);
            constructor.setAccessible(true);
            Object games = constructor.newInstance(a, current(), Game.getInstance().getPlayers().get(1));
            Field bet = type.getDeclaredField("bet");
            bet.setAccessible(true);
            bet.set(games, 3);
            call(games, gameMethod);
        });
    }

    private void roulette(String name, GalleryScreen.Show show) {
        screen(name, MainActivityRoulette.class, (c, i) -> {
            pretendPlayers(c, 4);
            Game.getInstance().reset();
            Game.getInstance().setPlayCards(true);
            i.putExtra("chamberNumberCount", 6);
        }, show);
    }

    private void gameOver(String name, String splitTarget) {
        screen(name, EndActivityGame.class, (c, i) -> {
            finishedGame(c);
            Game.getInstance().setSplitTarget(splitTarget);
        });
    }

    private void statistics(String name, GalleryScreen.Show show) {
        screen(name, Statistics.class, (c, i) -> pretendStatistics(c), show);
    }

    private void settings(String name, String popupMethod) {
        screen(name, SettingsMenu.class, (c, i) -> resetSettings(c), a -> {
            if (popupMethod != null) call(a, popupMethod);
        });
    }

    //-----------------------------------------------------Pretending---------------------------------------------------//

    private static List<Player> pretendPlayers(Context context, int seated) {
        List<Player> players = new ArrayList<>();
        List<Player> selected = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            Player player = new Player(context, String.valueOf(i), createFace(i), NAMES[i], null);
            players.add(player);
            if (i < seated) {
                player.setSelected(true);
                player.setSelectionOrder(i + 1);
                player.setClassChoice(SURVIVOR);
                selected.add(player);
            }
        }
        PlayerModelLocalStore store = PlayerModelLocalStore.fromContext(context);
        store.setPlayersJSON(new Gson().toJson(players));
        store.saveSelectedPlayers(selected);
        return selected;
    }

    private static void choosePlayers(Context context) {
        pretendPlayers(context, 0);
        Game.getInstance().setPlayCards(false);
        Game.getInstance().setGameMode(Game.GameMode.CLASSIC);
    }

    private static void seat(Activity activity, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            call(activity, "selectPlayer", ((List<?>) field(activity, "playerList")).get(i), SURVIVOR);
        }
    }

    // Undoes anything changed in the settings popups. Turning quizzes off there also turns off every question
    private static void resetSettings(Context context) {
        GeneralSettingsLocalStore.fromContext(context).clear();
        for (String cards : new String[]{"QuizPrefs", "TaskPrefs", "TruthPrefs"}) {
            WildCardSettingsLocalStore.fromContext(context, cards).clear();
        }
    }

    private static void startGame(Context context, Intent intent, Game.GameMode mode, int startingNumber, String currentPlayersClass, int playerCount) {
        List<Player> players = pretendPlayers(context, playerCount);
        for (Player player : players) {
            player.setClassChoice(mode == Game.GameMode.CLASSIC ? SURVIVOR : NO_CLASS);
        }
        players.get(0).setClassChoice(currentPlayersClass);
        PlayerModelLocalStore.fromContext(context).saveSelectedPlayers(players);

        resetSettings(context);
        GeneralSettingsLocalStore.fromContext(context).setIsCatastrophesActivated(false); // So nothing random covers the screen being looked at
        Game.getInstance().setPlayCards(false);
        Game.getInstance().setGameMode(mode);
        intent.putExtra("startingNumber", startingNumber);
    }

    // A real roll with the result already chosen, so the rest plays out as it does in a game
    private static void roll(MainActivityGame activity, int result) throws Exception {
        Game game = Game.getInstance();
        int number = game.getCurrentNumber();
        game.nextNumber();
        game.setCurrentNumber(result);
        activity.disableButtons();
        ((RollButtonView) activity.findViewById(R.id.btnGenerate)).setRolling(true);
        call(field(activity, "numberGenerator"), "runClassicMode", number, result);
    }

    private static void finishedGame(Context context) {
        List<Player> players = pretendPlayers(context, 4);
        Game game = Game.getInstance();
        game.reset();
        game.setGameMode(Game.GameMode.CLASSIC);
        game.setPlayers(context, players.size());
        game.setPlayerList(players);
        game.startGame(100, e -> {
        });
        int[] numbers = {74, 51, 38, 27, 12, 9, 3, 1, 0};
        for (int i = 0; i < numbers.length; i++) {
            game.recordTurn(players.get(i % players.size()), numbers[i]);
        }
        MainActivityGame.drinkNumberCounterInt = 8;
    }

    private static void pretendStatistics(Context context) {
        context.getSharedPreferences("PlayerStats", Context.MODE_PRIVATE).edit().clear().commit();
        for (int i = 0; i < NAMES.length; i++) {
            Statistics.savePlayerPhoto(context, NAMES[i], createFace(i));
            Statistics.saveGlobalTotalDrinkStat(context, 40 - i * 5, NAMES[i]);
            for (int games = 0; games < 9 - i; games++) Statistics.saveGlobalGamesPlayed(context, NAMES[i]);
            for (int games = 0; games < i; games++) Statistics.saveGlobalGamesLostStat(context, NAMES[i]);
        }
    }

    private static PlayerStatistic statistic() {
        return new PlayerStatistic(NAMES[0], 40, 0, 9, null);
    }

    private static String createFace(int index) {
        Bitmap bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(FACE_COLOURS[index]);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF021457);
        canvas.drawCircle(70, 85, 9, paint);
        canvas.drawCircle(130, 85, 9, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawArc(65, 80, 135, 145, 20, 140, false, paint);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        return Base64.encodeToString(out.toByteArray(), Base64.DEFAULT);
    }

    private static WildCardProperties card(String text, String answer) {
        return new WildCardProperties(text, true, false, answer, "Jupiter", "Mars", "Neptune", null);
    }

    private static void events(String... events) throws Exception {
        for (String event : events) {
            String[] parts = event.split(": ", 2);
            call(PassiveAbilities.class, "addPassiveMessage", parts[0], parts[1]);
        }
        PassiveAbilities.showCombinedPassives();
    }

    //-----------------------------------------------------Reaching In---------------------------------------------------//

    private static Player current() {
        return Game.getInstance().getCurrentPlayer();
    }

    private static Player firstPlayer(Activity activity) throws Exception {
        return (Player) ((List<?>) field(activity, "playerList")).get(0);
    }

    private static String powerUp(String type) {
        for (String powerUp : PowerUps.getPowerUps()) {
            if (PowerUps.getPowerUpType(powerUp).equals(type)) return powerUp;
        }
        throw new IllegalStateException("No power-up called " + type);
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    /** Runs a method the gallery can't normally see. The target is an object, or a class for its static methods. */
    private static void call(Object target, String name, Object... arguments) throws Exception {
        Class<?> type = target instanceof Class ? (Class<?>) target : target.getClass();
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterTypes().length == arguments.length) {
                method.setAccessible(true);
                method.invoke(target instanceof Class ? null : target, arguments);
                return;
            }
        }
        throw new NoSuchMethodException(type.getSimpleName() + "." + name);
    }
}
