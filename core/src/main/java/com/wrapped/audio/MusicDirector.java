package com.wrapped.audio;

import java.util.List;

/**
 * Chooses the music: each region its own loop (the Nile for Sobek, the desert wind for Seth, the hall for Anubis, the
 * void for Apep), a drumming fight track while a boss stands, Apep's own for the last battle, and the title and the
 * ending. A track only starts when it changes, never again every frame.
 */
public final class MusicDirector {
    /** Every track; each is a file in assets/audio/music. */
    public static final List<String> TRACKS = List.of("title", "nile", "desert", "hall", "void", "boss", "final", "ending");

    private final AudioOut out;
    private String current;

    public MusicDirector(AudioOut out) {
        this.out = out;
    }

    public static String regionTrack(String region) {
        return switch (region) {
            case "sobek" -> "nile";
            case "seth" -> "desert";
            case "anubis" -> "hall";
            case "apep" -> "void";
            default -> "title";
        };
    }

    public static String fightTrack(String region) {
        return "apep".equals(region) ? "final" : "boss";
    }

    /** The music of a room: the region's, or the fight's while a boss stands in it. */
    public void inRoom(String region, boolean bossFight) {
        play(bossFight ? fightTrack(region) : regionTrack(region));
    }

    public void play(String track) {
        if (track.equals(current)) return;
        current = track;
        out.music(track);
    }
}
