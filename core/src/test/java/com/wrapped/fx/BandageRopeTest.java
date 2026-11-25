package com.wrapped.fx;

import com.badlogic.gdx.math.MathUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BandageRopeTest {
    private static final float FLOOR = 0;
    private final BandageRope rope = new BandageRope(8, 12, 15, 9);

    private float segment(int i) {
        float dx = rope.pointX(i + 1) - rope.pointX(i), dy = rope.pointY(i + 1) - rope.pointY(i);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    @Test
    void firstPointPinnedToAnchor() {
        rope.update(100, 200, 1 / 60f, 0, 1, FLOOR);
        rope.update(120, 210, 1 / 60f, 0.016f, 1, FLOOR);
        assertEquals(120f, rope.pointX(0));
        assertEquals(210f, rope.pointY(0));
    }

    @Test
    void segmentLengthsHeld() {
        for (int i = 0; i < 200; i++) {
            float t = i / 60f;
            rope.update(500 + 50 * MathUtils.cos(t * 4), 300 + 50 * MathUtils.sin(t * 4), 1 / 60f, t, 1, FLOOR);
        }
        for (int i = 0; i < rope.size() - 1; i++) assertEquals(12f, segment(i), 12f * 0.15f, "segment " + i);
    }

    @Test
    void staysAboveFloor() {
        for (int i = 0; i < 200; i++) rope.update(500, FLOOR + 5, 1 / 60f, i / 60f, 1, FLOOR);
        for (int i = 1; i < rope.size(); i++) assertTrue(rope.pointY(i) >= FLOOR + 3 - 1e-3, "point " + i);
    }

    @Test
    void trailsBehindMovingAnchor() {
        float x = 500;
        for (int i = 0; i < 30; i++) {
            x += 600 / 60f;
            rope.update(x, 300, 1 / 60f, i / 60f, 1, FLOOR);
        }
        assertTrue(rope.pointX(rope.size() - 1) < x - 20, "tail x " + rope.pointX(rope.size() - 1) + " anchor " + x);
    }

    @Test
    void hangsBelowAnchorByDefault() {
        for (int i = 0; i < 120; i++) rope.update(500, 300, 1 / 60f, i / 60f, 1, FLOOR);
        assertTrue(rope.pointY(rope.size() - 1) < 300, "tail y " + rope.pointY(rope.size() - 1));
    }

    @Test
    void buoyantBandageFloatsAboveAnchor() {
        rope.setBuoyancy(1);
        for (int i = 0; i < 120; i++) rope.update(500, 300, 1 / 60f, i / 60f, 1, FLOOR);
        assertTrue(rope.pointY(rope.size() - 1) > 300, "tail y " + rope.pointY(rope.size() - 1));
    }

    @Test
    void ropeStableAtLowFrameRate() {
        for (int i = 0; i < 300; i++) {
            float t = i / 30f;
            rope.update(500 + 200 * MathUtils.sin(t * 3), 300, 1 / 30f, t, i % 60 < 30 ? 1 : -1, FLOOR);
            for (int p = 0; p < rope.size(); p++) assertTrue(Float.isFinite(rope.pointX(p)) && Float.isFinite(rope.pointY(p)));
        }
        for (int i = 0; i < rope.size() - 1; i++) assertTrue(segment(i) < 12f * 1.5f, "segment " + i + " = " + segment(i));
    }
}
