package com.wrapped.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;
import java.util.Map;

/**
 * The game's speakers: sound effects loaded once each from assets/audio/sfx, music streamed from assets/audio/music
 * and crossfaded when the track changes. A name may be an .ogg, .mp3 or .wav file (the first found wins), so real
 * recordings can replace the synthesized ones without code changes. A missing file, or no audio device, stays silent.
 */
public final class GdxAudio implements AudioOut, Disposable {
    private static final float SFX_VOLUME = 0.8f, MUSIC_VOLUME = 0.45f, FADE = 1.2f;
    private static final String[] EXTENSIONS = {".ogg", ".mp3", ".wav"};

    private final Map<String, Sound> sounds = new HashMap<>();
    private Music playing, leaving;
    private float in = 1, out;
    private boolean muted;

    @Override
    public void play(String sound, float volume, float pitch) {
        if (muted) return;
        Sound s = sounds.computeIfAbsent(sound, name -> load(find("audio/sfx/" + name)));
        if (s != null) s.play(volume * SFX_VOLUME, pitch, 0);
    }

    /** The first of name.ogg, name.mp3 and name.wav that exists, or null. */
    static FileHandle find(String name) {
        for (String ext : EXTENSIONS) {
            FileHandle file = Gdx.files.internal(name + ext);
            if (file.exists()) return file;
        }
        return null;
    }

    private static Sound load(FileHandle file) {
        try {
            return Gdx.audio != null && file != null ? Gdx.audio.newSound(file) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void music(String track) {
        if (leaving != null) leaving.dispose();
        leaving = playing;
        out = 1;
        playing = null;
        in = 0;
        if (track == null || Gdx.audio == null) return;
        try {
            FileHandle file = find("audio/music/" + track);
            if (file == null) return;
            playing = Gdx.audio.newMusic(file);
            playing.setLooping(true);
            playing.setVolume(0);
            playing.play();
        } catch (RuntimeException e) {
            playing = null;
        }
    }

    /** Runs the crossfade; call once a frame. */
    public void update(float dt) {
        float master = muted ? 0 : MUSIC_VOLUME;
        in = Math.min(1, in + dt / FADE);
        if (playing != null) playing.setVolume(master * in);
        if (leaving != null) {
            out = Math.max(0, out - dt / FADE);
            leaving.setVolume(master * out);
            if (out <= 0) {
                leaving.dispose();
                leaving = null;
            }
        }
    }

    @Override
    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    @Override
    public boolean muted() {
        return muted;
    }

    @Override
    public void dispose() {
        for (Sound s : sounds.values()) if (s != null) s.dispose();
        if (playing != null) playing.dispose();
        if (leaving != null) leaving.dispose();
    }
}
