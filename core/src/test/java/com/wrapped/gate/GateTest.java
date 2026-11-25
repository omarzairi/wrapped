package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.WaveStarted;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GateTest {
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final ArenaFactory factory = new SobekArenaFactory();
    private final Hero hero = new Hero(bus, factory.createArena(), factory.heroSpawnX());
    private final Gate gate = new Gate(factory, bus, hero, new RandomXS128(9));

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    private void step(float seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) {
            gate.update(1 / 60f);
            for (Enemy e : List.copyOf(gate.enemies())) e.update(1 / 60f);
        }
    }

    private void killEverything() {
        for (Enemy e : List.copyOf(gate.enemies())) e.takeHit(99, 1);
    }

    private void clearWaves() {
        for (int wave = 0; wave < 3; wave++) {
            killEverything();
            step(1.6f);
        }
    }

    @Test
    void bossAppearsAfterLastWave() {
        gate.start();
        assertEquals(3, gate.enemies().size());
        clearWaves();
        assertEquals(3, events.count(WaveStarted.class));
        assertNull(gate.boss(), "a beat of silence before the boss");
        step(1.6f);
        assertNotNull(gate.boss());
        assertTrue(gate.enemies().contains(gate.boss()));
        assertEquals(new BossAppeared("SOBEK", SobekArenaFactory.BOSS_HP), events.last(BossAppeared.class));
    }

    @Test
    void bossRisesOnTheFarSideOfTheHero() {
        gate.start();
        clearWaves();
        hero.body().x = 1700;
        step(1.6f);
        assertNotNull(gate.boss());
        assertTrue(Math.abs(gate.boss().x() - hero.body().x) > 800, "boss x=" + gate.boss().x());
        assertTrue(gate.boss().body().submerged, "rises out of the water");
        assertFalse(gate.boss().isTangible());
    }

    @Test
    void deadMinionsLeaveTheField() {
        gate.start();
        killEverything();
        step(0.1f);
        assertTrue(gate.enemies().isEmpty());
    }

    @Test
    void relicGrantedOnce() {
        gate.start();
        clearWaves();
        step(2.7f);
        gate.boss().takeHit(gate.boss().maxHp(), 1);
        step(1f);
        assertEquals(1, events.count(GateCleared.class));
        assertEquals(new GateCleared("SOBEK", "scale_of_sobek"), events.last(GateCleared.class));
        assertEquals(1, events.count(RelicGained.class));
        assertTrue(hero.stats().hasRelic("scale_of_sobek"));
        assertEquals(0.25f, hero.stats().blockChance(), 1e-6);
        assertTrue(gate.cleared());
    }

    @Test
    void clearingTheGateAgainDoesNotStackTheRelic() {
        hero.setStats(RelicDecorator.wrapOnce(hero.stats(), ScaleOfSobek::new, ScaleOfSobek.ID));
        gate.start();
        clearWaves();
        step(2.7f);
        gate.boss().takeHit(gate.boss().maxHp(), 1);
        step(0.1f);
        assertEquals(0.25f, hero.stats().blockChance(), 1e-6);
    }

    @Test
    void heroDeathRestartsGateKeepingRelics() {
        hero.setStats(RelicDecorator.wrapOnce(hero.stats(), ScaleOfSobek::new, ScaleOfSobek.ID));
        gate.start();
        killEverything();
        step(1.6f);
        assertEquals(2, events.last(WaveStarted.class).index());

        hero.setRandom(new RandomXS128(1) {
            @Override
            public float nextFloat() {
                return 0.99f;
            }
        });
        hero.hurt(99, hero.body().x + 10);
        assertTrue(hero.isDead());
        step(0.5f);
        hero.respawn();
        step(0.1f);

        assertEquals(1, events.last(WaveStarted.class).index(), "back to wave 1");
        assertEquals(3, gate.enemies().size());
        assertNull(gate.boss());
        assertFalse(gate.cleared());
        assertTrue(hero.stats().hasRelic("scale_of_sobek"), "relics survive death");
    }

    @Test
    void aBossKilledAfterTheHeroDiedStaysCleared() {
        gate.start();
        clearWaves();
        step(2.7f);
        hero.hurt(99, hero.body().x + 10);
        assertTrue(hero.isDead());
        gate.boss().takeHit(gate.boss().maxHp(), 1);
        step(0.1f);
        assertTrue(gate.cleared(), "a bolt still in flight landed the last hit");
        hero.respawn();
        step(0.1f);
        assertTrue(gate.cleared(), "a gate cleared by a posthumous hit is not restarted");
        assertEquals(3, events.count(WaveStarted.class), "no wave 1 again");
    }

    @Test
    void respawningTrainingDummiesStayAndNeverClearTheGate() {
        TrainingArenaFactory training = new TrainingArenaFactory();
        Hero trainee = new Hero(bus, training.createArena(), training.heroSpawnX());
        Gate room = new Gate(training, bus, trainee, new RandomXS128(1));
        room.start();
        for (Enemy e : List.copyOf(room.enemies())) e.takeHit(99, 1);
        for (int i = 0; i < 300; i++) {
            room.update(1 / 60f);
            for (Enemy e : List.copyOf(room.enemies())) e.update(1 / 60f);
        }
        assertEquals(2, room.enemies().size());
        assertTrue(room.enemies().stream().allMatch(Enemy::isAlive), "dummies came back");
        assertFalse(room.cleared());
    }

    @Test
    void demoInvincibleHeroTakesNoDamage() {
        ThothRecord.getInstance().setDemoInvincible(true);
        assertFalse(hero.hurt(2, hero.body().x + 10));
        assertEquals(5, hero.health());
    }

    @Test
    void thothRecordsTheRelic() {
        ThothRecord.getInstance().listenTo(bus);
        gate.start();
        clearWaves();
        step(2.7f);
        gate.boss().takeHit(gate.boss().maxHp(), 1);
        step(0.1f);
        assertTrue(ThothRecord.getInstance().relics().contains("scale_of_sobek"));
    }
}
