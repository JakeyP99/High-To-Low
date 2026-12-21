package com.mydomain.countingdowngame.playerChoice.drawing;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.mydomain.countingdowngame.R;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * The round portrait being drawn, the same shape as it has in the game.
 * Stickers can be moved until something is painted over them, then they become part of the picture.
 */
public class DrawingViewPlayerModels extends View {
    enum Tool {PEN, FILL, ERASER, STICKERS}

    private static final int SIZE = 640; // Pixels across the picture, however big it is on the screen
    private static final int MAX_UNDOS = 12;
    private static final int[] BACKGROUNDS = {0xFFFFD9B3, 0xFFD9A066, 0xFF8A5A34, 0xFFA8E6A1, 0xFFFFE14D, 0xFF9CCBFF, 0xFFFFB3D1, 0xFFC9A7F0};

    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint smooth = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path circle = new Path();
    private final Path stroke = new Path();
    private final Random random = new Random();
    private final Deque<Picture> undos = new ArrayDeque<>();
    private Picture picture = new Picture();
    private Canvas pictureCanvas = new Canvas(picture.bitmap);
    private Runnable onChange = () -> {
    };

    private Tool tool = Tool.PEN;
    private int color = Color.BLACK;
    private float penSize;
    private float eraserSize;

    private boolean isStroking;
    private float lastX, lastY, middleX, middleY;
    private Placed held;
    private boolean hasMoved;
    private float fingerDistance, fingerAngle;
    private List<Placed> dropping = Collections.emptyList();
    private float dropSize = 1;

    public DrawingViewPlayerModels(Context context, AttributeSet attrs) {
        super(context, attrs);
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeJoin(Paint.Join.ROUND);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(ContextCompat.getColor(context, R.color.bluedark));
        ring.setStrokeWidth(5 * getResources().getDisplayMetrics().density);
    }

