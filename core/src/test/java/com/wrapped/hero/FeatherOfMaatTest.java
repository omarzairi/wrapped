package com.wrapped.hero;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.combat.CombatResolver;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.Events;
import com.wrapped.hero.stats.FeatherOfMaat;
import com.wrapped.spell.ScarabBolt;
import com.wrapped.testutil.EventRecorder;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The Feather of Ma'at: every twelve hits the prince lands weigh true, and one ankh comes back. */
class FeatherOfMaatTest {
    private final HeroHarness h = new HeroHarness();

    private void wounded(boolean feather) {
        if (feather) h.hero.setStats(new FeatherOfMaat(h.hero.stats()));
        h.hero.hurt(2, h.hero.body().x + 50);
        assertEquals(3, h.hero.health());
    }

    @Test
    void featherOfMaatHealsEveryTwelveHits() {
        wounded(true);
        for (int i = 0; i < 11; i++) h.hero.onHitLanded();
        assertEquals(3, h.hero.health(), "eleven hits are not yet enough");
        h.hero.onHitLanded();
        assertEquals(4, h.hero.health(), "the twelfth gives an ankh back");
        for (int i = 0; i < 12; i++) h.hero.onHitLanded();
        assertEquals(5, h.hero.health());
    }

    @Test
    void anAnkhGivenBackIsAnnouncedSoItCanBeSeen() {
        wounded(true);
        EventRecorder seen = EventRecorder.on(h.bus, Events.HeroHealed.class);
        for (int i = 0; i < 12; i++) h.hero.onHitLanded();
        assertEquals(1, seen.count(Events.HeroHealed.class));
        assertEquals(4, seen.last(Events.HeroHealed.class).healthLeft());
    }

    @Test
    void aHealAtFullHealthGivesNothingAndAnnouncesNothing() {
        h.hero.setStats(new FeatherOfMaat(h.hero.stats()));
        EventRecorder seen = EventRecorder.on(h.bus, Events.HeroHealed.class);
        for (int i = 0; i < 12; i++) h.hero.onHitLanded();
        assertEquals(0, seen.count(Events.HeroHealed.class));
    }

    @Test
    void healingNeverPassesTheMaximum() {
        h.hero.setStats(new FeatherOfMaat(h.hero.stats()));
        for (int i = 0; i < 24; i++) h.hero.onHitLanded();
        assertEquals(5, h.hero.health());
    }

    @Test
    void withoutTheFeatherHitsNeverHeal() {
        wounded(false);
        for (int i = 0; i < 24; i++) h.hero.onHitLanded();
        assertEquals(3, h.hero.health());
    }

    @Test
    void boltHitsCountTowardTheFeatherToo() {
        wounded(true);
        CombatResolver resolver = new CombatResolver(h.bus);
        for (int i = 0; i < 12; i++) {
            Scarab scarab = new Scarab(1300, 60, new RandomXS128(i));
            h.hero.projectiles().spawn(new ScarabBolt(1290, 60, 1));
            resolver.resolve(h.hero, List.of(scarab));
        }
        assertEquals(4, h.hero.health(), "twelve bolts that land heal like twelve slashes");
    }
}
