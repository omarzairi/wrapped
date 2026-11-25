package com.wrapped.world;

import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;

import java.util.List;

/** The M1 training room: a tomb floor, two stone ledges and two dummies. */
public final class TestArena {
    public static final Arena ARENA = new Arena(2400, 110, 80, 700,
            List.of(new Platform(700, 960, 300), new Platform(1560, 1820, 300)));
    public static final float SPAWN_X = 400;

    private TestArena() {
    }

    public static List<Enemy> createEnemies() {
        return List.of(new DummyEnemy(1500, ARENA.floorY(), 0), new DummyEnemy(1950, ARENA.floorY(), 150));
    }
}
