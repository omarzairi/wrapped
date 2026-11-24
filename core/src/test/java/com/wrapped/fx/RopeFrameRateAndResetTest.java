package com.wrapped.fx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RopeFrameRateAndResetTest {
    /** Runs right for 0.5 s, stops, and returns how far the tail swings past the anchor afterwards. */
    private static float overshootAfterStop(float dt) {
        BandageRope rope = new BandageRope(8, 12, 15, 9);
        float x = 500, t = 0;
        for (int i = 0; i < Math.round(0.5f / dt); i++) {
            x += 400 * dt;
            t += dt;
            rope.update(x, 300, dt, t, 1, 0);
        }
        float max = -Float.MAX_VALUE;
        for (int i = 0; i < Math.round(1f / dt); i++) {
            t += dt;
            rope.update(x, 300, dt, t, 1, 0);
            max = Math.max(max, rope.pointX(rope.size() - 1) - x);
        }
        return max;
    }

    @Test
    void swingMatchesAcrossFrameRates() {
        float at60 = overshootAfterStop(1 / 60f);
        assertEquals(at60, overshootAfterStop(1 / 30f), 8f, "30 fps vs 60 fps");
        assertEquals(at60, overshootAfterStop(1 / 144f), 8f, "144 fps vs 60 fps");
    }

    @Test
    void resetRelaysRopeAtNewAnchor() {
        BandageRope rope = new BandageRope(8, 12, 15, 9);
        for (int i = 0; i < 30; i++) rope.update(100, 200, 1 / 60f, i / 60f, 1, 0);
        rope.reset();
        rope.update(2000, 300, 1 / 60f, 1f, 1, 0);
        assertEquals(2000f, rope.pointX(0));
        float tail = Math.abs(rope.pointX(rope.size() - 1) - 2000) + Math.abs(rope.pointY(rope.size() - 1) - 300);
        assertTrue(tail < 8 * 12 * 1.5f, "tail stays near the new anchor, distance " + tail);
    }
}
