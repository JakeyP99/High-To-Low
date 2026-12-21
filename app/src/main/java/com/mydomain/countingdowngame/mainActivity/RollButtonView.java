package com.mydomain.countingdowngame.mainActivity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.home.HomeFrameClock;

import java.util.Random;

/**
 * The round button around the number, drawn as a glass seen side on. It holds the drinks the loser has to take, sloshes
 * when rolled and stays level when the phone is tilted. The number beats like a heart as 0 gets more likely.
 */
public class RollButtonView extends View implements SensorEventListener {
    private static final int DASHES = 24;
    private static final float ROLL_SPEED = 260; // Degrees per second
    private static final float SLAM_SECONDS = 0.45f;
    private static final float HEARTBEAT_FROM = 0.5f; // Tension at which the number starts beating, a bit above 30
    private static final int DROPLETS = 9;
    private static final float SPLASH_SECONDS = 0.8f;
    private static final float MAX_TILT = 28;

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wave = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint drink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path glass = new Path();
    private final Path surface = new Path();
    private final HomeFrameClock clock = new HomeFrameClock();
    private final Random random = new Random();
    private final float density = getResources().getDisplayMetrics().density;
    // Each droplet: sideways and upwards speed in glass sizes per second, and radius in dp
    private final float[][] droplets = new float[DROPLETS][3];
    private View number;
    private boolean isRolling;
    private float angle;
    private float beat;
    private float slamSeconds = SLAM_SECONDS;
    private float splashSeconds = SPLASH_SECONDS;
    private float level;
    private float targetLevel;
    private float slosh = 1;
    private float wavePhase;
    private float tilt;
    private float targetTilt;

