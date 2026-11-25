package com.wrapped.hero;

import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.AkhFaded;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.spell.HeroProjectile;
import com.wrapped.spell.ProjectileKind;
import com.wrapped.testutil.HeroHarness;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.DT;
import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AkhStateTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroInput ult() {
        HeroInput in = input();
        in.ultPressed = true;
        return in;
    }

    private static HeroInput slash() {
        HeroInput in = input();
        in.slashPressed = true;
        return in;
    }

    private static HeroInput spell() {
        HeroInput in = input();
        in.spellPressed = true;
        return in;
    }

    private void hitEnemies(int times) {
        for (int i = 0; i < times; i++) h.bus.publish(new EnemyHit(0, 0, 1, false));
    }

    private void fillSun() {
        while (!h.hero.sun().isFull()) hitEnemies(1);
        assertTrue(h.hero.sun().isFull());
    }

    private AkhState akh() {
        return (AkhState) h.hero.state();
    }

    private void enterRadiant() {
        fillSun();
        h.hold(ult(), DT);
        h.idle(HeroTuning.AKH_AWAKEN + 0.02f);
        assertEquals(AkhState.Phase.RADIANT, akh().phase());
    }

    private long count(ProjectileKind kind) {
        return h.hero.projectiles().live().stream().map(HeroProjectile::kind).filter(kind::equals).count();
    }

    @Test
    void akhReportsItsForm() {
        assertEquals(HeroForm.AKH, new AkhState().form());
    }

    @Test
    void ultWithPartialMeterDoesNothing() {
        hitEnemies(5);
        h.hold(ult(), DT);
        assertEquals(HeroForm.KA, h.hero.state().form());
        assertEquals(5 * SunMeter.PER_HIT_DEALT, h.hero.sun().value(), 1e-4);
    }

    @Test
    void ultIgnoredWhileStunned() {
        fillSun();
        h.hero.hurt(1, 900);
        assertEquals(HeroForm.BA, h.hero.state().form());
        h.hold(ult(), DT);
        assertEquals(HeroForm.BA, h.hero.state().form());
        assertTrue(h.hero.sun().isFull(), "the meter is kept for later");
    }

    @Test
    void fullMeterUltEntersAkhEmptiesAndFreezesMeter() {
        fillSun();
        h.hold(ult(), DT);
        assertEquals(HeroForm.AKH, h.hero.state().form());
        assertEquals(0, h.hero.sun().value(), 1e-4);
        assertEquals(1, h.events.count(AkhAwakened.class));
        hitEnemies(3);
        assertEquals(0, h.hero.sun().value(), 1e-4, "the radiant form cannot feed itself");
    }

    @Test
    void awakenRisesAndBlocksDamage() {
        fillSun();
        float startY = h.hero.body().y;
        h.hold(ult(), DT);
        assertEquals(AkhState.Phase.AWAKEN, akh().phase());
        assertFalse(h.hero.hurt(1, 900), "untouchable while awakening");
        h.idle(HeroTuning.AKH_AWAKEN);
        assertEquals(startY + HeroTuning.AKH_HOVER, h.hero.body().y, 4);
        assertEquals(AkhState.Phase.RADIANT, akh().phase());
    }

    @Test
    void ultInMidAirSettlesToHoverAboveTheGround() {
        fillSun();
        h.hero.body().y = h.arena.floorY() + 400;
        h.hero.body().grounded = false;
        h.hold(ult(), DT);
        h.idle(HeroTuning.AKH_AWAKEN + 0.3f);
        assertEquals(HeroTuning.AKH_HOVER, h.hero.body().y - h.arena.floorY(), 12, "hovers just off the ground, not where he awoke");
    }

    @Test
    void ultAbovePlatformHoversOverThePlatform() {
        HeroHarness onLedge = new HeroHarness(new Arena(4000, 0, 0, List.of(new Platform(800, 1200, 300))), 1000);
        while (!onLedge.hero.sun().isFull()) onLedge.bus.publish(new EnemyHit(0, 0, 1, false));
        onLedge.hero.body().y = 300;
        onLedge.hold(ult(), DT);
        onLedge.idle(HeroTuning.AKH_AWAKEN + 0.3f);
        assertEquals(300 + HeroTuning.AKH_HOVER, onLedge.hero.body().y, 12);
    }

    @Test
    void radiantMovesAndHovers() {
        enterRadiant();
        float x0 = h.hero.body().x;
        HeroInput right = input();
        right.right = true;
        h.hold(right, 0.5f);
        assertTrue(h.hero.body().x > x0 + 100, "can still move, moved " + (h.hero.body().x - x0));
        assertEquals(HeroTuning.AKH_HOVER, h.hero.body().y - h.arena.floorY(), 12);
    }

    @Test
    void slashFiresSunBoltsNotMelee() {
        enterRadiant();
        h.hold(slash(), DT);
        h.hold(slash(), DT);
        assertEquals(1, count(ProjectileKind.SUN_BOLT), "a short cooldown between bolts");
        h.idle(HeroTuning.AKH_BOLT_EVERY);
        h.hold(slash(), DT);
        assertEquals(2, count(ProjectileKind.SUN_BOLT));
        assertNull(h.hero.activeSlash(), "no melee slash in Akh form");
        assertEquals("sun_bolt", h.events.last(SpellCast.class).spell());
    }

    @Test
    void spellFiresLanceWithoutKa() {
        enterRadiant();
        h.hold(spell(), DT);
        assertEquals(1, count(ProjectileKind.SUN_LANCE));
        assertEquals(HeroTuning.MAX_KA, h.hero.kaCharges());
        assertEquals("sun_lance", h.events.last(SpellCast.class).spell());
    }

    @Test
    void formEndsWithOneBeamThenKa() {
        enterRadiant();
        h.idle(HeroTuning.AKH_RADIANT);
        assertEquals(AkhState.Phase.FINISHER, akh().phase());
        assertEquals(1, count(ProjectileKind.EYE_OF_RA));
        assertEquals(1, h.events.count(EyeOfRaUnleashed.class));
        h.idle(HeroTuning.AKH_FINISHER + 0.05f);
        assertEquals(HeroForm.KA, h.hero.state().form());
        assertEquals(1, count(ProjectileKind.EYE_OF_RA), "the beam is fired exactly once");
        assertEquals(1, h.events.count(AkhFaded.class));
        hitEnemies(1);
        assertEquals(SunMeter.PER_HIT_DEALT, h.hero.sun().value(), 1e-4, "the meter fills again in Ka");
    }

    @Test
    void secondUltPressFiresFinisherEarly() {
        enterRadiant();
        h.idle(1f);
        h.hold(ult(), DT);
        assertEquals(AkhState.Phase.FINISHER, akh().phase());
        assertEquals(1, h.events.count(EyeOfRaUnleashed.class));
    }

    @Test
    void hurtInRadiantCostsHealthButKeepsAkh() {
        enterRadiant();
        assertTrue(h.hero.hurt(1, 900));
        assertEquals(HeroTuning.MAX_HEALTH - 1, h.hero.health());
        assertEquals(HeroForm.AKH, h.hero.state().form());
        assertEquals(0, h.hero.body().vx, 1, "immune to knockback");
    }

    @Test
    void deathDuringAkhCleansUp() {
        enterRadiant();
        h.hold(slash(), DT);
        assertTrue(h.hero.projectiles().count() > 0);
        h.hero.hurt(HeroTuning.MAX_HEALTH, 900);
        assertEquals(HeroForm.DEAD, h.hero.state().form());
        hitEnemies(1);
        assertEquals(SunMeter.PER_HIT_DEALT, h.hero.sun().value(), 1e-4, "dying unfreezes the meter");
        h.hero.respawn();
        assertEquals(HeroForm.KA, h.hero.state().form());
        assertEquals(0, h.hero.projectiles().count());
        fillSun();
        h.hold(ult(), DT);
        assertEquals(HeroForm.AKH, h.hero.state().form(), "the ult works again after a death");
    }
}
