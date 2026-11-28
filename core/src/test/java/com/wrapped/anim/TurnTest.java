package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnTest {
    private static final float DT = 1 / 60f;

    @Test
    void aSettledPuppetFacesItsWayAtFullWidth() {
        Turn turn = new Turn(-1);
        turn.follow(-1, DT);
        assertEquals(-1, turn.facing());
        assertEquals(1, turn.widthScale(), 1e-6);
    }

    @Test
    void turningNarrowsThroughEdgeOnInsteadOfFlippingInOneFrame() {
        Turn turn = new Turn(1);
        float drawn = turn.facing() * turn.widthScale(), narrowest = 1, biggestStep = 0;
        for (int i = 0; i < 30; i++) {
            turn.follow(-1, DT);
            float next = turn.facing() * turn.widthScale();
            biggestStep = Math.max(biggestStep, Math.abs(next - drawn));
            narrowest = Math.min(narrowest, turn.widthScale());
            drawn = next;
        }
        assertTrue(biggestStep < 0.4f, "the drawn width jumped by " + biggestStep);
        assertTrue(narrowest < 0.35f, "he passes edge-on: narrowest " + narrowest);
        assertEquals(-1, turn.facing());
        assertEquals(1, turn.widthScale(), 1e-6);
    }

    @Test
    void changingHisMindMidTurnUnwindsWithoutAJump() {
        Turn turn = new Turn(1);
        for (int i = 0; i < 4; i++) turn.follow(-1, DT);
        float drawn = turn.facing() * turn.widthScale(), biggestStep = 0;
        for (int i = 0; i < 30; i++) {
            turn.follow(1, DT);
            float next = turn.facing() * turn.widthScale();
            biggestStep = Math.max(biggestStep, Math.abs(next - drawn));
            drawn = next;
        }
        assertTrue(biggestStep < 0.4f, "the drawn width jumped by " + biggestStep);
        assertEquals(1, turn.facing());
        assertEquals(1, turn.widthScale(), 1e-6);
    }
}
