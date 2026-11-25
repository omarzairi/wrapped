package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossDefeated;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.BossPhaseChanged;
import com.wrapped.testutil.EventRecorder;
import com.wrapped.world.Arena;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossTest {
    private static final float DT = 1 / 60f;
    private static final Arena ARENA = new Arena(2400, 110, 80, List.of());
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);

    private Boss sobek(BossPhase first) {
        return new Boss("SOBEK", 40, 1600, ARENA, first, new RandomXS128(3), bus);
    }

    private static void hit(Boss boss, int times) {
        for (int i = 0; i < times; i++) boss.takeHit(1, 1);
    }

    private static void step(Boss boss, float heroX, float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            boss.track(heroX, 110);
            boss.update(DT);
        }
    }

    @Test
    void startsWaking() {
        Boss boss = sobek(new SobekPhaseOne());
        assertEquals("WAKING", boss.phase().id());
        assertEquals(40, boss.hp());
        assertTrue(boss.isAlive());
    }

    @Test
    void switchesToDrowningAtSixtyPercent() {
        Boss boss = sobek(new SobekPhaseOne());
        hit(boss, 15);
        assertEquals("WAKING", boss.phase().id());
        hit(boss, 1);
        assertEquals(24, boss.hp());
        assertEquals("DROWNING", boss.phase().id());
    }

    @Test
    void enragesAtQuarter() {
        Boss boss = sobek(new SobekPhaseOne());
        hit(boss, 30);
        assertEquals(10, boss.hp());
        assertEquals("ENRAGED", boss.phase().id());
        assertEquals(1.4f, boss.body().speedMultiplier, 1e-6);
    }

    @Test
    void phaseChangePublishesEvent() {
        Boss boss = sobek(new SobekPhaseOne());
        hit(boss, 16);
        assertEquals(1, events.count(BossPhaseChanged.class));
        assertEquals("DROWNING", events.last(BossPhaseChanged.class).phase());
        assertEquals(16, events.count(BossHit.class));
        assertEquals(24, events.last(BossHit.class).hpLeft());
    }

    @Test
    void bigHitStepsThroughEveryPhase() {
        Boss boss = sobek(new SobekPhaseOne());
        boss.takeHit(35, 1);
        assertEquals("ENRAGED", boss.phase().id());
        assertEquals(2, events.count(BossPhaseChanged.class));
    }

    @Test
    void phaseChangeCancelsTheCurrentAttack() {
        Boss boss = sobek(new SobekPhaseOne());
        step(boss, 1400, 1.0f);
        assertNotNull(boss.currentAttack(), "attacking after the idle gap");
        hit(boss, 16);
        assertEquals(null, boss.currentAttack());
    }

    @Test
    void walksTowardHeroBetweenAttacks() {
        Boss boss = sobek(new SobekPhaseOne());
        step(boss, 400, 0.5f);
        assertEquals(1600 - 60, boss.x(), 2f);
        assertEquals(-1, boss.body().facing);
    }

    @Test
    void submergedBossIgnoresHits() {
        Boss boss = sobek(new SobekPhaseTwo());
        for (int i = 0; i < 600 && !boss.body().submerged; i++) step(boss, 1400, DT);
        assertTrue(boss.body().submerged, "dived within ten seconds");
        assertFalse(boss.takeHit(1, 1));
        assertEquals(40, boss.hp());
        assertEquals(0, events.count(BossHit.class));
    }

    @Test
    void deathDuringAttackClearsHitboxes() {
        Boss boss = sobek(new SobekPhaseTwo());
        Rectangle box = new Rectangle();
        for (int i = 0; i < 900 && boss.hazards().count() == 0; i++) step(boss, 1400, DT);
        assertTrue(boss.hazards().count() > 0, "a water wave is out");
        for (int i = 0; i < 900 && !boss.attackHitbox(box); i++) step(boss, 1400, DT);
        assertTrue(boss.attackHitbox(box), "an attack is live");
        assertTrue(boss.takeHit(40, 1));
        assertFalse(boss.attackHitbox(box));
        assertEquals(0, boss.hazards().count());
        assertFalse(boss.body().submerged);
        step(boss, 1400, 2f);
        assertFalse(boss.attackHitbox(box), "stays harmless after death");
    }

    @Test
    void entranceRisesFromTheWaterThenFights() {
        Boss boss = sobek(new SobekPhaseOne());
        boss.beginEntrance(900);
        assertEquals(900, boss.x(), 1e-3);
        assertTrue(boss.body().submerged);
        assertFalse(boss.isTangible(), "cannot touch or be touched while rising");
        assertFalse(boss.takeHit(1, 1));
        step(boss, 800, 0.5f);
        assertTrue(boss.body().submerged);
        assertEquals(null, boss.currentAttack());
        assertEquals(900, boss.x(), 1e-3, "holds still while rising");
        step(boss, 800, 0.6f);
        assertFalse(boss.body().submerged);
        assertTrue(boss.isTangible());
        assertEquals(null, boss.currentAttack(), "a breath before the first attack");
    }

    @Test
    void attackStartPublishesEvent() {
        Boss boss = sobek(new SobekPhaseOne());
        step(boss, 1400, 1.0f);
        assertNotNull(boss.currentAttack());
        assertEquals(1, events.count(BossAttackStarted.class));
        assertEquals(boss.currentAttack().name(), events.last(BossAttackStarted.class).attack());
    }

    @Test
    void defeatedPublishedOnce() {
        Boss boss = sobek(new SobekPhaseOne());
        assertTrue(boss.takeHit(40, 1));
        assertFalse(boss.takeHit(1, 1));
        assertEquals(1, events.count(BossDefeated.class));
        assertEquals("SOBEK", events.last(BossDefeated.class).name());
        assertFalse(boss.isAlive());
    }
}
