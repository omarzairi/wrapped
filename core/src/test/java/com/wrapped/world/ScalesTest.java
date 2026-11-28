package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Scales of Ma'at: two pans on one beam; the pan the prince stands on sinks and lifts the other. */
class ScalesTest {
    private static final float DT = 1 / 60f, REST = 240, TRAVEL = 160;
    static final String ROOM = RoomCatalogTest.ROOM_B.replace("\"entries\":",
            "\"scales\": [{\"left\": [300, 240, 200], \"right\": [800, 240, 200], \"travel\": 160}], \"entries\":");
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
    private World world;

    @BeforeEach
    void hallOfScales() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
        world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, ROOM), new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        world.start("test/b", "west");
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    private void step(HeroInput in) {
        world.update(DT);
        hero.update(in, DT);
        world.stage().update(DT, hero);
    }

    private void idle(float seconds) {
        for (float t = 0; t < seconds; t += DT) step(new HeroInput());
    }

    private Platform pan(int side) {
        Scales scales = world.stage().scales().get(0);
        return side < 0 ? scales.left() : scales.right();
    }

    private void standOnLeftPan() {
        hero.enterRoom(world.stage().arena(), 400, REST);
        idle(0.1f);
    }

    @Test
    void readsScalesFromTheRoom() {
        assertEquals(List.of(new ScalesDef(300, 240, 200, 800, 240, 200, 160)), RoomLoader.parse(ROOM).scales());
        assertEquals(List.of(), RoomLoader.parse(RoomCatalogTest.ROOM_B).scales(), "rooms without scales have none");
    }

    @Test
    void standingOnAPanSinksItAndLiftsTheOther() {
        standOnLeftPan();
        idle(2);
        assertEquals(REST - TRAVEL, pan(-1).top(), 1, "his weight takes the left pan all the way down");
        assertEquals(REST + TRAVEL, pan(1).top(), 1, "and lifts the right one as far");
    }

    @Test
    void thePrinceRidesThePanDown() {
        standOnLeftPan();
        idle(2);
        assertTrue(hero.grounded(), "still standing on it");
        assertEquals(REST - TRAVEL, hero.body().y, 2, "carried down with the pan, not left floating or sunk through");
    }

    @Test
    void emptyScalesSettleLevel() {
        standOnLeftPan();
        idle(2);
        hero.enterRoom(world.stage().arena(), 1100, 40);
        idle(4);
        assertEquals(REST, pan(-1).top(), 1);
        assertEquals(REST, pan(1).top(), 1);
    }

    @Test
    void jumpingOffASinkingPanWorks() {
        standOnLeftPan();
        idle(0.5f);
        HeroInput jump = new HeroInput();
        jump.jumpPressed = true;
        jump.jumpHeld = true;
        step(jump);
        jump.jumpPressed = false;
        for (int i = 0; i < 15; i++) step(jump);
        assertTrue(!hero.grounded() && hero.body().y > pan(-1).top() + 60, "he leaps clear of the pan: " + hero.body().y);
    }
}
