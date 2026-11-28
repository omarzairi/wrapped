package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.ChaosSerpent;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.FallenBa;
import com.wrapped.enemy.JackalBeast;
import com.wrapped.enemy.ReedLurker;
import com.wrapped.enemy.SandWraith;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.EventBus;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.hero.stats.FeatherOfChaos;
import com.wrapped.hero.stats.FeatherOfMaat;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.world.Arena;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaFactoryTest {
    private final RandomXS128 rng = new RandomXS128(5);

    private static long count(Wave wave, Class<?> type) {
        return wave.spawns().stream().map(Supplier::get).filter(type::isInstance).count();
    }

    @Test
    void sobekCreatesItsMinionsByName() {
        ArenaFactory factory = new SobekArenaFactory();
        Arena room = Arena.room(1280, 720, List.of(), List.of());
        Enemy scarab = factory.createMinion("scarab", room, 400, 300, rng);
        Enemy hatchling = factory.createMinion("hatchling", room, 600, 100, rng);
        assertTrue(scarab instanceof Scarab);
        assertTrue(hatchling instanceof CrocHatchling);
        assertEquals(600, hatchling.x(), 1e-3);
        assertEquals(100, hatchling.y(), 1e-3);
        Enemy lurker = factory.createMinion("lurker", room, 900, 78, rng);
        assertTrue(lurker instanceof ReedLurker);
        assertEquals(78, lurker.y(), 1e-3, "a lurker's spawn height is the water surface it hides under");
    }

    @Test
    void unknownMinionTypeIsRejected() {
        ArenaFactory factory = new SobekArenaFactory();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.createMinion("jackal", factory.createArena(), 0, 0, rng));
        assertTrue(e.getMessage().contains("jackal") && e.getMessage().contains("SOBEK"), e.getMessage());
    }

    @Test
    void trainingCreatesDummies() {
        ArenaFactory factory = new TrainingArenaFactory();
        assertTrue(factory.createMinion("dummy", factory.createArena(), 900, 110, rng) instanceof DummyEnemy);
    }

    @Test
    void sobekFactoryBuildsMatchingFamily() {
        ArenaFactory factory = new SobekArenaFactory();
        Arena arena = factory.createArena();
        assertEquals("SOBEK", factory.gateName());
        assertEquals(2400, arena.width(), 1e-3);
        assertEquals(110, arena.floorY(), 1e-3);
        assertEquals(2, arena.platforms().size());
        assertTrue(arena.ceilingY() <= 720, "pogo can never carry the prince off the top of the screen");

        List<Wave> waves = factory.createWaves(rng);
        assertEquals(3, waves.size());
        assertEquals(3, count(waves.get(0), Scarab.class));
        assertEquals(2, count(waves.get(1), CrocHatchling.class));
        assertEquals(2, count(waves.get(1), Scarab.class));
        assertEquals(3, count(waves.get(2), CrocHatchling.class));
        for (Wave wave : waves) {
            for (Supplier<Enemy> spawn : wave.spawns()) {
                Enemy e = spawn.get();
                assertTrue(e.x() > arena.minX() && e.x() < arena.maxX(), "spawns inside the walls");
            }
        }

        Boss boss = factory.createBoss(new EventBus(), rng);
        assertEquals("SOBEK", boss.name());
        assertEquals(SobekArenaFactory.BOSS_HP, boss.maxHp());
        assertEquals(1700, boss.x(), 1e-3);
        assertEquals("WAKING", boss.phase().id());

        HeroStats stats = factory.relic().apply(new BaseHeroStats());
        assertEquals("scale_of_sobek", factory.relicId());
        assertTrue(stats.hasRelic(factory.relicId()));
        assertTrue(factory.theme().water());
        assertTrue(factory.heroSpawnX() < boss.x());
        assertEquals("boss/sobek.rig.json", factory.theme().bossRig());
        assertEquals("THE DROWNED JAW", factory.theme().bossEpithet());
    }

    @Test
    void everyThemeNamesFilesThatExist() {
        Path assets = Path.of(System.getProperty("wrapped.assets"));
        for (ArenaFactory factory : List.of(new SobekArenaFactory(), new TrainingArenaFactory())) {
            ArenaTheme theme = factory.theme();
            assertTrue(Files.isRegularFile(assets.resolve(theme.backdrop())), theme.backdrop());
            if (theme.bossRig() != null) assertTrue(Files.isRegularFile(assets.resolve(theme.bossRig())), theme.bossRig());
        }
    }

    @Test
    void trainingFactoryHasNoBoss() {
        ArenaFactory factory = new TrainingArenaFactory();
        assertNull(factory.createBoss(new EventBus(), rng));
        assertNull(factory.relic());
        assertNull(factory.relicId());
        List<Wave> waves = factory.createWaves(rng);
        assertEquals(1, waves.size());
        assertEquals(2, count(waves.get(0), DummyEnemy.class));
        assertEquals(false, factory.theme().water());
        assertNull(factory.theme().bossRig(), "no boss, so no boss puppet to load");
    }

    @Test
    void sethFactoryMakesItsFamily() {
        ArenaFactory factory = new SethArenaFactory();
        assertEquals("SETH", factory.gateName());
        assertEquals("seth", factory.bossType());
        assertEquals(FeatherOfChaos.ID, factory.relicId());
        assertTrue(factory.relic().apply(new BaseHeroStats()).hasRelic(FeatherOfChaos.ID));
        assertEquals(false, factory.theme().water(), "a desert has no black water");
        assertEquals("LORD OF THE RED STORM", factory.theme().bossEpithet());
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve(factory.theme().backdrop())), factory.theme().backdrop());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.createMinion("scarab", factory.createArena(), 0, 0, rng));
        assertTrue(e.getMessage().contains("SETH") && e.getMessage().contains("scarab"), "Sobek's minions never come out of Seth's family: " + e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> factory.createRoomBoss("sobek", new EventBus(), rng, factory.createArena(), 900, 110));
    }

    @Test
    void sethCreatesItsMinionsByName() {
        ArenaFactory factory = new SethArenaFactory();
        Arena room = Arena.room(1280, 720, List.of(), List.of());
        Enemy jackal = factory.createMinion("jackal", room, 600, 100, rng);
        Enemy wraith = factory.createMinion("wraith", room, 800, 300, rng);
        assertTrue(jackal instanceof JackalBeast);
        assertTrue(wraith instanceof SandWraith);
        assertEquals(600, jackal.x(), 1e-3);
        assertEquals(100, jackal.y(), 1e-3);
        List<Wave> waves = factory.createWaves(rng);
        assertEquals(2, waves.size());
        assertEquals(2, count(waves.get(0), JackalBeast.class));
        assertEquals(2, count(waves.get(1), SandWraith.class));
    }

    @Test
    void anubisFactoryMakesItsFamily() {
        ArenaFactory factory = new AnubisArenaFactory();
        assertEquals("ANUBIS", factory.gateName());
        assertEquals("anubis", factory.bossType());
        assertEquals(FeatherOfMaat.ID, factory.relicId());
        assertTrue(factory.relic().apply(new BaseHeroStats()).hasRelic(FeatherOfMaat.ID));
        assertEquals(false, factory.theme().water());
        assertEquals("WEIGHER OF HEARTS", factory.theme().bossEpithet());
        assertEquals("world/anubis/bg_judgment_hall.png", factory.theme().backdrop(), "his hall is painted with its own misty scales, not the temple stand-in");
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve(factory.theme().backdrop())), factory.theme().backdrop());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.createMinion("jackal", factory.createArena(), 0, 0, rng));
        assertTrue(e.getMessage().contains("ANUBIS") && e.getMessage().contains("jackal"), "Seth's minions never come out of Anubis's family: " + e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> factory.createRoomBoss("seth", new EventBus(), rng, factory.createArena(), 900, 110));
    }

    @Test
    void apepFactoryMakesItsFamily() {
        ArenaFactory factory = new ApepArenaFactory();
        assertEquals("APEP", factory.gateName());
        assertEquals("apep", factory.bossType());
        assertEquals(EyeOfRa.ID, factory.relicId());
        assertTrue(factory.relic().apply(new BaseHeroStats()).hasRelic(EyeOfRa.ID));
        assertEquals(false, factory.theme().water());
        assertEquals("SWALLOWER OF THE SUN", factory.theme().bossEpithet());
        assertEquals("world/apep/bg_void.png", factory.theme().backdrop(), "the void is painted with his coils and the swallowed sun");
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve(factory.theme().backdrop())), factory.theme().backdrop());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> factory.createMinion("soul", factory.createArena(), 0, 0, rng));
        assertTrue(e.getMessage().contains("APEP") && e.getMessage().contains("soul"), "Anubis's minions never come out of Apep's family: " + e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> factory.createRoomBoss("anubis", new EventBus(), rng, factory.createArena(), 900, 110));
    }

    @Test
    void apepFactoryMakesItsVoidMinions() {
        ArenaFactory factory = new ApepArenaFactory();
        assertTrue(factory.createMinion("serpent", factory.createArena(), 900, 110, rng) instanceof ChaosSerpent);
        assertTrue(factory.createMinion("ba", factory.createArena(), 900, 460, rng) instanceof FallenBa);
        assertEquals(2, factory.createWaves(rng).size());
    }
}
