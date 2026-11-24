package com.wrapped.hero;

import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.testutil.HeroHarness;
import com.wrapped.world.Arena;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HurtAndDeathTest {
    private final HeroHarness h = new HeroHarness();

    private float x() {
        return h.hero.body().x;
    }

    @Test
    void hurtCostsHealthKnocksBackAwayAndEntersBa() {
        assertTrue(h.hero.hurt(1, x() + 50));
        assertEquals(4, h.hero.health());
        assertEquals(-380f, h.hero.body().vx);
        assertEquals(420f, h.hero.body().vy);
        assertEquals("BA", h.hero.state().id());
        assertEquals(4, h.events.last(HeroHurt.class).healthLeft());
    }

    @Test
    void baIgnoresInputThenReturnsToKa() {
        HeroHarness idle = new HeroHarness();
        h.hero.hurt(1, x() + 50);
        idle.hero.hurt(1, idle.hero.body().x + 50);
        HeroInput right = input();
        right.right = true;
        h.hold(right, 0.2f);
        idle.idle(0.2f);
        assertEquals(idle.hero.body().x, h.hero.body().x, 1e-3);
        assertEquals(idle.hero.body().vx, h.hero.body().vx, 1e-3);
        assertTrue(h.stepUntil(hero -> hero.state().id().equals("KA"), 0.25f));
    }

    @Test
    void invulnerabilityBlocksSecondHit() {
        assertTrue(h.hero.hurt(1, x() + 10));
        h.idle(0.5f);
        assertFalse(h.hero.hurt(1, x() + 10));
        assertEquals(4, h.hero.health());
        h.idle(0.6f);
        assertTrue(h.hero.hurt(1, x() + 10));
        assertEquals(3, h.hero.health());
    }

    @Test
    void twoHitsSameFrameCostOneHealth() {
        assertTrue(h.hero.hurt(1, x() + 10));
        assertFalse(h.hero.hurt(1, x() - 10));
        assertEquals(4, h.hero.health());
    }

    @Test
    void deathPublishedExactlyOnce() {
        assertTrue(h.hero.hurt(5, x() + 10));
        for (int i = 0; i < 3; i++) assertFalse(h.hero.hurt(1, x() + 10));
        assertTrue(h.hero.isDead());
        assertEquals(0, h.hero.health());
        assertEquals(1, h.events.count(HeroDied.class));
    }

    @Test
    void knockbackIntoWallStaysInsideArena() {
        HeroHarness walled = new HeroHarness(new Arena(4000, 0, 80, List.of()), 110);
        walled.hero.hurt(1, 200);
        walled.idle(0.5f);
        assertTrue(walled.hero.body().x >= 80 + 26, "x=" + walled.hero.body().x);
    }

    @Test
    void slashPressedDuringBaDoesNotFireAfterRecovery() {
        h.hero.hurt(1, x() + 10);
        HeroInput slash = input();
        slash.slashPressed = true;
        h.hold(slash, HeroHarness.DT).idle(0.6f);
        assertEquals("KA", h.hero.state().id());
        assertEquals(0, h.events.count(SlashStarted.class));
    }

    @Test
    void respawnRestoresFullHealthInKa() {
        h.hold(input(), 0.1f);
        h.hero.hurt(5, x() + 10);
        h.hero.respawn();
        assertEquals(5, h.hero.health());
        assertEquals("KA", h.hero.state().id());
        assertEquals(1000f, h.hero.body().x);
        assertFalse(h.hero.isDead());
        assertFalse(h.hero.isInvulnerable());
        assertEquals(1, h.events.count(HeroRespawned.class));
    }
}
