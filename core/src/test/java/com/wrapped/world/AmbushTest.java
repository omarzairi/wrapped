package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AmbushCleared;
import com.wrapped.events.Events.AmbushStarted;
import com.wrapped.events.Events.WaveStarted;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Hall of Offerings: step in, the doors slam, waves come; clear them and the doors open for good. */
class AmbushTest {
    private static final float DT = 1 / 60f;
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);

    private static RoomDef room(String id) {
        return RoomLoader.parse(RoomCatalogTest.ROOM_A.replace("\"id\": \"test/a\"", "\"id\": \"" + id + "\"")
                .replace("\"spawns\": [{\"type\": \"scarab\", \"at\": [900, 300]}, {\"type\": \"scarab\", \"at\": [1000, 350]}],",
                        "\"ambush\": {\"trigger\": [500, 40, 100, 300], \"doors\": [[700, 40, 40, 300]],"
                                + " \"waves\": [[{\"type\": \"scarab\", \"at\": [900, 300]}], [{\"type\": \"hatchling\", \"at\": [1000, 40]}]]},"));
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
    void steppingInLocksDoorsAndRunsWaves() {
        RoomStage stage = stage(room("ambush/one"));
        Hero hero = heroAt(stage, 300);
        stage.update(DT, hero);
        assertFalse(stage.arena().solidAt(720, 100), "doors open before the trap springs");
        hero.enterRoom(stage.arena(), 550, 40);
        stage.update(DT, hero);
        assertTrue(stage.arena().solidAt(720, 100), "the doors slam shut");
        assertEquals(1, events.count(AmbushStarted.class));
        assertEquals(1, events.count(WaveStarted.class));
        assertEquals(1, stage.enemies().size(), "the first wave arrived");
    }

    @Test
    void clearingOpensDoorsForGood() {
        RoomDef def = room("ambush/two");
        RoomStage stage = stage(def);
        Hero hero = heroAt(stage, 550);
        for (int i = 0; i < 600 && events.count(AmbushCleared.class) == 0; i++) {
            for (Enemy e : List.copyOf(stage.enemies())) e.takeHit(9, 1);
            stage.update(DT, hero);
        }
        assertEquals(1, events.count(AmbushCleared.class));
        assertEquals(2, events.count(WaveStarted.class));
        assertFalse(stage.arena().solidAt(720, 100), "doors open again");
        assertTrue(ThothRecord.getInstance().isDone("ambush/two#ambush"));
        RoomStage again = stage(def);
        Hero back = heroAt(again, 550);
        again.update(DT, back);
        assertFalse(again.arena().solidAt(720, 100), "a cleared hall never locks again");
    }

    @Test
    void deathMidAmbushReopensAndResets() {
        RoomDef def = room("ambush/three");
        RoomStage stage = stage(def);
        Hero hero = heroAt(stage, 550);
        stage.update(DT, hero);
        assertTrue(stage.arena().solidAt(720, 100));
        RoomStage afterDeath = stage(def);
        assertFalse(afterDeath.arena().solidAt(720, 100), "the next visit starts with the doors open");
        assertFalse(ThothRecord.getInstance().isDone("ambush/three#ambush"));
        Hero again = heroAt(afterDeath, 550);
        afterDeath.update(DT, again);
        assertTrue(afterDeath.arena().solidAt(720, 100), "and the trap springs fresh");
    }
}
