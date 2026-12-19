package com.mydomain.countingdowngame.playerChoice.drawing;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.SeekBar;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.utils.ButtonUtilsActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import io.github.muddz.styleabletoast.StyleableToast;

import yuku.ambilwarna.AmbilWarnaDialog;

public class DrawingPlayerModels extends ButtonUtilsActivity {
    private DrawingViewPlayerModels drawingView;
    private Button btnCancel;
    private Button btnSave;
    private Button colorButton;
    private Button eraserButton;
    private SeekBar penSizeSeekBar;
    private int currentColor;
    public static final String EXTRA_DRAWING_PATH = "drawingPath";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.player_choice_drawing_activity);
        initializeViews();
        setupButtonListeners();
        setupSeekBarListener();
    }

    private void initializeViews() {
        btnCancel = findViewById(R.id.cancelButton);
        btnSave = findViewById(R.id.saveButton);
        colorButton = findViewById(R.id.colorButton);
        eraserButton = findViewById(R.id.eraserButton);
        penSizeSeekBar = findViewById(R.id.penSizeSeekBar);
        drawingView = findViewById(R.id.drawingView);
        setDefaultPenSize();
    }

    private void setupButtonListeners() {
        btnUtils.setButton(btnSave, this::saveDrawing);
        btnUtils.setButton(btnCancel, this::cancelDrawing);
        btnUtils.setButton(colorButton, () -> {
            showColorPickerDialog();
            // The size slider controls the eraser in eraser mode, so leave it alone
            if (!drawingView.isEraserMode()) setDefaultPenSize();
        });
        btnUtils.setButton(eraserButton, this::toggleEraserMode);
    }

    //-----------------------------------------------------Seekbar Functionality---------------------------------------------------//
    private void setupSeekBarListener() {
        penSizeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (drawingView.isEraserMode()) {
                    float eraserSize = calculateEraserSizeFromProgress(progress);
                    drawingView.setEraserSize(eraserSize);
                } else {
                    float penSize = calculatePenSizeFromProgress(progress);
                    drawingView.setPenSize(penSize);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }


    //-----------------------------------------------------Button Functionality---------------------------------------------------//

    private void saveDrawing() {
        Bitmap drawnBitmap = drawingView.getDrawingBitmap();

        // Pass a file path, as a detailed drawing can be too large to send in an Intent
        File file = new File(getCacheDir(), "drawing.png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            drawnBitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            Log.e("DrawingPlayerModels", "Failed to save drawing", e);
            StyleableToast.makeText(this, "Couldn't save your drawing.", R.style.newToast).show();
            return;
        }

        Intent intent = new Intent();
        intent.putExtra(EXTRA_DRAWING_PATH, file.getAbsolutePath());
        setResult(RESULT_OK, intent);
        finish();
    }

    private void cancelDrawing() {
        setResult(RESULT_CANCELED);
        finish();
    }

    private void showColorPickerDialog() {
        AmbilWarnaDialog colorPickerDialog = new AmbilWarnaDialog(DrawingPlayerModels.this, currentColor,
                new AmbilWarnaDialog.OnAmbilWarnaListener() {
                    @Override
                    public void onOk(AmbilWarnaDialog dialog, int color) {
                        currentColor = color;
                        drawingView.setCurrentColor(currentColor);
                    }

                    @Override
                    public void onCancel(AmbilWarnaDialog dialog) {
                        // Cancelled
                    }
                });
        colorPickerDialog.show();
    }

    private void toggleEraserMode() {
        boolean isEraserMode = !drawingView.isEraserMode();
        drawingView.setEraserMode(isEraserMode);

        if (isEraserMode) {
            float eraserSize = calculateEraserSizeFromProgress(penSizeSeekBar.getProgress());
            drawingView.setEraserSize(eraserSize);
            eraserButton.setText("Draw\nMode");
        } else {
            float penSize = calculatePenSizeFromProgress(penSizeSeekBar.getProgress());
            drawingView.setPenSize(penSize);
            eraserButton.setText("Eraser\nMode");
        }
    }


    private void setDefaultPenSize() {
        int maxProgress = penSizeSeekBar.getMax();
        int defaultProgress = (int) (maxProgress * 0.8); // 40% of max progress
        penSizeSeekBar.setProgress(defaultProgress);
        float penSize = calculatePenSizeFromProgress(defaultProgress);
        drawingView.setPenSize(penSize);
    }

    private float calculatePenSizeFromProgress(int progress) {
        float maxPenSize = 20.0f;
        float progressRatio = (float) progress / penSizeSeekBar.getMax();
        float calculatedSize = maxPenSize * progressRatio;

        Log.d("PenSizeCalc", "Progress: " + progress + "/" + penSizeSeekBar.getMax() +
                ", Ratio: " + progressRatio + ", PenSize: " + calculatedSize);

        return calculatedSize;
    }


    private float calculateEraserSizeFromProgress(int progress) {
        float maxEraserSize = 90.0f;
        float progressRatio = (float) progress / penSizeSeekBar.getMax();
        float calculatedSize = maxEraserSize * progressRatio;

        Log.d("EraserSizeCalc", "Progress: " + progress + "/" + penSizeSeekBar.getMax() +
                ", Ratio: " + progressRatio + ", EraserSize: " + calculatedSize);

        return calculatedSize;
    }
}
