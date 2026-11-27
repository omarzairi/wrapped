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

/** Sandstorm wind: a zone of a room that pushes the prince while he stands in it, and that a dash cuts through. */
class WindTest {
    private static final float DT = 1 / 60f, FLOOR = 40, PUSH = 260;
    static final String ROOM = RoomCatalogTest.ROOM_B.replace("\"entries\":",
            "\"wind\": [{\"zone\": [300, 40, 600, 300], \"push\": " + (int) PUSH + "}], \"entries\":");
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
    private World world;

    @BeforeEach
    void windyRoom() {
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
    }

    private void standAt(float x) {
        hero.enterRoom(world.stage().arena(), x, FLOOR);
        for (int i = 0; i < 30; i++) step(new HeroInput());
        hero.enterRoom(world.stage().arena(), x, FLOOR);
    }

    @Test
    void readsWindZones() {
        assertEquals(List.of(new WindDef(300, 40, 600, 300, PUSH)), RoomLoader.parse(ROOM).wind());
        assertEquals(List.of(), RoomLoader.parse(RoomCatalogTest.ROOM_B).wind(), "rooms without wind have none");
    }

    @Test
    void windPushesThePrince() {
        standAt(400);
        for (int i = 0; i < 60; i++) step(new HeroInput());
        assertEquals(400 + PUSH, hero.body().x, 15, "a second standing in the storm carries him about 260 px");
    }

    @Test
    void windOnlyBlowsInsideItsZone() {
        standAt(1050);
        for (int i = 0; i < 60; i++) step(new HeroInput());
        assertEquals(1050, hero.body().x, 1, "outside the zone the air is still");
    }

    /** Dashes left from x and returns how far the dash itself carried him (negative: leftward). */
    private float dashLeftFrom(float x) {
        standAt(x);
        HeroInput left = new HeroInput();
        left.left = true;
        for (int i = 0; i < 3; i++) step(left);
        HeroInput dash = new HeroInput();
        dash.dashPressed = true;
        float start = hero.body().x, last = start;
        step(dash);
        while (hero.state().id().equals("SHEUT")) {
            last = hero.body().x;
            step(new HeroInput());
        }
        return last - start;
    }

    @Test
    void dashCutsThroughWind() {
        float calm = dashLeftFrom(1180);
        float headwind = dashLeftFrom(860);
        assertEquals(calm, headwind, 2, "a dash into the storm goes as far as one in still air");
    }
}
