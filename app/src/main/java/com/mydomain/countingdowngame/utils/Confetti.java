package com.mydomain.countingdowngame.utils;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.Random;

/** One burst of paper confetti. It is drawn rather than a GIF, so it stays sharp at any size. */
class Confetti {
    static final int DURATION = 2800;
    private static final int PIECES = 110;
    private static final float DRAG = 3.2f;
    private static final float GRAVITY = 620;
    private static final int[] COLOURS = {0xFFFF4D6D, 0xFFFFC53D, 0xFF2EC4B6, 0xFF3A86FF, 0xFF8338EC, 0xFFFF7A2F};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Piece[] pieces = new Piece[PIECES];
    private final float startX;
    private final float startY;
    private final float density;

    Confetti(float startX, float startY, float density) {
        this.startX = startX;
        this.startY = startY;
        this.density = density;
        Random random = new Random();
        for (int i = 0; i < PIECES; i++) pieces[i] = new Piece(random, COLOURS[i % COLOURS.length]);
    }

    void draw(Canvas canvas, float progress) {
        float seconds = progress * DURATION / 1000;
        float travelled = (1 - (float) Math.exp(-DRAG * seconds)) / DRAG; // Bursts out fast, then the air slows it
        float fallen = GRAVITY / DRAG * (seconds - travelled);
        int alpha = (int) (255 * Math.min(1, (1 - progress) * 4));

        for (Piece piece : pieces) {
            float x = piece.speedX * travelled + piece.sway * (float) Math.sin(piece.phase + 4 * seconds) * progress;
            float y = piece.speedY * travelled + fallen * piece.weight;
            canvas.save();
            canvas.translate(startX + x * density, startY + y * density);
            canvas.scale(density, density);
            canvas.rotate(piece.turn * seconds + (float) Math.toDegrees(piece.phase));
            canvas.scale(1, (float) Math.cos(piece.phase + piece.flutter * seconds)); // Tumbles like paper
            paint.setColor(piece.colour);
            paint.setAlpha(alpha);
            float half = piece.size / 2;
            if (piece.isRound) canvas.drawCircle(0, 0, half, paint);
            else canvas.drawRoundRect(-half, -half * 0.55f, half, half * 0.55f, 1, 1, paint);
            canvas.restore();
        }
    }

    private static class Piece {
        final int colour;
        final boolean isRound;
        final float size;
        final float speedX;
        final float speedY;
        final float weight;
        final float sway;
        final float phase;
        final float turn;
        final float flutter;

        Piece(Random random, int colour) {
            this.colour = colour;
            isRound = random.nextInt(4) == 0;
            size = isRound ? 6 + 3 * random.nextFloat() : 9 + 6 * random.nextFloat();
            double direction = Math.toRadians(-90 + 160 * (random.nextFloat() - 0.5f)); // Upwards, in a wide fan
            float speed = 250 + 850 * random.nextFloat();
            speedX = speed * (float) Math.cos(direction);
            speedY = speed * (float) Math.sin(direction);
            weight = 0.75f + 0.5f * random.nextFloat();
            sway = 8 + 14 * random.nextFloat();
            phase = (float) (2 * Math.PI * random.nextFloat());
            turn = 360 * (random.nextFloat() - 0.5f);
            flutter = 5 + 7 * random.nextFloat();
        }
    }
}
