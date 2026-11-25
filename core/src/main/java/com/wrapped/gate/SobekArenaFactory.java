package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.PriestPhaseOne;
import com.wrapped.boss.SobekPhaseOne;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.ReedLurker;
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
    private static final int PRIEST_HP = 20;
    private static final String SOBEK_EPITHET = "THE DROWNED JAW";
    private static final float PRIEST_HALF_WIDTH = 55, PRIEST_HEIGHT = 190;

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
                new Wave(List.of(minion("scarab", RIGHT_EDGE, SWARM_HEIGHT, rng),
                        minion("scarab", RIGHT_EDGE - 120, SWARM_HEIGHT + 90, rng),
                        minion("scarab", LEFT_EDGE, SWARM_HEIGHT + 40, rng))),
                new Wave(List.of(minion("hatchling", RIGHT_EDGE, floor, rng), minion("hatchling", LEFT_EDGE, floor, rng),
                        minion("scarab", RIGHT_EDGE, SWARM_HEIGHT, rng), minion("scarab", LEFT_EDGE + 60, SWARM_HEIGHT + 80, rng))),
                new Wave(List.of(minion("hatchling", RIGHT_EDGE, floor, rng), minion("hatchling", RIGHT_EDGE - 150, floor, rng),
                        minion("hatchling", LEFT_EDGE, floor, rng))));
    }

    private Supplier<Enemy> minion(String type, float x, float y, RandomXS128 rng) {
        return () -> createMinion(type, ARENA, x, y, rng);
    }

    @Override
    public Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng) {
        return switch (type) {
            case "scarab" -> new Scarab(arena, x, y, rng);
            case "hatchling" -> new CrocHatchling(arena, x, y);
            case "lurker" -> new ReedLurker(arena, x, y, rng);
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no minion '" + type + "'");
        };
    }

    @Override
    public Boss createBoss(EventBus bus, RandomXS128 rng) {
        return new Boss("SOBEK", BOSS_HP, 1700, ARENA, new SobekPhaseOne(), rng, bus).titled(SOBEK_EPITHET);
    }

    /** The Drowned Priest: Sobek's servant in the sanctum before his throne, a man-sized crocodile with a staff. */
    @Override
    public Boss createMiniBoss(EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        Boss priest = new Boss("DROWNED PRIEST", PRIEST_HP, x, y, room, new PriestPhaseOne(), rng, bus).titled("KEEPER OF THE SANCTUM");
        priest.body().halfWidth = PRIEST_HALF_WIDTH;
        priest.body().height = PRIEST_HEIGHT;
        priest.body().moveBy(0);
        return priest;
    }

    @Override
    public Boss createRoomBoss(String type, EventBus bus, RandomXS128 rng, Arena room, float x, float y) {
        return switch (type) {
            case "sobek" -> {
                Boss sobek = new Boss("SOBEK", BOSS_HP, x, y, room, new SobekPhaseOne(), rng, bus).titled(SOBEK_EPITHET);
                sobek.beginEntrance(x);
                yield sobek;
            }
            case "priest" -> createMiniBoss(bus, rng, room, x, y);
            default -> throw new IllegalArgumentException("gate " + gateName() + " has no boss '" + type + "'");
        };
    }

    @Override
    public String bossType() {
        return "sobek";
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
        return new ArenaTheme("arena/test_tomb.png", 0.75f, 0.95f, 0.95f, true, "boss/sobek.rig.json", SOBEK_EPITHET);
    }
}
