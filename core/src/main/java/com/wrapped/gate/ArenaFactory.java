package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;

import java.util.List;
import java.util.function.Function;

/**
 * Abstract Factory: one family per region. Everything the region needs (its minions, the boss arena with its
 * waves, the boss, the relic, the look) comes from the same factory, so a Sobek room can never get Anubis's
 * boss or Seth's minions by mistake. Room files only name their enemies; this factory makes them.
 */
public interface ArenaFactory {
    String gateName();

    Arena createArena();

    float heroSpawnX();

    List<Wave> createWaves(RandomXS128 rng);

    /** One of this region's minions by type name, standing at (x, y) in the given room; unknown names are rejected. */
    Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng);

    /** The gate's boss, or null for a gate without one. */
    Boss createBoss(EventBus bus, RandomXS128 rng);

    /** The region's lesser boss guarding a room, feet at (x, y) in that room, or null for a region without one. */
    Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y);

    /** One of this region's bosses by type name, feet at (x, y) in a room; unknown names are rejected. */
    Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y);

    /** The type name of the region's own boss, whose fall grants the relic; null for a region without one. */
    String bossType();

    /** Wraps hero stats with this gate's relic, or null when the gate gives none. */
    Function<HeroStats, RelicDecorator> relic();

    String relicId();

    ArenaTheme theme();
}
