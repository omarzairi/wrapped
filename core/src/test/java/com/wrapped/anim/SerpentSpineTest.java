package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A serpent's body is one smooth curve, not stiff pieces: it runs from the void to the head without a kink. */
class SerpentSpineTest {
    private final SerpentSpine spine = new SerpentSpine(24);

    private float turn(int i) {
        float d = spine.angle(i + 1) - spine.angle(i);
        while (d > 180) d -= 360;
        while (d < -180) d += 360;
        return Math.abs(d);
    }

    @Test
    void itRunsFromWhereItLeavesTheVoidToTheHead() {
        spine.shape(0, 0, 90, 200, 380, 0, 0.45f);
        assertEquals(0, spine.x(0), 1e-3);
        assertEquals(0, spine.y(0), 1e-3);
        assertEquals(200, spine.x(spine.size() - 1), 0.5f);
        assertEquals(380, spine.y(spine.size() - 1), 0.5f);
    }

    @Test
    void itLeavesTheVoidUpwardAndMeetsTheHeadLevel() {
        spine.shape(0, 0, 90, 200, 380, 0, 0.45f);
        assertEquals(90, spine.angle(0), 10, "rises straight out of the void");
        assertEquals(0, spine.angle(spine.size() - 1), 10, "and turns to carry the head forward");
    }

    @Test
    void itsPointsAreEvenlySpacedSoTheScalesDoNotStretch() {
        spine.shape(0, 0, 90, 200, 380, 0, 0.45f);
        float mean = spine.length() / (spine.size() - 1);
        for (int i = 0; i + 1 < spine.size(); i++) {
            float step = (float) Math.hypot(spine.x(i + 1) - spine.x(i), spine.y(i + 1) - spine.y(i));
            assertEquals(mean, step, mean * 0.1f, "segment " + i);
        }
    }

    @Test
    void itBendsSmoothlyWithNoKinkEvenWhenRearedOrLunging() {
        float[][] poses = {{0, 0, 90, 200, 380, 0}, {0, 0, 95, 60, 440, 40}, {0, 0, 80, 330, 260, -25}, {0, 0, 95, 250, 200, -45}};
        for (float[] p : poses) {
            spine.shape(p[0], p[1], p[2], p[3], p[4], p[5], 0.45f);
            for (int i = 0; i + 1 < spine.size(); i++) {
                assertTrue(turn(i) <= 14, "a kink of " + turn(i) + " degrees at slice " + i + " in pose " + java.util.Arrays.toString(p));
            }
        }
    }
}
