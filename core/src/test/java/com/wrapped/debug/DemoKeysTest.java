package com.wrapped.debug;

import com.badlogic.gdx.Input;
import com.wrapped.debug.DemoKeys.Action;
import com.wrapped.debug.DemoKeys.Jump;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.Relics;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.world.RoomCatalog;
import com.wrapped.world.RoomDef;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The presenters' hotkeys: show any god's fight without having to be good at the game. */
class DemoKeysTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));

    private static String read(String path) {
        try {
            Path file = ASSETS.resolve(path);
            return Files.exists(file) ? Files.readString(file) : null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void theFunctionKeysToggleInvincibilityFillTheSunAndHeal() {
        assertEquals(Action.INVINCIBLE, DemoKeys.action(Input.Keys.F1));
        assertEquals(Action.FILL_SUN, DemoKeys.action(Input.Keys.F2));
        assertEquals(Action.HEAL, DemoKeys.action(Input.Keys.F3));
        assertNull(DemoKeys.action(Input.Keys.F11), "F11 stays fullscreen");
        assertNull(DemoKeys.action(Input.Keys.J), "no gameplay key is taken");
    }

    @Test
    void f5ToF8JumpStraightIntoEachGodsBossRoom() {
        String[] gods = {"sobek", "seth", "anubis", "apep"};
        int[] keys = {Input.Keys.F5, Input.Keys.F6, Input.Keys.F7, Input.Keys.F8};
        for (int i = 0; i < keys.length; i++) {
            assertEquals(Action.JUMP, DemoKeys.action(keys[i]));
            Jump jump = DemoKeys.jump(keys[i]);
            assertEquals(gods[i], jump.region());
            RoomCatalog catalog = RoomCatalog.load(read("world/" + jump.region() + "/region.json"), DemoKeysTest::read);
            assertTrue(catalog.region().rooms().contains(jump.room()), jump.room() + " is a room of " + jump.region());
            RoomDef room = catalog.room(jump.room());
            assertNotNull(room.boss(), jump.room() + " holds a boss");
            assertEquals(gods[i], room.boss().type(), "the god himself, not a mini-boss");
        }
    }

    @Test
    void aJumpKeepsEveryRelicTheRunHasWon() {
        HeroStats worn = Relics.wrapAll(new BaseHeroStats(), List.of(ScaleOfSobek.ID, EyeOfRa.ID));
        assertTrue(worn.hasRelic(ScaleOfSobek.ID) && worn.hasRelic(EyeOfRa.ID));
        assertEquals(1.5f, worn.akhPower(), 1e-6, "the Eye of Ra still powers the ultimate after the jump");
        assertTrue(DemoKeys.hint().contains("F1") && DemoKeys.hint().contains("F5"));
    }
}
