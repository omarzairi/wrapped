package com.wrapped.hero;

import com.wrapped.events.Events.HeroDashed;
import com.wrapped.hero.stats.FeatherOfChaos;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SheutStateTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroInput dash() {
        HeroInput in = input();
        in.dashPressed = true;
        return in;
    }

    private static HeroInput jumpHeld(boolean pressed) {
        HeroInput in = input();
        in.jumpHeld = true;
        in.jumpPressed = pressed;
        return in;
    }

    @Test
    void dashMovesWithoutGravityThenReturnsToKa() {
        h.hold(jumpHeld(true), 0.1f).hold(dash(), HeroHarness.DT);
        assertEquals("SHEUT", h.hero.state().id());
        float y = h.hero.body().y;
        h.idle(0.1f);
        assertEquals(1150f, h.hero.body().vx);
        assertEquals(0f, h.hero.body().vy);
        assertEquals(y, h.hero.body().y, 1e-3);
        assertTrue(h.stepUntil(hero -> hero.state().id().equals("KA"), 0.5f));
        assertEquals(430f * 0.8f, h.hero.body().vx, 1e-3);
    }

    @Test
    void dashOnCooldownIgnored() {
        h.hold(dash(), HeroHarness.DT);
        assertTrue(h.stepUntil(hero -> hero.state().id().equals("KA"), 0.5f));
        h.hold(dash(), HeroHarness.DT);
        assertEquals("KA", h.hero.state().id());
        assertEquals(1, h.events.count(HeroDashed.class));
    }

    @Test
    void onlyOneAirDashUntilLanding() {
        h.hold(jumpHeld(true), 0.3f).hold(dash(), HeroHarness.DT).hold(jumpHeld(false), 0.44f);
        assertFalse(h.hero.grounded(), "still airborne after the cooldown expired");
        h.hold(dash(), HeroHarness.DT);
        assertEquals(1, h.events.count(HeroDashed.class));
        assertTrue(h.stepUntil(Hero::grounded, 2f));
        h.hold(dash(), HeroHarness.DT);
        assertEquals(2, h.events.count(HeroDashed.class));
    }

    @Test
    void dashBlocksDamage() {
        h.hold(dash(), HeroHarness.DT);
        assertFalse(h.hero.hurt(1, h.hero.body().x + 10));
        assertEquals(5, h.hero.health());
    }

    @Test
    void featherOfChaosLetsHimDashAgainSooner() {
        h.hero.setStats(new FeatherOfChaos(h.hero.stats()));
        h.hold(dash(), HeroHarness.DT).idle(0.28f).hold(dash(), HeroHarness.DT);
        assertEquals(2, h.events.count(HeroDashed.class), "0.28 s is past the feather's cooldown but short of the base 0.42 s");
    }
}
