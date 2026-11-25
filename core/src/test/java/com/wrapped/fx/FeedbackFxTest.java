package com.wrapped.fx;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.anim.Skeleton;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.combat.SlashKind;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.Events.SpellCast;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeedbackFxTest {
    private final Skeleton skeleton = Skeleton.build(RigLoader.parse(AfterimagesTest.RIG), image -> null);

    private record Wired(EventBus bus, ParticleSystem particles, SlashArcs arcs) {
    }

    private Wired wire() {
        EventBus bus = new EventBus();
        ParticleSystem particles = new ParticleSystem(new RandomXS128(3));
        SlashArcs arcs = new SlashArcs();
        new FeedbackFx(particles, arcs, skeleton).listenTo(bus);
        return new Wired(bus, particles, arcs);
    }

    @Test
    void enemyHitSpawnsSparks() {
        Wired w = wire();
        w.bus().publish(new EnemyHit(500, 165, 1, false));
        assertTrue(w.particles().count() >= 22);
    }

    @Test
    void burstMakesSparks() {
        Wired w = wire();
        w.bus().publish(new SpellBurst(500, 200));
        assertTrue(w.particles().count() >= 30, "got " + w.particles().count());
    }

    @Test
    void spellCastFlashesAtTheHand() {
        Wired w = wire();
        w.bus().publish(new SpellCast("scarab_bolt", 500, 200, 1));
        assertTrue(w.particles().count() >= 1);
    }

    @Test
    void strongerLandingSpawnsMoreDust() {
        Wired soft = wire(), hard = wire();
        soft.bus().publish(new HeroLanded(500, 110, 0f));
        hard.bus().publish(new HeroLanded(500, 110, 1f));
        assertTrue(hard.particles().count() > soft.particles().count());
    }

    @Test
    void slashStruckAddsMirroredArcWhenFacingLeft() {
        Wired w = wire();
        w.bus().publish(new SlashStruck(SlashKind.OVERHEAD, -1));
        assertEquals(1, w.arcs().count());
        assertEquals(40f, w.arcs().lastFromDeg(), 1e-4);
    }
}
