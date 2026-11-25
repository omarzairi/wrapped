package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;

import java.util.ArrayList;
import java.util.List;

/** Runs one gate built by an {@link ArenaFactory}: minion waves, then the boss, then the relic. Dying sends the hero back to wave 1. */
public final class Gate {
    static final float BOSS_DELAY = 3.0f;
    private static final float BOSS_WALL_GAP = 300;

    private final ArenaFactory factory;
    private final EventBus events;
    private final Hero hero;
    private final RandomXS128 rng;
    private final List<Enemy> enemies = new ArrayList<>();
    private WaveDirector director;
    private Boss boss;
    private float bossTimer;
    private boolean cleared, restartPending;

    public Gate(ArenaFactory factory, EventBus events, Hero hero, RandomXS128 rng) {
        this.factory = factory;
        this.events = events;
        this.hero = hero;
        this.rng = rng;
        events.subscribe(HeroDied.class, e -> restartPending = !cleared);
        events.subscribe(HeroRespawned.class, e -> {
            boolean restart = restartPending && !cleared;
            restartPending = false;
            if (restart) start();
        });
    }

    /** Begins (or rebegins) the gate from wave 1 with a fresh boss. */
    public void start() {
        enemies.clear();
        boss = null;
        bossTimer = 0;
        cleared = false;
        director = new WaveDirector(factory.createWaves(rng), events);
        director.start();
        director.update(0, enemies);
    }

    public void update(float dt) {
        if (director == null || cleared) return;
        director.update(dt, enemies);
        enemies.removeIf(e -> e != boss && !e.isAlive() && !e.respawns());
        if (boss == null) {
            if (!director.wavesDone()) return;
            bossTimer += dt;
            if (bossTimer >= BOSS_DELAY) summonBoss();
        } else if (!boss.isAlive()) {
            clear();
        }
    }

    private void summonBoss() {
        boss = factory.createBoss(events, rng);
        if (boss == null) {
            clear();
            return;
        }
        boss.beginEntrance(farSideFromHero());
        enemies.add(boss);
        events.publish(new BossAppeared(boss.name(), boss.maxHp()));
    }

    /** Where the boss rises: well away from the hero, so his arrival can never land a free hit. */
    private float farSideFromHero() {
        Arena arena = factory.createArena();
        float middle = (arena.minX() + arena.maxX()) / 2;
        return hero.body().x < middle ? arena.maxX() - BOSS_WALL_GAP : arena.minX() + BOSS_WALL_GAP;
    }

    private void clear() {
        cleared = true;
        events.publish(new GateCleared(factory.gateName(), factory.relicId()));
        if (factory.relic() == null) return;
        HeroStats before = hero.stats();
        HeroStats after = RelicDecorator.wrapOnce(before, factory.relic(), factory.relicId());
        if (after == before) return;
        hero.setStats(after);
        events.publish(new RelicGained(factory.relicId(), after.description()));
    }

    /** Everything on the field right now: live minions and, once summoned, the boss (alive or fallen). */
    public List<Enemy> enemies() {
        return enemies;
    }

    public Boss boss() {
        return boss;
    }

    public boolean cleared() {
        return cleared;
    }

    public ArenaFactory factory() {
        return factory;
    }
}
