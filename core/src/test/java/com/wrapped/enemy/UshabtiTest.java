package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UshabtiTest {
    private static final float DT = 1 / 60f, FLOOR = 40;
    private final Arena room = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Rectangle box = new Rectangle();

    private static void run(Ushabti u, float heroX, float seconds) {
        for (float t = 0; t < seconds; t += DT) {
            u.track(heroX, FLOOR);
            u.update(DT);
        }
    }

    @Test
    void anUshabtiMarchesTowardThePrince() {
        Ushabti u = new Ushabti(room, 1500, FLOOR, -1);
        run(u, 600, 1);
        assertEquals(1410, u.x(), 12, "a slow march, about 90 px a second");
        assertEquals(-1, u.facing());
    }

    @Test
    void itsShieldTurnsBlowsFromTheFrontOnly() {
        Ushabti u = new Ushabti(room, 1500, FLOOR, -1);
        assertTrue(u.blocks(1, false), "a slash from its left, where its shield faces, is turned");
        assertFalse(u.blocks(-1, false), "a slash from behind lands");
        assertFalse(u.blocks(1, true), "a pogo from above lands, shield or no shield");
    }

    @Test
    void itTurnsSlowlySoThePrinceCanGetBehindIt() {
        Ushabti u = new Ushabti(room, 1500, FLOOR, -1);
        run(u, 1700, 0.5f);
        assertEquals(-1, u.facing(), "half a second after he gets behind it, it still faces away");
        run(u, 1700, 0.6f);
        assertEquals(1, u.facing(), "then it turns its shield round");
    }

    @Test
    void itJabsItsSpearUpClose() {
        Ushabti u = new Ushabti(room, 1500, FLOOR, -1);
        float rest = u.hurtbox(box).width;
        float widest = rest;
        for (float t = 0; t < 3; t += DT) {
            u.track(1420, FLOOR);
            u.update(DT);
            widest = Math.max(widest, u.hurtbox(box).width);
        }
        assertTrue(widest > rest + 40, "the spear reaches out in front: " + rest + " -> " + widest);
    }

    @Test
    void threeHitsBreakIt() {
        Ushabti u = new Ushabti(room, 1500, FLOOR, -1);
        assertFalse(u.takeHit(1, -1));
        assertFalse(u.takeHit(1, -1));
        assertTrue(u.takeHit(1, -1));
        assertFalse(u.isAlive());
        assertFalse(u.blocks(1, false), "a broken ushabti blocks nothing");
    }
}
