package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.SunFreed;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The swallowed sun breaks free at Apep's last phase and its eye is wrapped onto the prince mid-fight, once. */
class ApepFightTest {
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final Arena coils = Arena.room(2560, 720, List.of(),
            List.of(new Platform(600, 900, 200), new Platform(1150, 1400, 260), new Platform(1650, 1950, 200)));
    private final Hero hero = new Hero(bus, coils, 700);

    @BeforeEach
    void freshRun() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    private BossFight fight() {
        return new BossFight(new BossDef("apep", 1025, 40, List.of()), "apep/apeps_coils", coils, new ApepArenaFactory(),
                new RandomXS128(1), bus);
    }

    private void breakTheSunFree(BossFight fight, List<Enemy> enemies) {
        Boss apep = fight.boss();
        apep.takeHit(apep.maxHp() * 3 / 4, 1);
        fight.update(hero, enemies);
    }

    @Test
    void theEyeOfRaIsWrappedOnceWhenTheSunBreaksFree() {
        BossFight fight = fight();
        List<Enemy> enemies = new ArrayList<>(List.of(fight.boss()));
        fight.update(hero, enemies);
        assertFalse(hero.stats().hasRelic(EyeOfRa.ID), "not before the last phase");
        breakTheSunFree(fight, enemies);
        assertTrue(hero.stats().hasRelic(EyeOfRa.ID), "wrapped onto him mid-fight");
        assertTrue(ThothRecord.getInstance().relics().contains(EyeOfRa.ID), "and kept in the run");
        assertTrue(hero.sun().isFull(), "the freed sun fills his meter, ready for the bigger beam");
        assertEquals(1, events.count(SunFreed.class));
        assertEquals(1, events.count(RelicGained.class));
        fight.update(hero, enemies);
        fight.boss().takeHit(fight.boss().maxHp(), 1);
        fight.update(hero, enemies);
        assertEquals(1, events.count(GateCleared.class), "beating him clears the region");
        assertEquals(1, events.count(RelicGained.class), "the eye is never wrapped twice, not even when he falls");
        assertEquals(1, events.count(SunFreed.class));
    }

    @Test
    void theEyeIsKeptWhenThePrinceDiesAndTheFightStartsOver() {
        BossFight first = fight();
        List<Enemy> enemies = new ArrayList<>(List.of(first.boss()));
        breakTheSunFree(first, enemies);
        hero.respawnAt(coils, 700, 200);
        assertTrue(hero.stats().hasRelic(EyeOfRa.ID), "death keeps what he has earned");
        BossFight again = fight();
        assertEquals(again.boss().maxHp(), again.boss().hp(), "Apep is whole again");
        List<Enemy> retry = new ArrayList<>(List.of(again.boss()));
        breakTheSunFree(again, retry);
        assertEquals(1, events.count(RelicGained.class), "no second eye on the second attempt");
    }
}
