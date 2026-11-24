package com.wrapped.input;

import com.wrapped.hero.HeroInput;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputLatchTest {
    @Test
    void pressDuringFrozenFrameIsDeliveredOnNextSimulatedFrame() {
        InputLatch latch = new InputLatch();
        HeroInput raw = new HeroInput();
        raw.slashPressed = true;
        latch.next(raw, false);
        HeroInput quiet = new HeroInput();
        quiet.right = true;
        HeroInput out = latch.next(quiet, true);
        assertTrue(out.slashPressed);
        assertTrue(out.right);
        assertFalse(latch.next(quiet, true).slashPressed, "delivered only once");
    }
}
