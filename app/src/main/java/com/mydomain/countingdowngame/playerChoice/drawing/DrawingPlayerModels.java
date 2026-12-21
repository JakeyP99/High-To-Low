package com.mydomain.countingdowngame.playerChoice.drawing;

import static android.widget.LinearLayout.LayoutParams.MATCH_PARENT;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.playerChoice.drawing.DrawingViewPlayerModels.Tool;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import io.github.muddz.styleabletoast.StyleableToast;
import yuku.ambilwarna.AmbilWarnaDialog;

/** Draws a player's portrait. One tool is out at a time, with only its own choices in the tray. */
public class DrawingPlayerModels extends ButtonUtilsActivity {
    public static final String EXTRA_DRAWING_PATH = "drawingPath";
    private static final int[] TOOL_BUTTONS = {R.id.penTool, R.id.fillTool, R.id.eraserTool, R.id.stickerTool}; // In the order of Tool
    private static final int[] COLORS = {
            0xFF000000, 0xFFFFFFFF, 0xFFE5394B, 0xFFFF9330, 0xFFFFE14D, 0xFF46B35A, 0xFF3D7DFF,
            0xFF9455D3, 0xFFFF7FB5, 0xFFFFD9B3, 0xFFD9A066, 0xFF6B3F22, 0xFF9E9E9E};
    private static final String[] COLOR_NAMES = {
            "Black", "White", "Red", "Orange", "Yellow", "Green", "Blue",
            "Purple", "Pink", "Peach", "Tan", "Brown", "Grey"};
    private static final int[] SIZES = {8, 18, 34, 60};

