package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringTest {
    @Test
    void convergesToTarget() {
        Spring s = new Spring(0, 320, 13);
        s.setTarget(1);
        for (int i = 0; i < 120; i++) s.update(1 / 60f);
        assertEquals(1f, s.value(), 0.01f);
    }

    @Test
    void overshootsWhenUnderdamped() {
        Spring s = new Spring(0, 320, 13);
        s.setTarget(1);
        float max = 0;
        for (int i = 0; i < 60; i++) {
            s.update(1 / 60f);
            max = Math.max(max, s.value());
        }
        assertTrue(max > 1.05f, "peak " + max);
    }
}
