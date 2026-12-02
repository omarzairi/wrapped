package com.wrapped.debug;

import com.badlogic.gdx.Input;

import java.util.Map;

/**
 * The presenters' hotkeys, so a fight can be shown without being good at the game: F1 toggles invincibility, F2 fills
 * the sun meter for the Akh form, F3 heals to full, and F5 to F8 jump straight into the boss room of Sobek, Seth,
 * Anubis and Apep, wearing every relic the run has won. Never active in autoplays.
 */
public final class DemoKeys {
    public enum Action { INVINCIBLE, FILL_SUN, HEAL, JUMP }

    /** Where a jump key leads: a region and its god's room. */
    public record Jump(String region, String room) {
    }

    private static final Map<Integer, Action> ACTIONS = Map.of(Input.Keys.F1, Action.INVINCIBLE, Input.Keys.F2, Action.FILL_SUN,
            Input.Keys.F3, Action.HEAL, Input.Keys.F5, Action.JUMP, Input.Keys.F6, Action.JUMP, Input.Keys.F7, Action.JUMP,
            Input.Keys.F8, Action.JUMP);
    private static final Map<Integer, Jump> JUMPS = Map.of(Input.Keys.F5, new Jump("sobek", "sobek/sobeks_throne"),
            Input.Keys.F6, new Jump("seth", "seth/seths_storm"), Input.Keys.F7, new Jump("anubis", "anubis/anubis_judgment"),
            Input.Keys.F8, new Jump("apep", "apep/apeps_coils"));

    private DemoKeys() {
    }

    /** What the key does, or null for a key that is not a demo key. */
    public static Action action(int key) {
        return ACTIONS.get(key);
    }

    /** Where a jump key leads, or null. */
    public static Jump jump(int key) {
        return JUMPS.get(key);
    }

    /** Every demo key. */
    public static Iterable<Integer> keys() {
        return ACTIONS.keySet();
    }

    /** The reminder shown while demo mode is on. */
    public static String hint() {
        return "DEMO  ·  F1 INVINCIBLE   F2 FULL SUN   F3 HEAL   F5-F8 SOBEK, SETH, ANUBIS, APEP";
    }
}
