package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.hero.HeroTuning;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Floating ruins over the void: a fall brings the prince back to the last fixed ground he stood on, an ankh down; Ra's barque carries him. */
class VoidTest {
    private static final float DT = 1 / 60f, LEDGE_END = 500, FAR_SHORE = 1200, DECK = 300;
    /** Ground on both sides of a floorless gap (500 to 1200), and a barque gliding over it between x 560 and 900. */
    static final String ROOM = """
            { "id": "test/b", "size": [2000, 720],
              "solids": [[0, 0, 500, 40], [1200, 0, 800, 40], [0, 680, 2000, 40], [1960, 0, 40, 720], [0, 300, 40, 420]],
              "barques": [{"from": [560, 300], "to": [900, 300], "width": 220, "speed": 120, "pause": 0.5}],
              "exits": [{"id": "west", "zone": [-100, 40, 144, 260], "to": "test/a", "entry": "east"}],
              "entries": {"west": {"at": [130, 40], "boostVy": 0}} }
            """;
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
    private World world;

    @BeforeEach
    void ruinsOverTheVoid() {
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
        float dt = world.frozen() ? 0 : DT;
        hero.update(in, dt);
        world.stage().update(dt, hero);
    }

    private void hold(HeroInput in, float seconds) {
        for (float t = 0; t < seconds; t += DT) step(in);
    }

    private static HeroInput right() {
        HeroInput in = new HeroInput();
        in.right = true;
        return in;
    }

    private Platform deck() {
        return world.stage().barques().get(0).platform();
    }

    private void standOnTheBarque() {
        hero.enterRoom(world.stage().arena(), deck().left() + 60, DECK);
        hold(new HeroInput(), 0.1f);
        assertTrue(hero.grounded(), "standing on the deck");
    }

    @Test
    void readsBarquesFromTheRoom() {
        assertEquals(List.of(new BarqueDef(560, 300, 900, 300, 220, 120, 0.5f)), RoomLoader.parse(ROOM).barques());
        assertEquals(List.of(), RoomLoader.parse(RoomCatalogTest.ROOM_B).barques(), "rooms without barques have none");
    }

    @Test
    void fallingIntoTheVoidReturnsHimToSafeGroundOneAnkhDown() {
        int full = hero.health();
        hold(right(), 1.1f);
        hold(new HeroInput(), 3);
        assertFalse(hero.isDead());
        assertEquals(full - 1, hero.health(), "the void takes one ankh");
        assertTrue(hero.grounded(), "back on solid ground");
        assertEquals(40, hero.body().y, 1);
        assertTrue(hero.body().x <= LEDGE_END - 30, "on the ledge he walked off, a step in from its edge: " + hero.body().x);
    }

    @Test
    void aFallWithOneAnkhLeftKills() {
        hero.hurt(hero.health() - 1, 0);
        hold(new HeroInput(), HeroTuning.INVULNERABLE_AFTER_HURT + 0.2f);
        hold(right(), 4);
        assertTrue(hero.isDead(), "the last ankh is lost to the void");
    }

    @Test
    void theBarqueCarriesThePrince() {
        standOnTheBarque();
        float startX = hero.body().x, startLeft = deck().left();
        hold(new HeroInput(), 1.5f);
        assertTrue(hero.grounded(), "still aboard");
        assertEquals(DECK, hero.body().y, 1);
        assertTrue(deck().left() > startLeft + 60, "the barque glided on: " + deck().left());
        assertEquals(deck().left() - startLeft, hero.body().x - startX, 2, "and carried him with it");
    }

    @Test
    void theBarqueGlidesToItsEndPausesAndComesBack() {
        float farthest = 0;
        for (float t = 0; t < 4; t += DT) {
            step(new HeroInput());
            farthest = Math.max(farthest, deck().left());
        }
        assertEquals(900, farthest, 1, "it reaches its far end");
        assertTrue(deck().left() < 900, "and turns back: " + deck().left());
        hold(new HeroInput(), 4);
        assertTrue(deck().left() < 700, "back toward where it came from: " + deck().left());
    }

    @Test
    void jumpingOffTheBarqueWorks() {
        standOnTheBarque();
        HeroInput jump = new HeroInput();
        jump.jumpPressed = true;
        jump.jumpHeld = true;
        step(jump);
        hold(new HeroInput(), 0.2f);
        assertTrue(hero.body().y > DECK + 40, "he leaves the deck: " + hero.body().y);
    }

    @Test
    void theSafeSpotIsNeverTheBarque() {
        standOnTheBarque();
        hold(new HeroInput(), 1.6f);
        assertTrue(deck().left() > 680, "the deck glided away from x 640");
        hero.enterRoom(world.stage().arena(), 640, 200);
        hold(new HeroInput(), 3);
        assertTrue(hero.grounded());
        assertEquals(40, hero.body().y, 1, "back on fixed ground, not on the deck at 300");
        float x = hero.body().x;
        assertTrue(x <= LEDGE_END - 30 || x >= FAR_SHORE + 30, "on a shore: " + x);
    }
}
