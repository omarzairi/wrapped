package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;

import java.util.List;
import java.util.function.Function;

/**
 * Abstract Factory: one family per gate. Everything a gate needs (room, minion waves, boss, relic, look)
 * comes from the same factory, so a Sobek room can never get Anubis's boss by mistake.
 */
public interface ArenaFactory {
    String gateName();

    Arena createArena();

    float heroSpawnX();

    List<Wave> createWaves(RandomXS128 rng);

    /** The gate's boss, or null for a gate without one. */
    Boss createBoss(EventBus bus, RandomXS128 rng);

    /** Wraps hero stats with this gate's relic, or null when the gate gives none. */
    Function<HeroStats, RelicDecorator> relic();

    String relicId();

    ArenaTheme theme();
}
