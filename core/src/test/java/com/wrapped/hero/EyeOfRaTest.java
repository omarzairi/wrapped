package com.wrapped.hero;

import com.wrapped.events.Events.EnemyHit;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.hero.stats.Relics;
import com.wrapped.spell.EyeOfRaBeam;
import com.wrapped.spell.HeroProjectile;
import com.wrapped.testutil.HeroHarness;
import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.DT;
import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EyeOfRaTest {
    private final HeroHarness h = new HeroHarness();

    private void awaken() {
        while (!h.hero.sun().isFull()) h.bus.publish(new EnemyHit(0, 0, 1, false));
        HeroInput ult = input();
        ult.ultPressed = true;
        h.hold(ult, DT);
        h.idle(HeroTuning.AKH_AWAKEN + 0.02f);
        assertEquals(AkhState.Phase.RADIANT, ((AkhState) h.hero.state()).phase());
    }

    private EyeOfRaBeam beam() {
        for (HeroProjectile p : h.hero.projectiles().live()) if (p instanceof EyeOfRaBeam b) return b;
        return null;
    }

    @Test
    void theEyeOfRaIsARelicTheRegistryCanWrap() {
        assertEquals(1, new BaseHeroStats().akhPower(), 1e-6, "the bare prince's ultimate is unchanged");
        assertTrue(Relics.ids().contains(EyeOfRa.ID));
        assertTrue(Relics.wrap(new BaseHeroStats(), EyeOfRa.ID).hasRelic(EyeOfRa.ID));
        assertEquals(1.5f, new EyeOfRa(new BaseHeroStats()).akhPower(), 1e-6);
    }

    @Test
    void eyeOfRaWidensTheBeamAndLengthensTheForm() {
        h.hero.setStats(new EyeOfRa(h.hero.stats()));
        awaken();
        h.idle(HeroTuning.AKH_RADIANT + 0.5f);
        assertEquals(AkhState.Phase.RADIANT, ((AkhState) h.hero.state()).phase(), "the form outlasts its usual length");
        h.idle(HeroTuning.AKH_RADIANT * 0.5f);
        EyeOfRaBeam beam = beam();
        assertNotNull(beam, "the form ends with the beam at half again its length");
        Rectangle box = new Rectangle();
        beam.hitbox(box);
        assertEquals(2 * EyeOfRaBeam.VERTICAL_REACH * 1.5f, box.height, 1e-3, "a beam half again as tall");
        assertEquals(9, beam.damage(), "and as strong");
    }

    @Test
    void withoutTheEyeTheBeamKeepsItsSize() {
        awaken();
        h.idle(HeroTuning.AKH_RADIANT + 0.05f);
        EyeOfRaBeam beam = beam();
        assertNotNull(beam);
        Rectangle box = new Rectangle();
        beam.hitbox(box);
        assertEquals(2 * EyeOfRaBeam.VERTICAL_REACH, box.height, 1e-3);
        assertEquals(6, beam.damage());
    }
}
