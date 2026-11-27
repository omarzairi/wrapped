package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.GhostSoul;
import com.wrapped.enemy.Ushabti;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.FeatherOfMaat;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The third region: Anubis's Hall of Judgment, ghost souls and ushabti soldiers, Ammit the Devourer, and the Feather of Ma'at. */
public final class AnubisArenaFactory implements ArenaFactory {
    private static final Arena ARENA = new Arena(2400, 110, 80, 700,
            List.of(new Platform(620, 870, 300), new Platform(1530, 1780, 300)));
    private static final float LEFT_EDGE = 200, RIGHT_EDGE = 2200, SOUL_HEIGHT = 420;
    static final String ANUBIS_EPITHET = "WEIGHER OF HEARTS";

    @Override
    public String gateName() {
        return "ANUBIS";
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
                new Wave(List.of(minion("soul", RIGHT_EDGE, SOUL_HEIGHT, rng), minion("soul", LEFT_EDGE, SOUL_HEIGHT, rng))),
                new Wave(List.of(minion("ushabti", RIGHT_EDGE, floor, rng), minion("ushabti", LEFT_EDGE, floor, rng),
                        minion("soul", RIGHT_EDGE - 200, SOUL_HEIGHT + 60, rng))));
    }

    private Supplier<Enemy> minion(String type, float x, float y, RandomXS128 rng) {
        return () -> createMinion(type, ARENA, x, y, rng);
    }

    @Override
    public Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng) {
        return switch (type) {
            case "soul" -> new GhostSoul(arena, x, y, rng);
            case "ushabti" -> new Ushabti(arena, x, y, -1);
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no minion '" + type + "'");
        };
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return createRoomBoss(bossType(), bus, rng, ARENA, 1700, ARENA.floorY());
    }

    @Override
    public Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        return createRoomBoss("ammit", bus, rng, room, x, y);
    }

    @Override
    public Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        throw new IllegalArgumentException("gate " + gateName() + " has no boss '" + type + "'");
    }

    @Override
    public String bossType() {
        return "anubis";
    }

    @Override
    public Function<HeroStats, RelicDecorator> relic() {
        return FeatherOfMaat::new;
    }

    @Override
    public String relicId() {
        return FeatherOfMaat.ID;
    }

    @Override
    public ArenaTheme theme() {
        return new ArenaTheme("ui/temple_hall.png", 1, 1, 1, false, null, ANUBIS_EPITHET);
    }
}
