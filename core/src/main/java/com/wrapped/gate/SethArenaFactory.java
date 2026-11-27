package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.SethPhaseOne;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.JackalBeast;
import com.wrapped.enemy.SandWraith;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.FeatherOfChaos;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The second region: Seth's red desert, jackal-beasts and sand wraiths, and the Feather of Chaos. */
public final class SethArenaFactory implements ArenaFactory {
    private static final Arena ARENA = new Arena(2400, 110, 80, 700,
            List.of(new Platform(600, 850, 290), new Platform(1550, 1800, 290)));
    private static final float LEFT_EDGE = 200, RIGHT_EDGE = 2200, WRAITH_HEIGHT = 380;
    static final String SETH_EPITHET = "LORD OF THE RED STORM";
    /** Sized for the prince with his full kit: tougher than Sobek, the second god. */
    public static final int BOSS_HP = 70;
    private static final float HALF_WIDTH = 75, HEIGHT = 270;

    @Override
    public String gateName() {
        return "SETH";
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
                new Wave(List.of(minion("jackal", RIGHT_EDGE, floor, rng), minion("jackal", LEFT_EDGE, floor, rng))),
                new Wave(List.of(minion("wraith", RIGHT_EDGE - 100, WRAITH_HEIGHT, rng), minion("wraith", LEFT_EDGE + 100, WRAITH_HEIGHT, rng),
                        minion("jackal", RIGHT_EDGE, floor, rng))));
    }

    private Supplier<Enemy> minion(String type, float x, float y, RandomXS128 rng) {
        return () -> createMinion(type, ARENA, x, y, rng);
    }

    @Override
    public Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng) {
        return switch (type) {
            case "jackal" -> new JackalBeast(arena, x, y);
            case "wraith" -> new SandWraith(arena, x, y, rng);
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no minion '" + type + "'");
        };
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return createRoomBoss(bossType(), bus, rng, ARENA, 1700, ARENA.floorY());
    }

    @Override
    public Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        return null;
    }

    @Override
    public Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        if (!"seth".equals(type)) throw new IllegalArgumentException("gate " + gateName() + " has no boss '" + type + "'");
        Boss seth = new Boss("SETH", BOSS_HP, x, y, room, new SethPhaseOne(), rng, bus).titled(SETH_EPITHET);
        seth.body().halfWidth = HALF_WIDTH;
        seth.body().height = HEIGHT;
        seth.body().moveBy(0);
        return seth;
    }

    @Override
    public String bossType() {
        return "seth";
    }

    @Override
    public Function<HeroStats, RelicDecorator> relic() {
        return FeatherOfChaos::new;
    }

    @Override
    public String relicId() {
        return FeatherOfChaos.ID;
    }

    @Override
    public ArenaTheme theme() {
        return new ArenaTheme("world/seth/bg_storm_hall.png", 1, 1, 1, false, null, SETH_EPITHET);
    }
}
