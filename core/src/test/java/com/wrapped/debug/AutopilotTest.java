package com.wrapped.debug;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.combat.CombatResolver;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.Gate;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AutopilotTest {
    private static final float DT = 1 / 60f;

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    @Test
    void autopilotClearsTheSobekGate() {
        ThothRecord.getInstance().setDemoInvincible(true);
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        ArenaFactory factory = new SobekArenaFactory();
        Hero hero = new Hero(bus, factory.createArena(), factory.heroSpawnX());
        Gate gate = new Gate(factory, bus, hero, new RandomXS128(7));
        CombatResolver resolver = new CombatResolver(bus);
        Autopilot pilot = new Autopilot();
        HeroInput input = new HeroInput();
        gate.start();

        float t = 0;
        for (; t < 90 && !gate.cleared(); t += DT) {
            pilot.drive(hero, gate.enemies(), DT, input);
            hero.update(input, DT);
            gate.update(DT);
            for (Enemy e : List.copyOf(gate.enemies())) e.update(DT);
            resolver.resolve(hero, gate.enemies());
        }
        assertTrue(gate.cleared(), "cleared in " + t + " s; boss hits " + events.count(BossHit.class)
                + ", enemy hits " + events.count(EnemyHit.class));
        assertTrue(t < 80, "fits the 90 s showcase with room for the ending, took " + t);
    }
}
