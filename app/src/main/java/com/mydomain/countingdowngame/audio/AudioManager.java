package com.mydomain.countingdowngame.audio;

import static android.content.ContentValues.TAG;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ANGRY_JIM;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.ARCHER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GAMBLER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.GOBLIN;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.QUIZ_MAGICIAN;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SCIENTIST;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SOLDIER;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.SURVIVOR;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.TROLL;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.WITCH;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;
import android.view.View;

import com.mydomain.countingdowngame.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import pl.droidsonroids.gif.GifImageView;

public class AudioManager {
    private static final Map<String, Integer> soundEffectsMap = new HashMap<>();
    private static AudioManager audioManager;
    private static Context context;

    static {
        soundEffectsMap.put(ARCHER, R.raw.archersound);
        soundEffectsMap.put(WITCH, R.raw.witchsound);
        soundEffectsMap.put(QUIZ_MAGICIAN, R.raw.quizmagsound);
        soundEffectsMap.put(SOLDIER, R.raw.soldiersound);
        soundEffectsMap.put(GOBLIN, R.raw.goblinsound);
        soundEffectsMap.put(SCIENTIST, R.raw.sciencesound);
        soundEffectsMap.put(ANGRY_JIM, R.raw.angryjimsound);
        soundEffectsMap.put(SURVIVOR, R.raw.survivorsound);
        soundEffectsMap.put(GAMBLER, R.raw.gamblersound);
        soundEffectsMap.put(TROLL, R.raw.trollsound);
    }

    private final List<Integer> backgroundMusicList;
    public boolean isPlaying = false;
    private boolean isMuted = false;
    private MediaPlayer mediaPlayer;

    //-----------------------------------------------------Initialize---------------------------------------------------//
    private int currentPosition = 0;
    private int currentSongIndex = -1;

    private AudioManager() {
        backgroundMusicList = new ArrayList<>();
        backgroundMusicList.add(R.raw.backgroundmusic1);
        backgroundMusicList.add(R.raw.backgroundmusic2);
        backgroundMusicList.add(R.raw.backgroundmusic3);
        backgroundMusicList.add(R.raw.backgroundmusic4);
        backgroundMusicList.add(R.raw.backgroundmusic5);
        backgroundMusicList.add(R.raw.backgroundmusic6);
        backgroundMusicList.add(R.raw.backgroundmusic7);
        backgroundMusicList.add(R.raw.backgroundmusic8);
        backgroundMusicList.add(R.raw.backgroundmusic9);
        backgroundMusicList.add(R.raw.backgroundmusic10);
    }

    public static AudioManager getInstance() {
        if (audioManager == null) {
            audioManager = new AudioManager();
        }
        return audioManager;
    }

    public static void updateMuteButton(boolean isMuted, GifImageView muteGif, GifImageView soundGif) {
        if (isMuted) {
            audioManager.mute();
            audioManager.pauseSound();
            muteGif.setVisibility(View.VISIBLE);
            soundGif.setVisibility(View.INVISIBLE);
        } else {
            audioManager.unmute();
            muteGif.setVisibility(View.INVISIBLE);
            soundGif.setVisibility(View.VISIBLE);
        }
    }

    public static void updateMuteStateWithoutButtons(boolean isMuted) {
        if (audioManager != null) {
            if (isMuted) {
                audioManager.mute();
                audioManager.pauseSound();
                Log.d(TAG, "updateMuteStateWithoutButtons: muted");
            } else {
                audioManager.unmute();
            }
        }
    }

    //-----------------------------------------------------Play Functions---------------------------------------------------//
    public void mute() {
        isMuted = true;
        if (mediaPlayer != null) {
            mediaPlayer.setVolume(0, 0);
        }
    }    private final MediaPlayer.OnCompletionListener onCompletionListener = mp -> playNextSong();

    public void unmute() {
        isMuted = false;
        if (mediaPlayer != null) {
            mediaPlayer.setVolume(1, 1);
        }
    }

    public void setContext(Context context) {
        AudioManager.context = context;
    }

    //-----------------------------------------------------Pause / Stop Functions---------------------------------------------------//

