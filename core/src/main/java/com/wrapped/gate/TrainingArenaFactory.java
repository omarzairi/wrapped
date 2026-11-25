package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;
import com.wrapped.world.TestArena;

import java.util.List;
import java.util.function.Function;

/** The training tomb from milestone 1: two dummies and nothing else. A second family that proves the gate code is factory-agnostic. */
public final class TrainingArenaFactory implements ArenaFactory {
    @Override
    public String gateName() {
        return "TRAINING";
    }

    @Override
    public Arena createArena() {
        return TestArena.ARENA;
    }

    @Override
    public float heroSpawnX() {
        return TestArena.SPAWN_X;
    }

    @Override
    public List<Wave> createWaves(RandomXS128 rng) {
        float floor = TestArena.ARENA.floorY();
        return List.of(new Wave(List.of(() -> new DummyEnemy(1500, floor, 0), () -> new DummyEnemy(1950, floor, 150))));
    }

    @Override
    public Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng) {
        if ("dummy".equals(type)) return new DummyEnemy(x, y, 0);
        throw new IllegalArgumentException("gate " + gateName() + " has no minion '" + type + "'");
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return null;
    }

    @Override
    public Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        return null;
    }

    @Override
    public Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        throw new IllegalArgumentException("gate " + gateName() + " has no boss '" + type + "'");
    }

    @Override
    public String bossType() {
        return null;
    }

    @Override
    public Function<HeroStats, RelicDecorator> relic() {
        return null;
    }

    @Override
    public String relicId() {
        return null;
    }

    @Override
    public ArenaTheme theme() {
        return new ArenaTheme("arena/test_tomb.png", 1, 1, 1, false, null, null);
    }
}
