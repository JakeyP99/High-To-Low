package com.mydomain.countingdowngame.mainActivity.classAbilities;

import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.mainActivity.MainActivityGame;
import com.mydomain.countingdowngame.mainActivity.wildCards.PowerUps;
import com.mydomain.countingdowngame.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Witch's memory potion, one quick round so the table isn't kept waiting: seven ingredients light up once,
 * then the Witch adds them back in the same order. Each right one fills the cauldron a level; the first mistake ends it.
 */
class WitchMemoryGame {
    static final int WEAK = 2, STRONG = 5, GODLIKE = 7; // Ingredients needed for each potion
    private static final int SHOW_EVERY = 600;          // ms between ingredients while they're shown
    private static final int SHOW_FOR = 300;            // ms each one stays fully lit; it goes dark before the next

    private final MainActivityGame activity;
    private final Player player;
    private final Handler handler = new Handler(Looper.getMainLooper());
    final List<Integer> recipe = new ArrayList<>();
    private final MemoryTileView[] tiles = new MemoryTileView[4];
    private AlertDialog dialog;
    private CauldronView cauldron;
    private TextView status;
    int added;               // Right ingredients so far
    boolean isPlayerTurn;
    private boolean isOver;

    WitchMemoryGame(MainActivityGame activity, Player player) {
        this.activity = activity;
        this.player = player;
        Random random = new Random();
        for (int i = 0; i < GODLIKE; i++) recipe.add(random.nextInt(tiles.length));
    }

    void show() {
        View view = activity.getLayoutInflater().inflate(R.layout.game_witch_potion_memory, null);
        cauldron = view.findViewById(R.id.memory_cauldron);
        status = view.findViewById(R.id.memory_status);
        int[] ids = {R.id.memory_tile_0, R.id.memory_tile_1, R.id.memory_tile_2, R.id.memory_tile_3};
        for (int i = 0; i < tiles.length; i++) {
            int ingredient = i;
            tiles[i] = view.findViewById(ids[i]);
            tiles[i].setOnClickListener(v -> add(ingredient));
        }

        View start = view.findViewById(R.id.btn_start);
        activity.btnUtils.setStyledButton(start, () -> {
            start.setVisibility(View.GONE);
            ActiveAbilities.startMiniGame = true;
            showRecipe();
        });

        dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme).setView(view).setCancelable(false).create();
        dialog.setOnDismissListener(d -> {
            isOver = true;
            handler.removeCallbacksAndMessages(null);
        });
        dialog.show();
    }

    private void showRecipe() {
        status.setText("Watch the ingredients");
        for (int i = 0; i < recipe.size(); i++) {
            MemoryTileView tile = tiles[recipe.get(i)];
            handler.postDelayed(() -> tile.flash(SHOW_FOR), 600 + (long) i * SHOW_EVERY);
        }
        handler.postDelayed(() -> {
            status.setText("Your turn!");
            isPlayerTurn = true;
        }, 600 + (long) recipe.size() * SHOW_EVERY);
    }

    private void add(int ingredient) {
        if (!isPlayerTurn || isOver) return;
        tiles[ingredient].performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);

        if (recipe.get(added) != ingredient) {
            isPlayerTurn = false;
            tiles[ingredient].shake();
            MemoryTileView right = tiles[recipe.get(added)];
            handler.postDelayed(() -> right.flash(700), 350);
            cauldron.spoil();
            status.setText("Wrong ingredient!");
            finishIn(1700);
            return;
        }

        tiles[ingredient].flash(220);
        added++;
        cauldron.fillTo(added);
        if (added == recipe.size()) {
            isPlayerTurn = false;
            status.setText("Perfect brew!");
            finishIn(1500);
        }
    }

    private void finishIn(int delay) {
        handler.postDelayed(() -> {
            if (!dialog.isShowing()) return;
            dialog.dismiss();
            showResult();
        }, delay);
    }

    private void showResult() {
        String name = player.getName();
        String got = added + " of " + GODLIKE + " ingredients";
        String description;
        if (added < WEAK) {
            description = "The potion turned to sludge (" + got + ").\n\n" + name + " take 2 drinks!";
            player.incrementDrinksTakenByWitch(2);
        } else if (added < STRONG) {
            description = "A weak potion (" + got + ").\n\n" + name + " hand out 1 drink.";
            player.incrementDrinksHandedOutByWitch(1);
        } else if (added < GODLIKE) {
            description = "A strong potion (" + got + ")!\n\n" + name + " hand out 3 drinks!";
            player.incrementDrinksHandedOutByWitch(3);
        } else {
            description = "A godlike brew!\n\n" + name + " is immune to landing on 0 once!";
            PowerUps.gainImmunity(player);
        }
        activity.mainActivityDialog.showDialog("Witch's Active!", description, R.layout.game_main_dialog, R.id.class_textview, R.id.description_textview, null);
    }
}
