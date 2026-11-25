package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossRoomCleared;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rooms with a boss: the doors shut on the fight, open when he falls, and a beaten boss stays beaten. */
class BossRoomTest {
    private static final float DT = 1 / 60f;
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);

    @BeforeEach
    void blankRecord() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
        ThothRecord.getInstance().listenTo(bus);
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    /** ROOM_A with its scarabs swapped for a boss of the given type behind two doors. */
    static String bossRoom(String id, String type) {
        return RoomCatalogTest.ROOM_A.replace("\"id\": \"test/a\"", "\"id\": \"" + id + "\"")
                .replace("\"spawns\": [{\"type\": \"scarab\", \"at\": [900, 300]}, {\"type\": \"scarab\", \"at\": [1000, 350]}],",
                        "\"boss\": {\"type\": \"" + type + "\", \"at\": [900, 40], \"doors\": [[100, 40, 40, 640], [1100, 40, 40, 640]]},");
    }

    private RoomStage stage(String id, String type) {
        return new RoomStage(RoomLoader.parse(bossRoom(id, type)), new SobekArenaFactory(), new RandomXS128(1), bus);
    }

    private Hero heroIn(RoomStage stage) {
        Hero hero = new Hero(bus, stage.arena(), 640);
        hero.enterRoom(stage.arena(), 640, 40);
        return hero;
    }

    private static Boss bossOf(RoomStage stage) {
        return stage.bossFight().boss();
    }

    @Test
    void readsTheBossBlock() {
        BossDef boss = RoomLoader.parse(bossRoom("boss/read", "priest")).boss();
        assertEquals("priest", boss.type());
        assertEquals(900, boss.x());
        assertEquals(40, boss.y());
        assertEquals(List.of(new Solid(100, 40, 40, 640), new Solid(1100, 40, 40, 640)), boss.doors());
        assertNull(RoomLoader.parse(RoomCatalogTest.ROOM_A).boss());
    }

    @Test
    void aBossDoorShuttingOnAnEntryIsRejected() {
        String shut = bossRoom("test/a", "priest").replace("[[100, 40, 40, 640], [1100, 40, 40, 640]]", "[[620, 40, 40, 640]]");
        List<String> problems = RoomCatalogTest.catalog(shut, RoomCatalogTest.ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("entry 'start' is inside a boss door")), problems.toString());
    }

    @Test
    void anEntryShutOutOfTheFightIsRejected() {
        String outside = bossRoom("test/a", "priest").replace("[[100, 40, 40, 640], [1100, 40, 40, 640]]", "[[700, 40, 40, 640]]");
        List<String> problems = RoomCatalogTest.catalog(outside, RoomCatalogTest.ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("entry 'start' is shut out of the boss fight")), problems.toString());
    }

    @Test
    void aBossTheRegionCannotMakeIsRejected() {
        RoomCatalog catalog = RoomCatalogTest.catalog(bossRoom("test/a", "anubis"), RoomCatalogTest.ROOM_B);
        IllegalStateException e = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> catalog.requireValid(new SobekArenaFactory()));
        assertTrue(e.getMessage().contains("anubis"), e.getMessage());
    }

    @Test
    void bossRoomLocksUntilBossDies() {
        RoomStage stage = stage("boss/one", "priest");
        Hero hero = heroIn(stage);
        assertNotNull(stage.bossFight());
        Boss priest = bossOf(stage);
        assertTrue(stage.enemies().contains(priest), "he fights like any enemy");
        assertEquals(40, priest.y(), 1e-3, "standing on the room's floor");
        assertTrue(stage.arena().solidAt(1120, 300), "the doors shut on the fight");
        assertTrue(stage.arena().solidAt(120, 300));
        assertEquals(1, events.count(BossAppeared.class));
        stage.update(DT, hero);
        assertTrue(stage.arena().solidAt(1120, 300), "still shut while he lives");

        priest.takeHit(priest.maxHp(), 1);
        stage.update(DT, hero);
        assertFalse(stage.arena().solidAt(1120, 300), "his death opens them");
        assertFalse(stage.arena().solidAt(120, 300));
        assertTrue(ThothRecord.getInstance().isDone("boss/one#boss"));
        assertEquals(1, events.count(BossRoomCleared.class));
        assertEquals(0, events.count(GateCleared.class), "the priest guards no relic");
        assertTrue(stage.bossFight().over());
    }

    @Test
    void theBossStaysBetweenItsDoors() {
        Boss priest = bossOf(stage("boss/bounds", "priest"));
        float half = priest.body().halfWidth;
        priest.body().moveBy(5000);
        assertEquals(1100 - half, priest.x(), 1e-3, "a lunge cannot carry him through the east door");
        priest.body().moveBy(-5000);
        assertEquals(140 + half, priest.x(), 1e-3, "nor through the west one");
        String oneDoor = bossRoom("boss/bounds2", "sobek").replace("[[100, 40, 40, 640], [1100, 40, 40, 640]]", "[[100, 40, 40, 640]]");
        Boss sobek = new RoomStage(RoomLoader.parse(oneDoor), new SobekArenaFactory(), new RandomXS128(1), bus).bossFight().boss();
        sobek.body().moveBy(5000);
        assertEquals(1280 - sobek.body().halfWidth, sobek.x(), 1e-3, "with no door that way, the room's edge holds him");
    }

    @Test
    void beatenBossStaysBeaten() {
        RoomStage first = stage("boss/two", "priest");
        Hero hero = heroIn(first);
        bossOf(first).takeHit(99, 1);
        first.update(DT, hero);
        RoomStage again = stage("boss/two", "priest");
        assertNull(again.bossFight(), "no boss on the next visit");
        assertTrue(again.enemies().stream().noneMatch(e -> e instanceof Boss));
        assertFalse(again.arena().solidAt(1120, 300), "and the doors stay open");
    }

    @Test
    void summonsBecomeMinionsOfTheRegion() {
        RoomStage stage = stage("boss/three", "priest");
        Hero hero = heroIn(stage);
        for (int i = 0; i < 10; i++) bossOf(stage).body().summon("hatchling", 700 + 20 * i, 40);
        stage.update(DT, hero);
        long called = stage.enemies().stream().filter(e -> e instanceof CrocHatchling).count();
        assertEquals(BossFight.MAX_SUMMONED, called, "summoned hatchlings are capped so the room never floods");
    }

    @Test
    void relicOnce() {
        RoomStage throne = stage("boss/throne", "sobek");
        Hero hero = heroIn(throne);
        Boss sobek = bossOf(throne);
        assertEquals("SOBEK", sobek.name());
        assertTrue(sobek.body().submerged, "he rises out of the water to meet the prince");
        for (int i = 0; i < 90; i++) sobek.update(DT);
        sobek.takeHit(sobek.maxHp(), 1);
        for (int i = 0; i < 10; i++) throne.update(DT, hero);
        assertTrue(ThothRecord.getInstance().relics().contains(ScaleOfSobek.ID));
        assertTrue(hero.stats().description().contains("Scale of Sobek"), hero.stats().description());
        assertEquals(1, events.count(GateCleared.class));
        assertEquals(1, events.count(RelicGained.class));

        RoomStage other = stage("boss/throne2", "sobek");
        hero.enterRoom(other.arena(), 640, 40);
        for (int i = 0; i < 90; i++) bossOf(other).update(DT);
        bossOf(other).takeHit(999, 1);
        other.update(DT, hero);
        assertEquals(1, events.count(RelicGained.class), "a prince who wears the relic is not given it twice");
    }

    @Test
    void deathInBossRoomRespawnsAtShrineWithFreshBoss() {
        Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        String shrineRoom = RoomCatalogTest.ROOM_A.replace("\"props\":", "\"shrine\": {\"at\": [640, 40], \"entry\": \"start\"}, \"props\":");
        String bossRoom = RoomCatalogTest.ROOM_B.replace("\"entries\":",
                "\"boss\": {\"type\": \"priest\", \"at\": [900, 40], \"doors\": [[60, 40, 40, 640]]}, \"entries\":");
        World world = new World(RoomCatalogTest.catalog(shrineRoom, bossRoom), new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        ThothRecord.getInstance().setRestPoint("test/a", "start");
        world.start("test/b", "west");
        Boss priest = world.stage().bossFight().boss();
        priest.takeHit(7, 1);
        world.respawnHero();
        for (int i = 0; i < 60 && world.stage().def().id().equals("test/b"); i++) {
            world.update(DT);
            hero.update(new HeroInput(), world.frozen() ? 0 : DT);
        }
        assertEquals("test/a", world.stage().def().id(), "back at the shrine");
        world.start("test/b", "west");
        Boss fresh = world.stage().bossFight().boss();
        assertEquals(fresh.maxHp(), fresh.hp(), "the boss is whole again");
        assertTrue(world.stage().arena().solidAt(80, 300), "and the door shuts behind him on the new fight");
        for (Enemy e : world.stage().enemies()) assertTrue(e.isAlive());
    }
}