    private final List<DrawingTile> colorTiles = new ArrayList<>();
    private final List<DrawingTile> sizeTiles = new ArrayList<>();
    private DrawingViewPlayerModels drawingView;
    private Tool tool = Tool.PEN;
    private int penSize = 1;
    private int eraserSize = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.player_choice_drawing_activity);
        drawingView = findViewById(R.id.drawingView);
        drawingView.setOnChange(this::updateUndo);
        fillTrays();

        for (Tool choice : Tool.values()) {
            btnUtils.setStyledButton(findViewById(TOOL_BUTTONS[choice.ordinal()]), () -> chooseTool(choice));
        }
        btnUtils.setStyledButton(findViewById(R.id.undoButton), drawingView::undo);
        btnUtils.setStyledButton(findViewById(R.id.clearButton), drawingView::clear);
        btnUtils.setStyledButton(findViewById(R.id.cancelButton), this::finish);
        btnUtils.setStyledButton(findViewById(R.id.saveButton), this::showOffDrawing);
        chooseColor(0);
        chooseTool(Tool.PEN);
        updateUndo();
    }

    // Undo and start again only do something once there is a drawing
    private void updateUndo() {
        for (int id : new int[]{R.id.undoButton, R.id.clearButton}) {
            View button = findViewById(id);
            button.setEnabled(drawingView.canUndo());
            button.setAlpha(drawingView.canUndo() ? 1 : 0.25f);
        }
    }

    //-----------------------------------------------------Tools---------------------------------------------------//

    private void chooseTool(Tool choice) {
        tool = choice;
        drawingView.setTool(tool);
        float lift = 6 * getResources().getDisplayMetrics().density;
        for (int i = 0; i < TOOL_BUTTONS.length; i++) {
            View button = findViewById(TOOL_BUTTONS[i]);
            button.setSelected(i == tool.ordinal());
            button.animate().translationY(button.isSelected() ? -lift : 0).setDuration(150);
        }
        show(R.id.sizeTray, tool == Tool.PEN || tool == Tool.ERASER);
        show(R.id.colorTray, tool == Tool.PEN || tool == Tool.FILL);
        show(R.id.stickerTray, tool == Tool.STICKERS);
        updateSize();
    }

    private void show(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void chooseSize(int size) {
        if (tool == Tool.ERASER) {
            eraserSize = size;
        } else {
            penSize = size;
        }
        updateSize();
    }

    // The pen and the eraser each keep their own size
    private void updateSize() {
        drawingView.setPenSize(SIZES[penSize]);
        drawingView.setEraserSize(SIZES[eraserSize] * 1.6f);
        for (int i = 0; i < sizeTiles.size(); i++) {
            sizeTiles.get(i).setChosen(i == (tool == Tool.ERASER ? eraserSize : penSize));
        }
    }

    // The pot after the last colour mixes any colour
    private void chooseColor(int index) {
        if (index < COLORS.length) drawingView.setColor(COLORS[index]);
        for (int i = 0; i < colorTiles.size(); i++) {
            colorTiles.get(i).setChosen(i == index);
        }
    }

    private void mixColor() {
        new AmbilWarnaDialog(this, drawingView.getColor(), new AmbilWarnaDialog.OnAmbilWarnaListener() {
            @Override
            public void onOk(AmbilWarnaDialog dialog, int color) {
                drawingView.setColor(color);
                chooseColor(COLORS.length);
            }

            @Override
            public void onCancel(AmbilWarnaDialog dialog) {
                // Keep the old colour
            }
        }).show();
    }

    //-----------------------------------------------------Trays---------------------------------------------------//

    private void fillTrays() {
        LinearLayout sizeTray = findViewById(R.id.sizeTray);
        for (int i = 0; i < SIZES.length; i++) {
            int size = i;
            DrawingTile tile = DrawingTile.size(this, "Size " + (i + 1), 5 + i * 7, () -> chooseSize(size));
            sizeTiles.add(tile);
            int width = getResources().getDimensionPixelSize(R.dimen.drawing_size_tile);
            sizeTray.addView(tile, new LinearLayout.LayoutParams(width, MATCH_PARENT));
        }

        for (int i = 0; i < COLORS.length; i++) {
            int color = i;
            colorTiles.add(DrawingTile.paintPot(this, COLOR_NAMES[i], COLORS[i], () -> chooseColor(color)));
        }
        colorTiles.add(DrawingTile.rainbowPot(this, this::mixColor));
        addRows(findViewById(R.id.colorTray), colorTiles, 7);

        List<View> stickers = new ArrayList<>();
        stickers.add(createDice());
        for (Sticker sticker : Sticker.values()) {
            stickers.add(DrawingTile.sticker(this, sticker, () -> drawingView.addSticker(sticker)));
        }
        addRows(findViewById(R.id.stickerTray), stickers, 5);
    }

    private void addRows(LinearLayout tray, List<? extends View> tiles, int perRow) {
        LinearLayout row = null;
        for (int i = 0; i < tiles.size(); i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER);
                row.setClipChildren(false);
                tray.addView(row, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
            }
            row.addView(tiles.get(i), new LinearLayout.LayoutParams(0, MATCH_PARENT, 1));
        }
    }

    // Rolls a random face
    private View createDice() {
        ImageView dice = new ImageView(this);
        dice.setId(R.id.rollFace);
        dice.setImageResource(R.drawable.dice);
        dice.setContentDescription("Random face");
        int padding = getResources().getDimensionPixelSize(R.dimen.drawing_dice_padding);
        dice.setPadding(padding, padding, padding, padding);
        btnUtils.setStyledButton(dice, () -> {
            dice.setRotation(0);
            dice.animate().rotation(360).setDuration(400);
            drawingView.rollFace();
        });
        return dice;
    }

    //-----------------------------------------------------Finishing---------------------------------------------------//

    // The portrait spins like a coin before it joins the game
    private void showOffDrawing() {
        if (!drawingView.isEnabled()) return; // Already on its way
        findViewById(R.id.saveButton).setEnabled(false);
        drawingView.setEnabled(false);
        drawingView.setCameraDistance(12000 * getResources().getDisplayMetrics().density);
        drawingView.animate().rotationY(360).scaleX(0.85f).scaleY(0.85f).setDuration(650).withEndAction(() -> {
            if (!isFinishing() && !isDestroyed()) saveDrawing();
        });
    }

    private void saveDrawing() {
        // Pass a file path, as a detailed drawing can be too large to send in an Intent
        File file = new File(getCacheDir(), "drawing.png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            drawingView.getPortrait().compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            Log.e("DrawingPlayerModels", "Failed to save drawing", e);
            StyleableToast.makeText(this, "Couldn't save your drawing.", R.style.newToast).show();
            drawingView.setRotationY(0);
            drawingView.setScaleX(1);
            drawingView.setScaleY(1);
            drawingView.setEnabled(true);
            findViewById(R.id.saveButton).setEnabled(true);
            return;
        }

        setResult(RESULT_OK, new Intent().putExtra(EXTRA_DRAWING_PATH, file.getAbsolutePath()));
        finish();
    }
}
