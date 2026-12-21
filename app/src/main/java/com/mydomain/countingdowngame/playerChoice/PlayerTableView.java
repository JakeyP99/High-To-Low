package com.mydomain.countingdowngame.playerChoice;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * A round table where the selected players sit clockwise in turn order, starting from the top.
 * It starts with two seats and grows as more players join.
 */
public class PlayerTableView extends View {
    private static final int MIN_SEATS = 2;
    private static final int FULL_SIZE_SEATS = 6; // The table stops growing here, then the seats shrink instead
    private static final int PHOTO_PIXELS = 256;
    private static final float FULL_CIRCLE = (float) (Math.PI * 2);

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF photoBounds = new RectF();
    private final float density = getResources().getDisplayMetrics().density;
    private final DashPathEffect dashes = new DashPathEffect(new float[]{6 * density, 5 * density}, 0);
    private final int navy;
    private List<Seat> seats = new ArrayList<>();
    private OnSeatClickListener seatClickListener;
    private ValueAnimator animator;
    private float progress = 1;
    private float fromSeatCount = MIN_SEATS;
    private float toSeatCount = MIN_SEATS;

    public interface OnSeatClickListener {
        void onSeatClick(Player player);
    }

    public PlayerTableView(Context context, AttributeSet attrs) {
        super(context, attrs);
        navy = ContextCompat.getColor(context, R.color.bluedark);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(navy);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        // Viga may need downloading, so use the default font until it is ready
        ResourcesCompat.getFont(context, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                text.setTypeface(typeface);
                invalidate();
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
                // Keep the default font
            }
        }, null);
    }

    public void setOnSeatClickListener(OnSeatClickListener listener) {
        seatClickListener = listener;
    }

    /**
     * Seats these players in the given order, moving anyone who was already at the table.
     */
    public void setPlayers(List<Player> players) {
        List<Seat> oldSeats = seats;
        boolean changed = oldSeats.size() != players.size();
        int seatCount = Math.max(players.size(), MIN_SEATS);
        float step = FULL_CIRCLE / seatCount;
        fromSeatCount = currentSeatCount();
        toSeatCount = seatCount;

        List<Seat> newSeats = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Seat seat = findSeat(oldSeats, players.get(i));
            if (seat == null) {
                seat = new Seat(players.get(i));
                seat.fromAngle = i * step;
                changed = true;
            } else {
                seat.fromAngle = seat.currentAngle();
                seat.fromScale = seat.currentScale();
                changed |= oldSeats.indexOf(seat) != i;
            }
            seat.toAngle = i * step;
            seat.loadPhoto();
            newSeats.add(seat);
        }
        for (Seat seat : oldSeats) {
            if (!newSeats.contains(seat)) seat.clearPhoto();
        }

        seats = newSeats;
        setContentDescription(players.size() + " players at the table");
        if (changed) startMoving();
        invalidate();
    }

    private static Seat findSeat(List<Seat> seats, Player player) {
        for (Seat seat : seats) {
            if (seat.player == player) return seat;
        }
        return null;
    }

    private void startMoving() {
        if (animator != null) animator.cancel();
        progress = 0;
        animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(280);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.end();
        super.onDetachedFromWindow();
    }

    // Leaves room for the number badges, which stick out past the seats
    private float getSpace() {
        return Math.min(getWidth(), getHeight()) * 0.98f;
    }

    // Part way between two sizes while the table is growing or shrinking
    private float currentSeatCount() {
        return fromSeatCount + (toSeatCount - fromSeatCount) * progress;
    }

    // 0 for the smallest table, 1 for the full size
    private float getGrowth() {
        return Math.min(1, (currentSeatCount() - MIN_SEATS) / (FULL_SIZE_SEATS - MIN_SEATS));
    }

    // Seats are biggest at a small table, and shrink further once there are too many to fit around a full one
    private float getSeatSize() {
        float half = getSpace() / 2f;
        float gap = 0.9f * (float) Math.sin(Math.PI / currentSeatCount());
        return Math.min(half * (0.62f - 0.12f * getGrowth()), 2 * half * gap / (1 + gap));
    }

    private float getTableRadius() {
        return (getSpace() - getSeatSize()) / 2f * (0.65f + 0.35f * getGrowth());
    }

    private float getSeatX(float angle) {
        return getWidth() / 2f + (float) Math.sin(angle) * getTableRadius();
    }

    private float getSeatY(float angle) {
        return getHeight() / 2f - (float) Math.cos(angle) * getTableRadius();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float tableRadius = getTableRadius();
        float seatRadius = getSeatSize() / 2f;

        fill.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, tableRadius, fill);
        line.setStrokeWidth(3 * density);
        canvas.drawCircle(cx, cy, tableRadius, line);

        line.setAlpha(100); // Empty seats are fainter
        line.setStrokeWidth(2 * density);
        line.setPathEffect(dashes);
        for (int i = seats.size(); i < MIN_SEATS; i++) {
            float angle = i * FULL_CIRCLE / MIN_SEATS;
            canvas.drawCircle(getSeatX(angle), getSeatY(angle), seatRadius * 0.8f, fill);
            canvas.drawCircle(getSeatX(angle), getSeatY(angle), seatRadius * 0.8f, line);
        }
        line.setAlpha(255);
        line.setPathEffect(null);

        for (int i = 0; i < seats.size(); i++) {
            drawSeat(canvas, seats.get(i), i + 1, seatRadius);
        }
    }

    private void drawSeat(Canvas canvas, Seat seat, int turn, float fullRadius) {
        float x = getSeatX(seat.currentAngle());
        float y = getSeatY(seat.currentAngle());
        float radius = fullRadius * seat.currentScale();

        fill.setColor(Color.WHITE);
        canvas.drawCircle(x, y, radius, fill);
        if (seat.photo != null) {
            float photoRadius = radius * 0.94f;
            photoBounds.set(x - photoRadius, y - photoRadius, x + photoRadius, y + photoRadius);
            canvas.drawBitmap(seat.photo, null, photoBounds, photoPaint);
        }
        line.setStrokeWidth(radius * 0.1f);
        canvas.drawCircle(x, y, radius * 0.95f, line);

        float badgeRadius = radius * 0.34f;
        float badgeX = x + radius * 0.68f;
        float badgeY = y + radius * 0.68f;
        fill.setColor(navy);
        canvas.drawCircle(badgeX, badgeY, badgeRadius, fill);
        text.setColor(Color.WHITE);
        text.setTextSize(badgeRadius * (turn < 10 ? 1.3f : 1.05f));
        canvas.drawText(String.valueOf(turn), badgeX, badgeY - (text.ascent() + text.descent()) / 2, text);
    }

    @SuppressLint("ClickableViewAccessibility") // Players can also be removed from the list below
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        Seat seat = findSeatAt(event.getX(), event.getY());
        if (event.getAction() == MotionEvent.ACTION_DOWN) return seat != null;
        if (event.getAction() == MotionEvent.ACTION_UP && seat != null && seatClickListener != null) {
            seatClickListener.onSeatClick(seat.player);
        }
        return true;
    }

    @Nullable
    private Seat findSeatAt(float x, float y) {
        for (Seat seat : seats) {
            float distance = (float) Math.hypot(x - getSeatX(seat.toAngle), y - getSeatY(seat.toAngle));
            if (distance <= getSeatSize() / 2f) return seat;
        }
        return null;
    }

    private class Seat {
        final Player player;
        float fromAngle;
        float toAngle;
        float fromScale;
        Bitmap photo;
        private String loadedPhoto;
        private CustomTarget<Bitmap> target;

        Seat(Player player) {
            this.player = player;
        }

        float currentAngle() {
            return fromAngle + (toAngle - fromAngle) * progress;
        }

        float currentScale() {
            return fromScale + (1 - fromScale) * progress;
        }

        void loadPhoto() {
            String photoString = player.getPhoto();
            if (photoString == null || photoString.equals(loadedPhoto)) return;
            clearPhoto();
            loadedPhoto = photoString;
            target = new CustomTarget<Bitmap>(PHOTO_PIXELS, PHOTO_PIXELS) {
                @Override
                public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                    photo = resource;
                    invalidate();
                }

                @Override
                public void onLoadCleared(@Nullable Drawable placeholder) {
                    photo = null;
                }
            };
            Glide.with(getContext())
                    .asBitmap()
                    .load(Base64.decode(photoString, Base64.DEFAULT))
                    .circleCrop()
                    .into(target);
        }

        void clearPhoto() {
            if (target != null) Glide.with(getContext()).clear(target);
            target = null;
            loadedPhoto = null;
        }
    }
}
