package com.wrapped.input;

import com.badlogic.gdx.Input;
import com.wrapped.input.Controls.Action;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two sets of controls live at once: the mouse and the keys around ZQSD (the sword on the left click, abilities under
 * the left hand like Valorant's), and keyboard-only play with the sword and abilities on keys too. Key codes name
 * physical keys by their QWERTY letters, so W/A sit under an AZERTY keyboard's Z/Q.
 */
class ControlsTest {
    private static boolean has(int[] all, int code) {
        for (int c : all) if (c == code) return true;
        return false;
    }

    @Test
    void theSwordIsOnTheLeftClickAndOnAKey() {
        assertTrue(has(Controls.buttons(Action.SLASH), Input.Buttons.LEFT), "left click swings the sword");
        assertTrue(has(Controls.keys(Action.SLASH), Input.Keys.J), "and a key still does, for keyboard-only play");
    }

    @Test
    void abilitiesSitUnderTheLeftHandAroundZqsd() {
        assertTrue(has(Controls.keys(Action.LEFT), Input.Keys.A), "Q on AZERTY");
        assertTrue(has(Controls.keys(Action.RIGHT), Input.Keys.D));
        assertTrue(has(Controls.keys(Action.DOWN), Input.Keys.S));
        assertTrue(has(Controls.keys(Action.JUMP), Input.Keys.SPACE));
        assertTrue(has(Controls.keys(Action.JUMP), Input.Keys.W), "Z on AZERTY");
        assertTrue(has(Controls.keys(Action.DASH), Input.Keys.SHIFT_LEFT));
        assertTrue(has(Controls.keys(Action.SPELL), Input.Keys.E), "the scarab bolt on E, like a signature ability");
        assertTrue(has(Controls.keys(Action.ULT), Input.Keys.X), "the Akh form on X, like an ultimate");
        assertTrue(has(Controls.keys(Action.INTERACT), Input.Keys.F), "rest at a shrine on F");
    }

    @Test
    void everyActionHasAKeySoTheGameIsPlayableWithoutAMouse() {
        for (Action a : Action.values()) assertTrue(Controls.keys(a).length > 0, a + " has no key");
        assertTrue(has(Controls.keys(Action.SPELL), Input.Keys.L) && has(Controls.keys(Action.ULT), Input.Keys.I)
                && has(Controls.keys(Action.DASH), Input.Keys.K), "the old right-hand keys still work");
    }

    @Test
    void noKeyOrButtonDoesTwoThings() {
        Map<Integer, Action> keys = new HashMap<>(), buttons = new HashMap<>();
        for (Action a : Action.values()) {
            for (int k : Controls.keys(a)) {
                Action before = keys.put(k, a);
                assertTrue(before == null, Input.Keys.toString(k) + " is bound to both " + before + " and " + a);
            }
            for (int b : Controls.buttons(a)) {
                Action before = buttons.put(b, a);
                assertTrue(before == null, "mouse button " + b + " is bound to both " + before + " and " + a);
            }
        }
    }

    @Test
    void theHintNamesTheKeysAsAnAzertyKeyboardShowsThem() {
        String hint = Controls.hint();
        for (String part : new String[]{"ZQSD", "WASD", "CLICK", "E BOLT", "X", "SHIFT", "F REST"}) {
            assertTrue(hint.contains(part), "the hint shows " + part + ": " + hint);
        }
    }
}
