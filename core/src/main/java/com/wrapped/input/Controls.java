package com.wrapped.input;

import com.badlogic.gdx.Input;

import java.util.EnumMap;
import java.util.Map;

/**
 * Which keys and mouse buttons do what. Two sets of controls are live at once, so nobody has to pick one:
 * <ul>
 *   <li>mouse and left hand, laid out like Valorant on an AZERTY keyboard: ZQSD to move and climb, Space to jump, the
 *   left click swings the sword, Shift (or the right click, or C) dashes, E throws the scarab bolt, X wakes the Akh
 *   form, F rests at a shrine;</li>
 *   <li>keyboard only: the same movement under the left hand (or the arrows), with the sword on J, the dash on K, the
 *   bolt on L and the Akh form on I under the right hand.</li>
 * </ul>
 * Key codes name physical keys by their QWERTY letters (GLFW reads keys by position), so Keys.W and Keys.A are the keys
 * an AZERTY keyboard labels Z and Q.
 */
public final class Controls {
    /** Everything the prince can be told to do. */
    public enum Action { LEFT, RIGHT, DOWN, JUMP, SLASH, DASH, SPELL, ULT, INTERACT }

    private static final int[] NONE = {};
    private static final Map<Action, int[]> KEYS = new EnumMap<>(Action.class), BUTTONS = new EnumMap<>(Action.class);

    static {
        KEYS.put(Action.LEFT, new int[]{Input.Keys.A, Input.Keys.LEFT});
        KEYS.put(Action.RIGHT, new int[]{Input.Keys.D, Input.Keys.RIGHT});
        KEYS.put(Action.DOWN, new int[]{Input.Keys.S, Input.Keys.DOWN});
        KEYS.put(Action.JUMP, new int[]{Input.Keys.SPACE, Input.Keys.W, Input.Keys.UP});
        KEYS.put(Action.SLASH, new int[]{Input.Keys.J});
        KEYS.put(Action.DASH, new int[]{Input.Keys.SHIFT_LEFT, Input.Keys.C, Input.Keys.K});
        KEYS.put(Action.SPELL, new int[]{Input.Keys.E, Input.Keys.L});
        KEYS.put(Action.ULT, new int[]{Input.Keys.X, Input.Keys.I});
        KEYS.put(Action.INTERACT, new int[]{Input.Keys.F, Input.Keys.ENTER});
        BUTTONS.put(Action.SLASH, new int[]{Input.Buttons.LEFT});
        BUTTONS.put(Action.DASH, new int[]{Input.Buttons.RIGHT});
    }

    private Controls() {
    }

    public static int[] keys(Action action) {
        return KEYS.getOrDefault(action, NONE).clone();
    }

    public static int[] buttons(Action action) {
        return BUTTONS.getOrDefault(action, NONE).clone();
    }

    /** The one-line reminder of the controls shown at the bottom of the screen; movement is named for AZERTY and QWERTY. */
    public static String hint() {
        return "ZQSD/WASD MOVE   SPACE JUMP   CLICK/J SWORD   S+SWORD POGO   SHIFT/K DASH   E BOLT   X ULT   F REST";
    }
}
