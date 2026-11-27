package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SandWraithTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena room = Arena.room(3840, 720, List.of(new Solid(0, 0, 3840, FLOOR)), List.of());
    private SandWraith wraith = new SandWraith(room, 1000, 300, new RandomXS128(3));

    /** Runs the wraith with the prince standing at heroX on the floor; returns the seconds until stop held. */
    private float run(float heroX, float seconds, BooleanSupplier stop) {
        float t = 0;
        while (t < seconds) {
            wraith.track(heroX, FLOOR);
            wraith.update(DT);
            t += DT;
            if (stop.getAsBoolean()) return t;
        }
        return t;
    }

    private List<Hazard> orbs() {
        List<Hazard> out = new ArrayList<>();
        wraith.hazards().forEach(out::add);
        return out;
    }

    @Test
    void wraithThrowsASandOrbAtThePrince() {
        float thrown = run(1300, 4, () -> wraith.hazards().count() > 0);
        assertTrue(thrown < 2.5f, "it throws within its first appearance, at " + thrown);
        Hazard orb = orbs().get(0);
        assertTrue(orb.vx() > 0, "toward the prince on its right");
        assertEquals(1, orb.damage());
        assertTrue(orb.y() > FLOOR && orb.y() < FLOOR + 140, "thrown at the prince's body, not over his head: " + orb.y());
    }

    @Test
    void wraithWindsUpBeforeItThrows() {
        run(1300, 4, () -> wraith.casting() > 0);
        assertEquals(0, wraith.hazards().count(), "the wind-up comes before the orb");
        float wound = run(1300, 2, () -> wraith.hazards().count() > 0);
        assertTrue(wound > 0.3f, "a readable tell: " + wound + " s of wind-up");
    }

    @Test
    void wraithFadesOutOfReachThenComesBack() {
        run(1300, 6, () -> !wraith.isTangible());
        assertFalse(wraith.isTangible());
        assertFalse(wraith.takeHit(1, 1), "a phased wraith cannot be struck");
        assertTrue(wraith.isAlive());
        float back = run(1300, 4, wraith::isTangible);
        assertTrue(wraith.isTangible(), "it phases back in");
        assertTrue(back > 0.8f, "after a while out of reach: " + back);
        assertFalse(wraith.takeHit(1, 1), "the first of its two hits");
        assertTrue(wraith.takeHit(1, 1), "the second kills");
    }

    @Test
    void wraithHoversBesideThePrinceAtHisHeight() {
        run(1300, 1.5f, () -> false);
        float gap = Math.abs(wraith.x() - 1300);
        assertTrue(gap > 150 && gap < 400, "out of slash reach, in throwing range: " + gap);
        assertTrue(wraith.y() > FLOOR + 40 && wraith.y() < FLOOR + 200, "level with him: " + wraith.y());
    }

    @Test
    void wraithComesBackOnTheOtherSide() {
        run(1300, 1.5f, () -> false);
        float side = Math.signum(wraith.x() - 1300);
        run(1300, 6, () -> !wraith.isTangible());
        run(1300, 4, wraith::isTangible);
        assertEquals(-side, Math.signum(wraith.x() - 1300), "it slips round him while out of reach");
    }

    @Test
    void wraithStaysInsideTheRoomWhenThePrinceIsAtTheWall() {
        wraith = new SandWraith(room, 400, 300, new RandomXS128(3));
        for (int i = 0; i < 3; i++) {
            run(60, 6, () -> !wraith.isTangible());
            run(60, 4, wraith::isTangible);
            assertTrue(wraith.x() > 0 && wraith.x() < room.width(), "inside the room: " + wraith.x());
        }
    }
}
