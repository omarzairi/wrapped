package com.wrapped.boss;

import com.badlogic.gdx.math.MathUtils;

/**
 * Apep's venom, spat by his spawn, by the corrupted scorpion and by the serpent himself: a glob thrown on an arc that
 * comes down on the spot it was aimed at, higher the farther it flies, and splashes where it lands.
 */
public final class Venom {
    public static final String KIND = "venom", SPLASH = "venom_splash";
    public static final float GRAVITY = 1100, SIZE = 34;
    private static final float FLIGHT_PER_PX = 1 / 520f, MIN_FLIGHT = 0.55f, MAX_FLIGHT = 1.05f;

    private Venom() {
    }

    /** Spits a glob from (x, y) that comes down on (targetX, targetY). */
    public static Hazards.Hazard spit(Hazards hazards, float x, float y, float targetX, float targetY, int damage) {
        float dx = targetX - x, flight = MathUtils.clamp(Math.abs(dx) * FLIGHT_PER_PX, MIN_FLIGHT, MAX_FLIGHT);
        float vx = dx / flight, vy = (targetY - y) / flight + 0.5f * GRAVITY * flight;
        return hazards.spawnArc(KIND, x, y, vx, vy, GRAVITY, SIZE, SIZE, damage, SPLASH);
    }
}
