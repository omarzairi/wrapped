package com.wrapped.hero;

import com.wrapped.events.Events.HeroJumped;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JumpBufferAcrossStatesTest {
    private static HeroInput press(boolean jump, boolean dash) {
        HeroInput in = input();
        in.jumpPressed = jump;
        in.jumpHeld = jump;
        in.dashPressed = dash;
        return in;
    }

    @Test
    void jumpPressedLateInDashFiresAfterDash() {
        HeroHarness h = new HeroHarness();
        h.hold(press(false, true), HeroHarness.DT).idle(0.1f).hold(press(true, false), HeroHarness.DT);
        assertTrue(h.stepUntil(hero -> hero.state().form() == HeroForm.KA, 0.3f));
        h.idle(0.05f);
        assertEquals(1, h.events.count(HeroJumped.class));
    }

    @Test
    void jumpPressedDuringBaDoesNotFireAfterRecovery() {
        HeroHarness h = new HeroHarness();
        h.hero.hurt(1, h.hero.body().x + 10);
        h.hold(press(true, false), HeroHarness.DT).idle(0.6f);
        assertEquals(0, h.events.count(HeroJumped.class));
    }
}
