package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.events.Events.WallBroken;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Secrets: a cracked wall that breaks for good, and an Ankh Shard (a Decorator) that raises max health once. */
class SecretTest {
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);

    private static RoomDef room(String wallId, String shardId) {
        return RoomLoader.parse(RoomCatalogTest.ROOM_A.replace("\"props\":",
                "\"breakables\": [{\"id\": \"" + wallId + "\", \"rect\": [600, 40, 40, 300], \"hp\": 3}],"
                        + "\"pickups\": [{\"id\": \"" + shardId + "\", \"type\": \"ankh_shard\", \"at\": [300, 40]}],"
                        + "\"props\":"));
    }

    private RoomStage stage(RoomDef def) {
        return new RoomStage(def, new SobekArenaFactory(), new RandomXS128(1), bus);
    }

    private Hero heroAt(RoomStage stage, float x) {
        Hero hero = new Hero(bus, stage.arena(), x);
        hero.enterRoom(stage.arena(), x, 40);
        return hero;
    }

    @Test
    void wallBlocksUntilBrokenThenStaysOpen() {
        RoomDef def = room("wall_a", "shard_a");
        RoomStage first = stage(def);
        assertTrue(first.arena().solidAt(620, 100), "the cracked wall is solid");
        Enemy wall = first.enemies().stream().filter(e -> e instanceof BreakableWall).findFirst().orElseThrow();
        assertEquals(0, wall.contactDamage());
        assertFalse(wall.takeHit(1, 1));
        assertFalse(wall.takeHit(1, 1));
        assertTrue(wall.takeHit(1, 1), "the third hit breaks it");
        assertFalse(first.arena().solidAt(620, 100));
        assertEquals(1, events.count(WallBroken.class));
        assertTrue(ThothRecord.getInstance().isDone("test/a#wall_a"));

        RoomStage again = stage(def);
        assertFalse(again.arena().solidAt(620, 100), "stays open on the next visit");
        assertTrue(again.enemies().stream().noneMatch(e -> e instanceof BreakableWall));
    }

    @Test
    void shardRaisesMaxHealthByOne() {
        RoomStage stage = stage(room("wall_b", "shard_b"));
        Hero hero = heroAt(stage, 300);
        stage.collectPickups(hero);
        assertEquals(6, hero.stats().maxHealth());
        assertEquals(6, hero.health(), "picking it up also fills the new ankh");
        assertEquals(new ShardGained("shard_b"), events.last(ShardGained.class));
        assertTrue(ThothRecord.getInstance().shards().contains("shard_b"));
    }

    @Test
    void shardTakenOnceAcrossVisits() {
        RoomDef def = room("wall_c", "shard_c");
        RoomStage first = stage(def);
        Hero hero = heroAt(first, 300);
        first.collectPickups(hero);
        first.collectPickups(hero);
        RoomStage again = stage(def);
        assertTrue(again.pickups().isEmpty(), "gone for good");
        hero.enterRoom(again.arena(), 300, 40);
        again.collectPickups(hero);
        assertEquals(6, hero.stats().maxHealth(), "no second +1");
        assertEquals(1, events.count(ShardGained.class));
    }

    @Test
    void shardsStackWithRelics() {
        RoomStage stage = stage(room("wall_d", "shard_d"));
        Hero hero = heroAt(stage, 300);
        hero.setStats(RelicDecorator.wrapOnce(hero.stats(), ScaleOfSobek::new, ScaleOfSobek.ID));
        stage.collectPickups(hero);
        assertEquals(6, hero.stats().maxHealth());
        assertEquals(0.25f, hero.stats().blockChance(), 1e-6);
        assertTrue(hero.stats().description().contains("Ankh Shard"));
    }

    @Test
    void farAwayPickupIsNotTaken() {
        RoomStage stage = stage(room("wall_e", "shard_e"));
        Hero hero = heroAt(stage, 900);
        stage.collectPickups(hero);
        assertEquals(1, stage.pickups().size());
        assertEquals(List.of(), events.all().stream().filter(e -> e instanceof ShardGained).toList());
    }
}
