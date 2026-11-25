package com.wrapped.hero;

import com.wrapped.events.Events.EnemyHit;
import com.wrapped.testutil.HeroHarness;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.DT;
import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomChangeTest {
    private final HeroHarness h = new HeroHarness();
    /** A room whose floor slab tops out at y = 100, with a raised block from x = 1000 to 1400. */
    private final Arena other = Arena.room(2000, 1000,
            List.of(new Solid(0, 0, 2000, 100), new Solid(1000, 100, 400, 300)), List.of());

    @Test
    void enterRoomClearsProjectilesAndKeepsVelocity() {
        HeroInput spell = input();
        spell.spellPressed = true;
        h.hold(spell, DT);
        assertEquals(1, h.hero.projectiles().count());
        h.hero.body().vx = 300;
        h.hero.body().vy = -200;

        h.hero.enterRoom(other, 500, 300);

        assertSame(other, h.hero.arena());
        assertEquals(0, h.hero.projectiles().count(), "spells do not follow the prince into the next room");
        assertEquals(500, h.hero.body().x, 1e-3);
        assertEquals(300, h.hero.body().y, 1e-3);
        assertEquals(300, h.hero.body().vx, 1e-3);
        assertEquals(-200, h.hero.body().vy, 1e-3);
        assertFalse(h.hero.grounded());
        h.idle(1f);
        assertEquals(100, h.hero.body().y, 1e-3, "lands on the new room's floor slab");
    }

    @Test
    void respawnAtPlacesHeroInNewArena() {
        h.hero.hurt(99, 900);
        assertTrue(h.hero.isDead());
        h.hero.respawnAt(other, 300, 100);
        assertEquals(HeroForm.KA, h.hero.state().form());
        assertSame(other, h.hero.arena());
        assertEquals(300, h.hero.body().x, 1e-3);
        assertEquals(100, h.hero.body().y, 1e-3);
        assertTrue(h.hero.grounded());
        assertEquals(HeroTuning.MAX_HEALTH, h.hero.health());
    }

    @Test
    void akhReanchorsHoverInNewRoom() {
        while (!h.hero.sun().isFull()) h.bus.publish(new EnemyHit(0, 0, 1, false));
        HeroInput ult = input();
        ult.ultPressed = true;
        h.hold(ult, DT);
        h.idle(HeroTuning.AKH_AWAKEN + 0.1f);
        assertEquals(HeroForm.AKH, h.hero.state().form());

        h.hero.enterRoom(other, 500, 400);
        h.idle(0.6f);
        assertEquals(HeroTuning.AKH_HOVER, h.hero.body().y - 100, 12, "hovers above the new room's ground");
    }
}
