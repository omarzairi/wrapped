package com.wrapped.debug;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.SobekPhaseOne;
import com.wrapped.combat.CombatResolver;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.Gate;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutopilotTest {
    private static final float DT = 1 / 60f;

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    private static void fillSun(HeroHarness h) {
        while (!h.hero.sun().isFull()) h.bus.publish(new EnemyHit(0, 0, 1, false));
    }

    @Test
    void autopilotCastsBoltAtRange() {
        HeroHarness h = new HeroHarness();
        Scarab scarab = new Scarab(1500, 60, new RandomXS128(2));
        HeroInput in = new HeroInput();
        new Autopilot().drive(h.hero, List.of(scarab), DT, in);
        assertTrue(in.spellPressed);
    }

    @Test
    void autopilotKeepsTheBoltWhenTheTargetIsClose() {
        HeroHarness h = new HeroHarness();
        Scarab scarab = new Scarab(1100, 60, new RandomXS128(2));
        HeroInput in = new HeroInput();
        new Autopilot().drive(h.hero, List.of(scarab), DT, in);
        assertFalse(in.spellPressed);
    }

    @Test
    void autopilotUltsOnTheBossWhenFull() {
        HeroHarness h = new HeroHarness();
        fillSun(h);
        Boss boss = new Boss("SOBEK", 40, 1400, h.arena, new SobekPhaseOne(), new RandomXS128(1), h.bus);
        Scarab scarab = new Scarab(1100, 60, new RandomXS128(2));
        HeroInput in = new HeroInput();
        Autopilot pilot = new Autopilot();
        pilot.drive(h.hero, List.of(scarab), DT, in);
        assertFalse(in.ultPressed, "saves the ult for the boss");
        pilot.drive(h.hero, List.of(boss), DT, in);
        assertTrue(in.ultPressed);
    }

    @Test
    void autopilotClearsTheSobekGateUsingTheWholeKit() {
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
            List<Enemy> enemies = List.copyOf(gate.enemies());
            for (Enemy e : enemies) e.update(DT);
            hero.projectiles().update(DT, enemies);
            resolver.resolve(hero, gate.enemies());
        }
        assertTrue(gate.cleared(), "cleared in " + t + " s; boss hits " + events.count(BossHit.class)
                + ", enemy hits " + events.count(EnemyHit.class));
        assertTrue(t < 80, "fits the 90 s showcase with room for the ending, took " + t);
        long bolts = events.all().stream().filter(e -> e instanceof SpellCast c && c.spell().equals("scarab_bolt")).count();
        assertTrue(bolts > 0, "cast the scarab bolt");
        assertTrue(events.count(AkhAwakened.class) >= 1, "used the ultimate");
    }
}
