package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallenBaTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena room = Arena.room(2400, 720, List.of(new Solid(0, 0, 2400, FLOOR)), List.of());
    private final FallenBa ba = new FallenBa(room, 1400, 500, new RandomXS128(5));

    private void run(float heroX, float seconds) {
        for (float t = 0; t < seconds; t += DT) {
            ba.track(heroX, FLOOR);
            ba.update(DT);
        }
    }

    @Test
    void itHoversHighAboveThePrince() {
        run(1000, 1.2f);
        assertTrue(ba.y() > FLOOR + 180, "hovering at " + ba.y());
        assertTrue(Math.abs(ba.x() - 1000) < 360, "near him: " + ba.x());
    }

    @Test
    void itSwoopsThroughWhereHeStandsAndClimbsBack() {
        Rectangle box = new Rectangle(), chest = new Rectangle(1000 - 20, FLOOR + 40, 40, 60);
        boolean struck = false;
        float lowest = Float.MAX_VALUE;
        for (float t = 0; t < 6; t += DT) {
            ba.track(1000, FLOOR);
            ba.update(DT);
            ba.hurtbox(box);
            if (box.overlaps(chest)) struck = true;
            lowest = Math.min(lowest, ba.y());
        }
        assertTrue(struck, "a swoop passed through him (lowest " + lowest + ")");
        while (ba.swooping()) run(1000, 1 / 60f);
        run(1000, 0.5f);
        assertTrue(ba.y() > FLOOR + 150, "climbed back up after the dive: " + ba.y());
    }

    @Test
    void itStaysInsideTheRoom() {
        for (float t = 0; t < 8; t += DT) {
            ba.track(room.minX() + 10, FLOOR);
            ba.update(DT);
            assertTrue(ba.x() >= room.minX() && ba.x() <= room.maxX(), "x " + ba.x());
            assertTrue(ba.y() <= room.ceilingY(), "y " + ba.y());
        }
    }

    @Test
    void twoHitsKillIt() {
        assertFalse(ba.takeHit(1, 1));
        assertTrue(ba.takeHit(1, 1));
        assertFalse(ba.isAlive());
    }
}
