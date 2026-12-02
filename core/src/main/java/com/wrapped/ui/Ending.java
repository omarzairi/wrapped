package com.wrapped.ui;

import com.wrapped.record.ThothRecord;
import com.wrapped.world.BossFight;

import java.util.List;

/**
 * Where the journey ends and what the ending says: once Apep falls in his coils the sun rises over the Nile, and the
 * credits name every design pattern the game is built from and the class it lives in.
 */
public final class Ending {
    /** The room whose boss ends the journey. */
    public static final String FINAL_ROOM = "apep/apeps_coils";
    /** Ra's barque rising at dawn, with the prince watching from a dune. */
    public static final String PAINTING = "ui/ending_sunrise.png";

    private static final List<String> CREDITS = List.of(
            "WRAPPED  ·  THE SANDS OF THE DUAT",
            "A DESIGN PATTERNS PROJECT  ·  ENICAR",
            "",
            "SINGLETON  ·  ThothRecord, the one record of the run",
            "STATE  ·  the prince's forms and each god's BossPhase",
            "STRATEGY  ·  every AttackPattern a god can choose",
            "TEMPLATE METHOD  ·  TimedPattern, telegraph then strike",
            "OBSERVER  ·  the EventBus every effect listens to",
            "COMPOSITE  ·  the Skeleton of bones every puppet is made of",
            "DECORATOR  ·  each RelicDecorator wrapped onto the prince",
            "ABSTRACT FACTORY  ·  one ArenaFactory per region",
            "MEMENTO  ·  RunMemento, the journey saved and continued",
            "",
            "MUSIC",
            "Return of the Mummy, Desert City, Ibn Al-Noor, Tabuk  ·  Kevin MacLeod (incompetech.com), CC BY 4.0",
            "The Eternal Sands  ·  HitCtrl, CC BY 3.0",
            "Jrpg Desert Boss Theme  ·  Philémon Weber (Helmet), CC BY 4.0",
            "Evil Temple Ambiance  ·  HaelDB  ·  Desert Mystic  ·  PolygonDan, CC0",
            "SOUND EFFECTS  ·  Kenney (kenney.nl), CC0",
            "",
            "THANK YOU FOR PLAYING");

    private Ending() {
    }

    /** True once Apep has fallen in this run. */
    public static boolean reached(ThothRecord record) {
        return record.isDone(BossFight.key(FINAL_ROOM));
    }

    /** The lines that rise after the epilogue, title first. */
    public static List<String> credits() {
        return CREDITS;
    }
}
