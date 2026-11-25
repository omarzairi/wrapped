package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.SobekPhaseOne;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The first gate: Sobek's flooded hall, scarab swarms and crocodile hatchlings, and the Scale of Sobek. */
public final class SobekArenaFactory implements ArenaFactory {
    private static final Arena ARENA = new Arena(2400, 110, 80, 700,
            List.of(new Platform(650, 900, 300), new Platform(1500, 1750, 300)));
    private static final float LEFT_EDGE = 200, RIGHT_EDGE = 2200, SWARM_HEIGHT = 420;
    /** Sized for a prince with a ranged kit: about 60 slashes, fewer with bolts and the ultimate. */
    public static final int BOSS_HP = 60;

    @Override
    public String gateName() {
        return "SOBEK";
    }

    @Override
    public Arena createArena() {
        return ARENA;
    }

    @Override
    public float heroSpawnX() {
        return 500;
    }

    @Override
    public List<Wave> createWaves(RandomXS128 rng) {
        float floor = ARENA.floorY();
        return List.of(
                new Wave(List.of(scarab(RIGHT_EDGE, SWARM_HEIGHT, rng), scarab(RIGHT_EDGE - 120, SWARM_HEIGHT + 90, rng),
                        scarab(LEFT_EDGE, SWARM_HEIGHT + 40, rng))),
                new Wave(List.of(hatchling(RIGHT_EDGE, floor), hatchling(LEFT_EDGE, floor),
                        scarab(RIGHT_EDGE, SWARM_HEIGHT, rng), scarab(LEFT_EDGE + 60, SWARM_HEIGHT + 80, rng))),
                new Wave(List.of(hatchling(RIGHT_EDGE, floor), hatchling(RIGHT_EDGE - 150, floor), hatchling(LEFT_EDGE, floor))));
    }

    private static Supplier<Enemy> scarab(float x, float y, RandomXS128 rng) {
        return () -> new Scarab(ARENA, x, y, rng);
    }

    private static Supplier<Enemy> hatchling(float x, float floor) {
        return () -> new CrocHatchling(ARENA, x, floor);
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return new Boss("SOBEK", BOSS_HP, 1700, ARENA, new SobekPhaseOne(), rng, bus);
    }

    @Override
    public Function<HeroStats, RelicDecorator> relic() {
        return ScaleOfSobek::new;
    }

    @Override
    public String relicId() {
        return ScaleOfSobek.ID;
    }

    @Override
    public ArenaTheme theme() {
        return new ArenaTheme("arena/test_tomb.png", 0.75f, 0.95f, 0.95f, true, "boss/sobek.rig.json", "THE DROWNED JAW");
    }
}
