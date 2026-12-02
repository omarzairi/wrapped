package com.wrapped.audio;

/** Where sounds and music go: the speakers in the game, a recording in the tests. */
public interface AudioOut {
    /** Plays a sound effect by name, volume 0..1, pitch around 1. */
    void play(String sound, float volume, float pitch);

    /** Crossfades to a looping track by name, or to silence for null. */
    void music(String track);

    void setMuted(boolean muted);

    boolean muted();
}
