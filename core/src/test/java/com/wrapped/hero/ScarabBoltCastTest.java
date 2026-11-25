package com.wrapped.hero;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.spell.HeroProjectile;
import com.wrapped.spell.ProjectileKind;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.DT;
import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScarabBoltCastTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroInput spell() {
        HeroInput in = input();
        in.spellPressed = true;
        return in;
    }

    @Test
    void castingSpendsOneChargeAndSpawnsBolt() {
        assertEquals(HeroTuning.MAX_KA, h.hero.kaCharges());
        h.hold(spell(), DT);
        assertEquals(2, h.hero.kaCharges());
        assertEquals(1, h.hero.projectiles().count());
        HeroProjectile bolt = h.hero.projectiles().live().get(0);
        assertEquals(ProjectileKind.SCARAB_BOLT, bolt.kind());
        assertEquals(1, bolt.facing());
        assertTrue(bolt.x() > h.hero.body().x, "fired from in front of the prince");
        assertEquals("scarab_bolt", h.events.last(SpellCast.class).spell());
        assertTrue(h.hero.body().vx < 0, "the cast pushes him back");
    }

    @Test
    void noChargesNoBolt() {
        for (int i = 0; i < 3; i++) h.hold(spell(), DT);
        assertEquals(0, h.hero.kaCharges());
        h.hold(spell(), DT);
        assertEquals(3, h.hero.projectiles().count());
        assertEquals(3, h.events.count(SpellCast.class));
    }

    @Test
    void twoMeleeHitsRefillOneCharge() {
        h.hold(spell(), DT);
        assertEquals(2, h.hero.kaCharges());
        h.hero.onSlashLanded(SlashKind.OVERHEAD);
        assertEquals(2, h.hero.kaCharges());
        h.hero.onSlashLanded(SlashKind.UPSWING);
        assertEquals(3, h.hero.kaCharges());
    }

    @Test
    void chargesCapAtThree() {
        for (int i = 0; i < 10; i++) h.hero.onSlashLanded(SlashKind.OVERHEAD);
        assertEquals(3, h.hero.kaCharges());
        h.hold(spell(), DT);
        h.hero.onSlashLanded(SlashKind.OVERHEAD);
        assertEquals(2, h.hero.kaCharges(), "hits made while full are not banked");
    }

    @Test
    void respawnClearsProjectilesAndRefillsKa() {
        h.hold(spell(), DT);
        h.hold(spell(), DT);
        h.hero.respawn();
        assertEquals(3, h.hero.kaCharges());
        assertEquals(0, h.hero.projectiles().count());
    }
}
