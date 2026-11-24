package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EasingTest {
    @Test
    void endpointsAndMidpoints() {
        for (Easing e : Easing.values()) {
            assertEquals(0f, e.apply(0f), 1e-6, e + " at 0");
            assertEquals(1f, e.apply(1f), 1e-6, e + " at 1");
        }
        assertEquals(0.5f, Easing.LINEAR.apply(0.5f), 1e-6);
        assertEquals(0.25f, Easing.EASE_IN.apply(0.5f), 1e-6);
        assertEquals(0.75f, Easing.EASE_OUT.apply(0.5f), 1e-6);
        assertEquals(0.875f, Easing.EASE_OUT_CUBIC.apply(0.5f), 1e-6);
        assertEquals(0.5f, Easing.SMOOTH.apply(0.5f), 1e-6);
        assertEquals(1f, Easing.EASE_OUT.apply(3f), 1e-6, "input is clamped");
    }
}
