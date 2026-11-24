package com.wrapped.fx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LightFieldTest {
    private final LightField lights = new LightField();

    @Test
    void peaksAtCenterAndFadesToZeroAtRadius() {
        lights.add(100, 100, 200, 1, 1, 1, 0.8f);
        assertEquals(0.8f, lights.intensityAt(100, 100), 1e-6);
        assertEquals(0.2f, lights.intensityAt(200, 100), 1e-6);
        assertEquals(0f, lights.intensityAt(300, 100), 1e-6);
        assertEquals(0f, lights.intensityAt(900, 900), 1e-6);
    }

    @Test
    void overlappingLightsSumButClampAtOne() {
        lights.add(0, 0, 100, 1, 1, 1, 0.4f);
        lights.add(0, 0, 100, 1, 1, 1, 0.4f);
        assertEquals(0.8f, lights.intensityAt(0, 0), 1e-6);
        lights.add(0, 0, 100, 1, 1, 1, 0.9f);
        assertEquals(1f, lights.intensityAt(0, 0), 1e-6);
        lights.clear();
        assertEquals(0f, lights.intensityAt(0, 0), 1e-6);
    }
}
