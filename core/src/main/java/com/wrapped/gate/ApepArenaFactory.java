package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.ApepPhaseOne;
import com.wrapped.boss.Boss;
import com.wrapped.boss.ScorpionPhaseOne;
import com.wrapped.enemy.ChaosSerpent;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.FallenBa;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The fourth and last region: Apep's Endless Coils, floating ruins over the void where the chaos serpent holds the
 * swallowed sun; chaos serpents and fallen Ba, Serket's corrupted scorpion, Apep himself, and the Eye of Ra.
 */
public final class ApepArenaFactory implements ArenaFactory {
    private static final Arena ARENA = new Arena(2400, 110, 80, 700,
            List.of(new Platform(560, 820, 320), new Platform(1580, 1840, 320)));
    private static final float LEFT_EDGE = 200, RIGHT_EDGE = 2200, BA_HEIGHT = 460;
    static final String APEP_EPITHET = "SWALLOWER OF THE SUN";
    /** The last god outlasts every other; Serket's scorpion, his mini-boss, is a lesser beast. */
    public static final int APEP_HP = 100, SCORPION_HP = 40;
    /** Apep rises where his room places him and at this distance to either side of it. */
    public static final float RISING_GAP = 520;
    /** Apep's body box: as wide as his neck and head reach, as tall as his head rears. */
    public static final float APEP_HALF_WIDTH = 100;
    private static final float APEP_HEIGHT = 420, SCORPION_HALF_WIDTH = 150, SCORPION_HEIGHT = 140;

    @Override
    public String gateName() {
        return "APEP";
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
                new Wave(List.of(minion("serpent", RIGHT_EDGE, floor, rng), minion("serpent", LEFT_EDGE, floor, rng))),
                new Wave(List.of(minion("ba", RIGHT_EDGE, BA_HEIGHT, rng), minion("ba", LEFT_EDGE, BA_HEIGHT, rng),
                        minion("serpent", RIGHT_EDGE - 300, floor, rng))));
    }

    private Supplier<Enemy> minion(String type, float x, float y, RandomXS128 rng) {
        return () -> createMinion(type, ARENA, x, y, rng);
    }

    @Override
    public Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng) {
        return switch (type) {
            case "serpent" -> new ChaosSerpent(arena, x, y, rng);
            case "ba" -> new FallenBa(arena, x, y, rng);
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no minion '" + type + "'");
        };
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return createRoomBoss(bossType(), bus, rng, ARENA, 1700, ARENA.floorY());
    }

    @Override
    public Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        return createRoomBoss("scorpion", bus, rng, room, x, y);
    }

    @Override
    public Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        Boss boss = switch (type) {
            case "apep" -> new Boss("APEP", APEP_HP, x, y, room, new ApepPhaseOne(room, risings(x)), rng, bus).titled(APEP_EPITHET);
            case "scorpion" -> new Boss("SERKET'S SCORPION", SCORPION_HP, x, y, room, new ScorpionPhaseOne(), rng, bus)
                    .titled("STING OF THE VOID");
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no boss '" + type + "'");
        };
        boolean apep = "apep".equals(type);
        boss.body().rooted = apep;
        boss.body().halfWidth = apep ? APEP_HALF_WIDTH : SCORPION_HALF_WIDTH;
        boss.body().height = apep ? APEP_HEIGHT : SCORPION_HEIGHT;
        boss.body().moveBy(0);
        return boss;
    }

    /** Where Apep can rise: where the room puts him and a gap to each side. */
    private static float[] risings(float x) {
        return new float[]{x - RISING_GAP, x, x + RISING_GAP};
    }

    @Override
    public String bossType() {
        return "apep";
    }

    @Override
    public Function<HeroStats, RelicDecorator> relic() {
        return EyeOfRa::new;
    }

    @Override
    public String relicId() {
        return EyeOfRa.ID;
    }

    @Override
    public ArenaTheme theme() {
        return new ArenaTheme("world/apep/bg_void.png", 1, 1, 1, false, null, APEP_EPITHET);
    }
}
