package com.wrapped;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameConfigTest {
    @Test
    void virtualResolutionAndStepCap() {
        assertEquals(1280f, GameConfig.VIRTUAL_WIDTH);
        assertEquals(720f, GameConfig.VIRTUAL_HEIGHT);
        assertEquals(1f / 30f, GameConfig.MAX_FRAME_DT, 1e-6);
        assertTrue(new File(System.getProperty("wrapped.assets")).isDirectory());
    }
}