    public RollButtonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        int navy = ContextCompat.getColor(context, R.color.bluedark);
        ring.setColor(navy);
        ring.setStyle(Paint.Style.STROKE);
        wave.setColor(navy);
        wave.setStyle(Paint.Style.STROKE);
        drink.setColor(navy);
    }

    /**
     * How close the game is to ending: 0 from 200 upwards, rising to 1 at 5 and below.
     */
    public static float getTension(int number) {
        double tension = Math.log(201.0 / (number + 1)) / Math.log(201.0 / 6);
        return (float) Math.max(0, Math.min(1, tension));
    }

    public void setNumberView(View numberView) {
        number = numberView;
    }

    /**
     * Fills the glass to match the drinks, with a splash if some were added.
     */
    public void setDrinks(int drinks, int maxDrinks) {
        // Leaves a gap at the top, which abilities can fill by going over the limit
        float newLevel = drinks <= 0 ? 0 : 0.1f + 0.62f * Math.min(1.2f, (float) drinks / maxDrinks);
        if (newLevel > targetLevel) splash();
        targetLevel = newLevel;
        invalidate();
    }

    public void drinkUp() {
        targetLevel = 0;
        slosh = 3;
        invalidate();
    }

    public void setRolling(boolean rolling) {
        isRolling = rolling;
        invalidate();
    }

    public void slam() {
        slamSeconds = 0;
        slosh = 5;
        invalidate();
    }

    private void splash() {
        splashSeconds = 0;
        slosh = 4;
        for (float[] droplet : droplets) {
            droplet[0] = (random.nextFloat() - 0.5f) * 0.9f;
            droplet[1] = 0.55f + random.nextFloat() * 0.5f;
            droplet[2] = 2.5f + random.nextFloat() * 3.5f;
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) scaleNumber(1); // Leaves the number still for the roll animations
    }

    private void scaleNumber(float scale) {
        if (number == null) return;
        number.setScaleX(scale);
        number.setScaleY(scale);
    }

    //-----------------------------------------------------Tilting---------------------------------------------------//

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        SensorManager sensors = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        if (sensors == null) return;
        sensors.unregisterListener(this);
        Sensor accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (visibility == VISIBLE && accelerometer != null) {
            sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0];
        float y = event.values[1];
        // Lying flat on a table, there's no telling which way is down
        float newTilt = Math.hypot(x, y) < 3 ? 0 : (float) Math.toDegrees(Math.atan2(x, Math.max(0.1f, y)));
        targetTilt = Math.max(-MAX_TILT, Math.min(MAX_TILT, newTilt));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    //-----------------------------------------------------Drawing---------------------------------------------------//

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float seconds = clock.secondsSinceLastFrame();
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - 5 * density;

        drawDrink(canvas, seconds, cx, cy, radius);
        // The number has already changed while rolling, so the ring must not react to it and give away the result
        float tension = isRolling ? 1 : getTension(Game.getInstance().getCurrentNumber());
        drawRing(canvas, seconds, cx, cy, radius, tension);
        if (slamSeconds < SLAM_SECONDS) drawSlam(canvas, seconds, cx, cy, radius);
        if (isEnabled() && !isRolling) drawHeartbeat(seconds, tension);
        clock.scheduleNextFrame(this);
    }

    private void drawDrink(Canvas canvas, float seconds, float cx, float cy, float radius) {
        level += (targetLevel - level) * Math.min(1, seconds * 2.5f);
        if (isRolling) slosh = Math.max(slosh, 3.5f);
        slosh += (1 - slosh) * Math.min(1, seconds * 1.4f); // Settles back to a gentle ripple
        wavePhase += seconds * (1.5f + slosh);
        tilt += (targetTilt - tilt) * Math.min(1, seconds * 5);
        if (level < 0.005f) return;

        glass.rewind();
        glass.addCircle(cx, cy, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(glass);
        canvas.rotate(tilt, cx, cy);
        float top = cy + radius - 2 * radius * level;
        drawSurface(canvas, cx, cy, radius, top, 0, 26);
        drawSurface(canvas, cx, cy, radius, top + 3 * density, 2.2f, 30);
        if (splashSeconds < SPLASH_SECONDS) drawSplash(canvas, seconds, cx, radius, top);
        canvas.restore();
    }

    private void drawSurface(Canvas canvas, float cx, float cy, float radius, float top, float offset, int alpha) {
        float height = slosh * 2.6f * density * Math.min(1, level * 5);
        surface.rewind();
        surface.moveTo(cx - radius * 1.2f, cy + radius * 1.5f);
        for (int i = 0; i <= 24; i++) {
            float across = i / 24f;
            float y = top + height * (float) Math.sin(across * 9 + wavePhase + offset);
            surface.lineTo(cx + radius * 1.2f * (across * 2 - 1), y);
        }
        surface.lineTo(cx + radius * 1.2f, cy + radius * 1.5f);
        surface.close();
        drink.setAlpha(alpha);
        canvas.drawPath(surface, drink);
    }

    private void drawSplash(Canvas canvas, float seconds, float cx, float radius, float top) {
        splashSeconds += seconds;
        drink.setAlpha(110);
        for (float[] droplet : droplets) {
            float rise = droplet[1] * splashSeconds - 1.6f * splashSeconds * splashSeconds; // Up, then gravity wins
            if (rise < 0) continue;
            canvas.drawCircle(cx + droplet[0] * splashSeconds * radius * 2, top - rise * radius * 2.4f, droplet[2] * density, drink);
        }
    }

    // A plain still circle, which only breaks into spinning dashes during a roll
    private void drawRing(Canvas canvas, float seconds, float cx, float cy, float radius, float tension) {
        ring.setStrokeWidth((4 + 3 * tension) * density);
        if (!isRolling) {
            ring.setPathEffect(null);
            canvas.drawCircle(cx, cy, radius, ring);
            return;
        }
        angle = (angle + ROLL_SPEED * seconds) % 360;
        float dash = (float) (2 * Math.PI * radius / DASHES);
        ring.setPathEffect(new DashPathEffect(new float[]{dash * 0.66f, dash * 0.34f}, 0));
        canvas.save();
        canvas.rotate(angle, cx, cy);
        canvas.drawCircle(cx, cy, radius, ring);
        canvas.restore();
    }

    private void drawSlam(Canvas canvas, float seconds, float cx, float cy, float radius) {
        slamSeconds += seconds;
        float progress = Math.min(1, slamSeconds / SLAM_SECONDS);
        wave.setAlpha((int) (170 * (1 - progress)));
        wave.setStrokeWidth(10 * density * (1 - progress));
        canvas.drawCircle(cx, cy, radius * (0.4f + 0.55f * progress), wave);
    }

    private void drawHeartbeat(float seconds, float tension) {
        if (tension < HEARTBEAT_FROM) {
            scaleNumber(1);
            return;
        }
        beat = (beat + seconds / (1.5f - 0.7f * tension)) % 1;
        // One thump, then a rest
        float thump = beat < 0.35f ? (float) Math.sin(beat / 0.35f * Math.PI) : 0;
        scaleNumber(1 + 0.12f * tension * thump);
    }
}
