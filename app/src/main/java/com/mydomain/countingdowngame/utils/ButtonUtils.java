package com.mydomain.countingdowngame.utils;

import static android.content.Context.MODE_PRIVATE;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.app.ActivityCompat;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;

import java.io.IOException;

public class ButtonUtils {
    private static final int NUM_SOUNDS = 4; // Number of sounds in the rotation
    private static int currentSoundIndex = 0; // Current index of the sound being played
    private final MediaPlayer[] burp = new MediaPlayer[NUM_SOUNDS];
    private final MediaPlayer bop;
    private final AppCompatActivity mContext;
    private final Drawable buttonHighlight;

    public ButtonUtils(final AppCompatActivity context) {
        mContext = context;
        burp[0] = MediaPlayer.create(context, R.raw.burp1);
        burp[1] = MediaPlayer.create(context, R.raw.burp2);
        burp[2] = MediaPlayer.create(context, R.raw.burp3);
        burp[3] = MediaPlayer.create(context, R.raw.burp4);
        bop = MediaPlayer.create(context, R.raw.bop);
        buttonHighlight = AppCompatResources.getDrawable(mContext, R.drawable.buttonhighlight);
    }

    //-----------------------------------------------------Sound Functionality---------------------------------------------------//
    private void stopAllSounds() {
        if (bop != null && bop.isPlaying()) {
            bop.pause();  // Pause the regular sound effect
            bop.seekTo(0);
        }

        for (MediaPlayer mediaPlayer : burp) {
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                mediaPlayer.seekTo(0);  // Reset the sound to the beginning
            }
        }
    }

    public void playSoundEffects() {
        if (isMuted()) {
            return;
        }

        boolean soundEffectsChoice = GeneralSettingsLocalStore.fromContext(mContext).shouldPlayRegularSound();

        if (soundEffectsChoice) {
            playMediaPlayer(bop);
            Log.d("TAG", "playSoundEffects: Bop is playing");
        } else {
            currentSoundIndex = (currentSoundIndex + 1) % NUM_SOUNDS;
            Log.d("TAG", "playSoundEffects: Burp is playing");
            stopAllSounds();
            playMediaPlayer(burp[currentSoundIndex]);
        }
    }

    private void playMediaPlayer(MediaPlayer mediaPlayer) {
        if (mediaPlayer == null) {
            return;
        }

        try {
            if (!mediaPlayer.isPlaying()) {
                mediaPlayer.start();
            }
        } catch (IllegalStateException e) {
            mediaPlayer.reset();
            try {
                mediaPlayer.prepare();
                mediaPlayer.start();
            } catch (IOException ioException) {
                ioException.printStackTrace();
            }
        }
    }

    public void onDestroy() {
        for (MediaPlayer b : burp) {
            if (b != null) {
                b.release();
            }
        }
        if (bop != null) {
            bop.release();
        }
    }

    private boolean isMuted() {
        SharedPreferences sharedPreferences = mContext.getSharedPreferences("MyPrefs", MODE_PRIVATE);
        return sharedPreferences.getBoolean("isMuted", false); // Default to false if not found
    }

    //-----------------------------------------------------Onclick Functionality---------------------------------------------------//

    @SuppressLint("ClickableViewAccessibility")
    public void setButton(final View view, final Runnable buttonAction) {
        if (view == null) {
            return;
        }

        if (view.getBackground() instanceof RippleDrawable) {
            setClickAction(view, buttonAction);
            return;
        }

        final Drawable defaultBackground = view.getBackground(); // Store the default background

        view.setOnTouchListener((v, motionEvent) -> {
            if (!view.isEnabled()) {
                return false;
            }
            switch (motionEvent.getAction()) {
                case MotionEvent.ACTION_DOWN: {
                    view.setBackground(buttonHighlight);
                    break;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    view.setBackground(defaultBackground);
                    break;
                }
            }
            return false;
        });

        setClickAction(view, buttonAction);
    }

    /**
     * For buttons whose own background already shows when they are pressed.
     */
    public void setStyledButton(final View view, final Runnable buttonAction) {
        if (view != null) {
            setClickAction(view, buttonAction);
        }
    }

    private void setClickAction(View view, Runnable buttonAction) {
        view.setOnClickListener(v -> {
            if (buttonAction != null) {
                buttonAction.run();
            }
            vibrateDevice();
            playSoundEffects();
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    public void setButtonWithoutEffects(final Button button, final Runnable buttonAction) {
        if (button == null) {
            return;
        }
        button.setOnClickListener(view -> {
            if (buttonAction != null) {
                buttonAction.run();
            }
            vibrateDevice();
        });
    }

    //-----------------------------------------------------Vibrate Functionality---------------------------------------------------//

    public void vibrateDevice() {
        Vibrator vibrator = (Vibrator) mContext.getSystemService(Context.VIBRATOR_SERVICE);
        if (ActivityCompat.checkSelfPermission(mContext, Manifest.permission.VIBRATE) == PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(200);
            }
        }
    }
}
