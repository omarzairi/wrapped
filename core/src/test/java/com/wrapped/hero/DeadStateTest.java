package com.wrapped.hero;

import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeadStateTest {
    @Test
    void deadHeroStopsSlidingInDeadForm() {
        HeroHarness h = new HeroHarness();
        h.hero.hurt(5, h.hero.body().x + 10);
        h.idle(0.8f);
        assertEquals(HeroForm.DEAD, h.hero.state().form());
        assertTrue(h.hero.isDead());
        assertEquals(0f, h.hero.body().vx);
        assertFalse(h.hero.hurt(1, h.hero.body().x));
    }
}
