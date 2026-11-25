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

    @Test
    void latchKeepsInteractThroughHitStop() {
        InputLatch latch = new InputLatch();
        HeroInput raw = new HeroInput();
        raw.interactPressed = true;
        latch.next(raw, false);
        assertTrue(latch.next(new HeroInput(), true).interactPressed);
        assertFalse(latch.next(new HeroInput(), true).interactPressed);
        HeroInput copy = raw.copy();
        assertTrue(copy.interactPressed);
        copy.clearPresses();
        assertFalse(copy.interactPressed);
    }

    @Test
    void latchKeepsSpellAndUltPressesThroughHitStop() {
        InputLatch latch = new InputLatch();
        HeroInput raw = new HeroInput();
        raw.spellPressed = true;
        raw.ultPressed = true;
        latch.next(raw, false);
        HeroInput out = latch.next(new HeroInput(), true);
        assertTrue(out.spellPressed);
        assertTrue(out.ultPressed);
        HeroInput after = latch.next(new HeroInput(), true);
        assertFalse(after.spellPressed);
        assertFalse(after.ultPressed);
    }
}