    public void playRandomBackgroundMusic(Context context) {
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
        currentSongIndex = new Random().nextInt(backgroundMusicList.size());
        int soundResourceId = backgroundMusicList.get(currentSongIndex);
        mediaPlayer = MediaPlayer.create(context, soundResourceId);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(false);
            mediaPlayer.setOnCompletionListener(onCompletionListener);
            mediaPlayer.start();
            isPlaying = true;
        } else {
            Log.e("AudioManager", "Failed to create MediaPlayer");
        }
    }

    public void playNextSong() {
        if (mediaPlayer != null && context != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            currentSongIndex = (currentSongIndex + 1) % backgroundMusicList.size();
            int soundResourceId = backgroundMusicList.get(currentSongIndex);
            mediaPlayer = MediaPlayer.create(context, soundResourceId);
            if (mediaPlayer != null) {
                mediaPlayer.setOnCompletionListener(onCompletionListener);
                mediaPlayer.start();
                isPlaying = true;
                Log.d("TAG", "Play NextSong");
            } else {
                isPlaying = false;
                Log.e("AudioManager", "Failed to create MediaPlayer");
            }
        } else {
            Log.e("AudioManager", "Context or MediaPlayer is null");
        }
    }

    public void pauseSound() {
        if (mediaPlayer != null && isPlaying) {
            mediaPlayer.pause();
            currentPosition = mediaPlayer.getCurrentPosition();
            isPlaying = false;
            Log.d(TAG, "pauseSound: Paused sound");
        }
    }

    public void resumeBackgroundMusic() {
        if (isMuted) return;
        if (isPlaying) return;

        if (mediaPlayer != null) {
            if (currentSongIndex != -1) {
                mediaPlayer.seekTo(currentPosition);
                mediaPlayer.start();
                isPlaying = true;
                Log.d(TAG, "resumeBackgroundMusic: Resumed background music");
            } else {
                playRandomBackgroundMusic(context);
            }
        } else if (context != null) {
            playRandomBackgroundMusic(context);
        }
    }

    public void playConfettiSound(Context context) {
        if (isMuted) return;

        MediaPlayer confettiMediaPlayer = MediaPlayer.create(context, R.raw.party);
        if (confettiMediaPlayer != null) {
            confettiMediaPlayer.start();
            confettiMediaPlayer.setOnCompletionListener(MediaPlayer::release);
        } else {
            Log.e("AudioManager", "Failed to create MediaPlayer for confetti sound");
        }
    }

    public void playGunshot(Context context) {
        if (isMuted) return;

        MediaPlayer confettiMediaPlayer = MediaPlayer.create(context, R.raw.gunshot);
        if (confettiMediaPlayer != null) {
            confettiMediaPlayer.start();
            confettiMediaPlayer.setOnCompletionListener(MediaPlayer::release);
        } else {
            Log.e("AudioManager", "Failed to create MediaPlayer for confetti sound");
        }
    }

    public void playBlank(Context context) {
        if (isMuted) return;

        MediaPlayer confettiMediaPlayer = MediaPlayer.create(context, R.raw.blankgun);
        if (confettiMediaPlayer != null) {
            confettiMediaPlayer.start();
            confettiMediaPlayer.setOnCompletionListener(MediaPlayer::release);
        } else {
            Log.e("AudioManager", "Failed to create MediaPlayer for confetti sound");
        }
    }

    public void playSoundEffects(Context context, String className) {
        if (isMuted) return;

        Integer soundResourceId = soundEffectsMap.get(className);
        if (soundResourceId != null) {
            MediaPlayer soundEffectsMediaPlayer = MediaPlayer.create(context, soundResourceId);
            if (soundEffectsMediaPlayer != null) {
                soundEffectsMediaPlayer.start();
                soundEffectsMediaPlayer.setOnCompletionListener(MediaPlayer::release);
            } else {
                Log.e("AudioManager", "Failed to create MediaPlayer for sound effects");
            }
        } else {
            Log.e("AudioManager", "No sound effect found for class name: " + className);
        }
    }

    //-----------------------------------------------------Update UI---------------------------------------------------//




}
