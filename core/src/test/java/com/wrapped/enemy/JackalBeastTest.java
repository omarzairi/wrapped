package com.wrapped.enemy;

import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JackalBeastTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena room = Arena.room(3840, 720, List.of(new Solid(0, 0, 3840, FLOOR)), List.of());
    private JackalBeast jackal = new JackalBeast(room, 1000, FLOOR);

    /** Runs the jackal with the prince standing at heroX on the floor; returns the seconds until stop held. */
    private float run(float heroX, float seconds, BooleanSupplier stop) {
        float t = 0;
        while (t < seconds) {
            jackal.track(heroX, FLOOR);
            jackal.update(DT);
            t += DT;
            if (stop.getAsBoolean()) return t;
        }
        return t;
    }

    @Test
    void jackalRunsTowardThePrince() {
        run(2400, 1, () -> false);
        assertEquals(1260, jackal.x(), 15, "about 260 px a second along the floor");
        assertFalse(jackal.airborne(), "too far to pounce, so it runs");
        assertEquals(1, jackal.facing());
    }

    @Test
    void jackalCrouchesStillBeforeItPounces() {
        run(1300, 0.25f, () -> false);
        assertTrue(jackal.crouch() > 0, "the tell: it crouches when the prince is in reach");
        assertEquals(1000, jackal.x(), 1e-3, "and holds still while it does");
        assertFalse(jackal.airborne());
    }

    @Test
    void jackalPouncesInAnArcTowardThePrince() {
        float leapt = run(1300, 2, jackal::airborne);
        assertTrue(leapt > 0.35f && leapt < 0.5f, "leaps once its 0.4 s crouch is over, at " + leapt);
        float startX = jackal.x();
        float[] peak = {0};
        float air = run(1300, 2, () -> {
            peak[0] = Math.max(peak[0], jackal.y());
            return !jackal.airborne();
        });
        assertTrue(peak[0] > FLOOR + 80, "an arc, not a dash along the floor: peak " + peak[0]);
        assertTrue(jackal.x() - startX > 300, "it covers the gap to the prince: " + (jackal.x() - startX));
        assertTrue(air > 0.5f && air < 0.75f, "airborne " + air);
    }

    @Test
    void jackalCatchesItsBreathAfterAPounce() {
        run(1300, 2, jackal::airborne);
        run(1300, 2, () -> !jackal.airborne());
        float again = run(1300, 4, jackal::airborne);
        assertTrue(again > 1.5f, "a breather before the next pounce, the prince's window to strike: " + again);
    }

    @Test
    void jackalTakesThreeHits() {
        assertFalse(jackal.takeHit(1, 1));
        assertFalse(jackal.takeHit(1, 1));
        assertTrue(jackal.isAlive());
        assertTrue(jackal.takeHit(1, 1), "the third hit kills");
        assertFalse(jackal.isAlive());
        assertFalse(jackal.takeHit(1, 1), "a dead jackal is not killed twice");
    }

    @Test
    void jackalDoesNotRunOffItsLedge() {
        Arena ledge = Arena.room(3840, 720, List.of(new Solid(0, 0, 3840, FLOOR), new Solid(300, FLOOR, 400, 240)), List.of());
        jackal = new JackalBeast(ledge, 500, 300);
        run(2400, 3, () -> false);
        assertEquals(300, jackal.y(), 1e-3, "still up on the ledge");
        assertTrue(jackal.x() <= 700, "stopped at the edge: " + jackal.x());
    }

    @Test
    void aPounceNeverCarriesItOutOfTheRoom() {
        jackal = new JackalBeast(room, 3500, FLOOR);
        run(3780, 2, () -> false);
        assertTrue(jackal.x() <= room.width() - 60, "it lands inside the room, not out through the exit gap: " + jackal.x());
        assertEquals(FLOOR, jackal.y(), 1e-3, "and on the floor, not falling");
    }
}