    void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }

    void setTool(Tool tool) {
        this.tool = tool;
        isStroking = false;
        held = null;
    }

    void setColor(int color) {
        this.color = color;
    }

    int getColor() {
        return color;
    }

    void setPenSize(float size) {
        penSize = size;
    }

    void setEraserSize(float size) {
        eraserSize = size;
    }

    /** The finished picture, with its stickers stuck down. */
    Bitmap getPortrait() {
        Bitmap portrait = picture.bitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(portrait);
        for (Placed placed : picture.stickers) placed.draw(canvas, 1);
        return portrait;
    }

    //-----------------------------------------------------Undo---------------------------------------------------//

    private static class Picture {
        final Bitmap bitmap;
        final List<Placed> stickers = new ArrayList<>();
        boolean isPlain = true; // One colour all over, with nothing drawn on it

        Picture() {
            bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
        }

        Picture(Picture other) {
            bitmap = other.bitmap.copy(Bitmap.Config.ARGB_8888, true);
            for (Placed placed : other.stickers) stickers.add(new Placed(placed));
            isPlain = other.isPlain;
        }
    }

    boolean canUndo() {
        return !undos.isEmpty();
    }

    void undo() {
        if (canUndo()) show(undos.pop());
    }

    /** Starts again. This can be undone too. */
    void clear() {
        remember();
        show(new Picture());
    }

    private void remember() {
        undos.push(new Picture(picture));
        if (undos.size() > MAX_UNDOS) undos.removeLast();
        onChange.run();
    }

    private void show(Picture picture) {
        this.picture = picture;
        pictureCanvas = new Canvas(picture.bitmap);
        isStroking = false;
        held = null;
        onChange.run();
        invalidate();
    }

    //-----------------------------------------------------Pen and Eraser---------------------------------------------------//

    @SuppressLint("ClickableViewAccessibility") // Drawing needs a finger
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        if (tool == Tool.STICKERS) {
            moveStickers(event);
        } else {
            paint(event);
        }
        invalidate();
        return true;
    }

    private void paint(MotionEvent event) {
        float x = toPicture(event.getX(), getWidth());
        float y = toPicture(event.getY(), getHeight());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getDistanceFromMiddle(x, y) > SIZE * (tool == Tool.FILL ? 0.49f : 0.56f)) return;
                remember();
                stickDown();
                if (tool == Tool.FILL) {
                    fill((int) x, (int) y);
                } else {
                    startStroke(x, y);
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (!isStroking) return;
                for (int i = 0; i < event.getHistorySize(); i++) {
                    continueStroke(toPicture(event.getHistoricalX(i), getWidth()), toPicture(event.getHistoricalY(i), getHeight()));
                }
                continueStroke(x, y);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getActionIndex() == 0) endStroke(); // Another finger would jump the line across
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                endStroke();
                break;
            default:
                break;
        }
    }

    private void startStroke(float x, float y) {
        isStroking = true;
        picture.isPlain = false;
        brush.setColor(tool == Tool.ERASER ? Color.WHITE : color);
        brush.setStrokeWidth(tool == Tool.ERASER ? eraserSize : penSize);
        lastX = middleX = x;
        lastY = middleY = y;
        pictureCanvas.drawPoint(x, y, brush); // A tap leaves a dot
    }

    // Curves through the points halfway between touches, so lines are smooth
    private void continueStroke(float x, float y) {
        float nextX = (lastX + x) / 2;
        float nextY = (lastY + y) / 2;
        stroke.rewind();
        stroke.moveTo(middleX, middleY);
        stroke.quadTo(lastX, lastY, nextX, nextY);
        pictureCanvas.drawPath(stroke, brush);
        middleX = nextX;
        middleY = nextY;
        lastX = x;
        lastY = y;
    }

    private void endStroke() {
        if (isStroking) pictureCanvas.drawLine(middleX, middleY, lastX, lastY, brush);
        isStroking = false;
    }

    private void stickDown() {
        if (picture.stickers.isEmpty()) return;
        for (Placed placed : picture.stickers) placed.draw(pictureCanvas, 1);
        picture.stickers.clear();
        picture.isPlain = false;
    }

    //-----------------------------------------------------Paint Bucket---------------------------------------------------//

    private void fill(int startX, int startY) {
        int[] pixels = new int[SIZE * SIZE];
        picture.bitmap.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE);
        int start = startY * SIZE + startX;
        int from = pixels[start];
        boolean[] filled = new boolean[pixels.length];
        int[] waiting = new int[pixels.length];
        int count = 1;
        waiting[0] = start;
        filled[start] = true;
        int[] steps = {1, -1, SIZE, -SIZE};

        // The circle stops short of the picture's sides, so the steps can't leave it
        for (int i = 0; i < count; i++) {
            for (int step : steps) {
                int next = waiting[i] + step;
                if (filled[next] || !isInside(next) || getDifference(pixels[next], from) > 40) continue;
                filled[next] = true;
                waiting[count++] = next;
            }
        }

        // Blends into the soft edge of each line, which would otherwise be left as a pale halo
        int[] result = pixels.clone();
        for (int i = 0; i < count; i++) {
            result[waiting[i]] = color;
            for (int step : steps) {
                int edge = waiting[i] + step;
                if (filled[edge] || !isInside(edge)) continue;
                int line = pixels[edge + step];
                int whole = getDifference(line, from);
                float amount = whole == 0 ? 1 : Math.min(1, (float) getDifference(pixels[edge], from) / whole);
                result[edge] = blend(color, line, amount);
            }
        }
        picture.bitmap.setPixels(result, 0, SIZE, 0, 0, SIZE, SIZE);
    }

    private static boolean isInside(int pixel) {
        int dx = pixel % SIZE - SIZE / 2;
        int dy = pixel / SIZE - SIZE / 2;
        int radius = SIZE / 2 - 3;
        return dx * dx + dy * dy < radius * radius;
    }

    private static int getDifference(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b)) + Math.abs(Color.blue(a) - Color.blue(b));
    }

    private static int blend(int a, int b, float amount) {
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * amount),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * amount),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * amount));
    }

    //-----------------------------------------------------Stickers---------------------------------------------------//

    private static class Placed {
        final Sticker sticker;
        float x;
        float y;
        float scale = 1;
        float angle;

        Placed(Sticker sticker) {
            this.sticker = sticker;
            x = SIZE / 2f + sticker.startX;
            y = SIZE / 2f + sticker.startY;
        }

        Placed(Placed other) {
            sticker = other.sticker;
            x = other.x;
            y = other.y;
            scale = other.scale;
            angle = other.angle;
        }

        void draw(Canvas canvas, float size) {
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(angle);
            canvas.scale(scale * size, scale * size);
            sticker.draw(canvas);
            canvas.restore();
        }

        boolean isAt(float touchX, float touchY) {
            double turn = Math.toRadians(-angle);
            double across = (touchX - x) * Math.cos(turn) - (touchY - y) * Math.sin(turn);
            double down = (touchX - x) * Math.sin(turn) + (touchY - y) * Math.cos(turn);
            return Math.abs(across) < sticker.width * scale / 2 + 15 && Math.abs(down) < sticker.height * scale / 2 + 15;
        }

        boolean isOffPortrait() {
            return getDistanceFromMiddle(x, y) > SIZE / 2f;
        }
    }

    void addSticker(Sticker sticker) {
        remember();
        Placed placed = new Placed(sticker);
        for (Placed other : picture.stickers) {
            if (other.sticker == sticker) { // So a second one can be seen
                placed.x += 30;
                placed.y += 30;
            }
        }
        picture.stickers.add(placed);
        dropIn(Collections.singletonList(placed));
    }

    /** Puts together a random face, keeping anything drawn by hand. */
    void rollFace() {
        remember();
        if (picture.isPlain) {
            int background = picture.bitmap.getPixel(SIZE / 2, SIZE / 2);
            int next = background;
            while (next == background) next = BACKGROUNDS[random.nextInt(BACKGROUNDS.length)];
            picture.bitmap.eraseColor(next);
        }
        List<Placed> face = new ArrayList<>();
        if (random.nextInt(3) == 0) face.add(new Placed(Sticker.ROSY_CHEEKS));
        face.add(new Placed(pick(Sticker.GRIN, Sticker.TONGUE)));
        if (random.nextInt(3) == 0) face.add(new Placed(Sticker.MOUSTACHE));
        face.add(new Placed(pick(Sticker.GOOGLY_EYES, Sticker.DIZZY_EYES, Sticker.SUNGLASSES)));
        if (random.nextInt(3) > 0) face.add(new Placed(pick(Sticker.CROWN, Sticker.PARTY_HAT)));
        for (Placed placed : face) placed.angle = random.nextInt(17) - 8;
        picture.stickers.clear();
        picture.stickers.addAll(face);
        dropIn(face);
    }

    private Sticker pick(Sticker... choices) {
        return choices[random.nextInt(choices.length)];
    }

    private void dropIn(List<Placed> stickers) {
        dropping = stickers;
        ValueAnimator drop = ValueAnimator.ofFloat(0.3f, 1).setDuration(320);
        drop.setInterpolator(new OvershootInterpolator(2.5f));
        drop.addUpdateListener(a -> {
            if (dropping != stickers) return; // Another has been added since
            dropSize = (float) a.getAnimatedValue();
            invalidate();
        });
        drop.start();
    }

    // One finger moves a sticker, two resize and turn it, and dragging it off the portrait throws it away
    private void moveStickers(MotionEvent event) {
        float x = toPicture(event.getX(), getWidth());
        float y = toPicture(event.getY(), getHeight());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                held = null;
                hasMoved = false;
                for (Placed placed : picture.stickers) {
                    if (placed.isAt(x, y)) held = placed;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (held == null) return;
                if (!hasMoved) {
                    if (event.getPointerCount() == 1 && Math.hypot(x - lastX, y - lastY) < 8) return;
                    hasMoved = true;
                    remember();
                    picture.stickers.remove(held);
                    picture.stickers.add(held); // On top of the others
                }
                held.x += x - lastX;
                held.y += y - lastY;
                if (event.getPointerCount() > 1) {
                    held.scale = Math.max(0.35f, Math.min(2.2f, held.scale * getFingerDistance(event) / fingerDistance));
                    held.angle += getFingerAngle(event) - fingerAngle;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (held != null && held.isOffPortrait()) picture.stickers.remove(held);
                held = null;
                break;
            default:
                break;
        }

        // Once the first finger is lifted, the other one carries on from where it is
        int leading = event.getActionMasked() == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == 0 ? 1 : 0;
        lastX = toPicture(event.getX(leading), getWidth());
        lastY = toPicture(event.getY(leading), getHeight());
        if (event.getPointerCount() > 1) {
            fingerDistance = getFingerDistance(event);
            fingerAngle = getFingerAngle(event);
        }
    }

    private static float getFingerDistance(MotionEvent event) {
        return Math.max(1, (float) Math.hypot(event.getX(1) - event.getX(0), event.getY(1) - event.getY(0)));
    }

    private static float getFingerAngle(MotionEvent event) {
        return (float) Math.toDegrees(Math.atan2(event.getY(1) - event.getY(0), event.getX(1) - event.getX(0)));
    }

    //-----------------------------------------------------Showing It---------------------------------------------------//

    private float getScale() {
        return Math.max(1, Math.min(getWidth(), getHeight()) - ring.getStrokeWidth()) / SIZE;
    }

    private float toPicture(float position, int length) {
        return (position - length / 2f) / getScale() + SIZE / 2f;
    }

    private static double getDistanceFromMiddle(float x, float y) {
        return Math.hypot(x - SIZE / 2f, y - SIZE / 2f);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        // Drawing in from the side shouldn't count as swiping back
        ViewCompat.setSystemGestureExclusionRects(this, Collections.singletonList(new Rect(0, 0, width, height)));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float radius = SIZE / 2f;
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.save();
        canvas.scale(getScale(), getScale());
        canvas.translate(-radius, -radius);
        circle.rewind();
        circle.addCircle(radius, radius, radius, Path.Direction.CW);
        canvas.clipPath(circle);
        canvas.drawBitmap(picture.bitmap, 0, 0, smooth);
        for (Placed placed : picture.stickers) {
            if (placed != held) placed.draw(canvas, dropping.contains(placed) ? dropSize : 1);
        }
        canvas.restore();
        canvas.drawCircle(0, 0, radius * getScale(), ring);

        if (held != null) { // Shown whole while it is carried, and small once letting go would remove it
            canvas.scale(getScale(), getScale());
            canvas.translate(-radius, -radius);
            held.draw(canvas, held.isOffPortrait() ? 0.6f : 1.06f);
        }
    }
}
