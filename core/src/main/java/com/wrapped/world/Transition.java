package com.wrapped.world;

/**
 * The fade between rooms, timed in real seconds so hit-stop or slow motion can never stall it: fade to black
 * (the old room frozen), swap rooms, fade back in (the new room already running).
 */
public final class Transition {
    public static final float FADE = 0.25f;

    private enum Phase { NONE, OUT, IN }

    private Phase phase = Phase.NONE;
    private float elapsed;

    /** Starts fading out; called mid-fade, it picks up from the current darkness. */
    public void start() {
        elapsed = alpha() * FADE;
        phase = Phase.OUT;
    }

    /** Advances by real time; returns true exactly once, at the moment the screen is black and the rooms should swap. */
    public boolean update(float realDt) {
        if (phase == Phase.NONE) return false;
        elapsed += realDt;
        if (phase == Phase.OUT && elapsed >= FADE) {
            phase = Phase.IN;
            elapsed = 0;
            return true;
        }
        if (phase == Phase.IN && elapsed >= FADE) {
            phase = Phase.NONE;
            elapsed = 0;
        }
        return false;
    }

    /** 0 (clear) to 1 (black). */
    public float alpha() {
        return switch (phase) {
            case NONE -> 0;
            case OUT -> Math.min(1, elapsed / FADE);
            case IN -> Math.max(0, 1 - elapsed / FADE);
        };
    }

    public boolean active() {
        return phase != Phase.NONE;
    }

    public boolean freezesSimulation() {
        return phase == Phase.OUT;
    }
}
