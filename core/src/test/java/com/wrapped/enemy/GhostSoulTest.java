package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GhostSoulTest {
    private static final float DT = 1 / 60f, FLOOR = 40;
    /** A room with a wall standing between the soul and the prince. */
    private final Arena room = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR), new Solid(600, FLOOR, 40, 640)), List.of());

    private static void run(GhostSoul soul, float heroX, float seconds) {
        for (float t = 0; t < seconds; t += DT) {
            soul.track(heroX, FLOOR);
            soul.update(DT);
        }
    }

    @Test
    void aSoulDriftsThroughWallsTowardThePrince() {
        GhostSoul soul = new GhostSoul(room, 400, 200, new RandomXS128(1));
        run(soul, 900, 6);
        assertTrue(soul.x() > 640, "a soul is not stopped by stone: " + soul.x());
    }

    @Test
    void aSoulIsSlowerThanAScarab() {
        GhostSoul soul = new GhostSoul(room, 1000, 110, new RandomXS128(1));
        run(soul, 2000, 1);
        float moved = soul.x() - 1000;
        assertTrue(moved > 80 && moved < 150, "about 110 px a second, a scarab flies 170: " + moved);
    }

    @Test
    void aSoulStaysInsideTheRoom() {
        GhostSoul soul = new GhostSoul(room, 200, 300, new RandomXS128(1));
        run(soul, -500, 6);
        assertTrue(soul.x() >= 0 && soul.y() >= 0, "never drifts out of the room: " + soul.x() + ", " + soul.y());
    }

    @Test
    void oneHitReleasesASoul() {
        GhostSoul soul = new GhostSoul(room, 1000, 300, new RandomXS128(1));
        assertTrue(soul.takeHit(1, 1));
        assertFalse(soul.isAlive());
        assertFalse(soul.takeHit(1, 1));
    }
}
