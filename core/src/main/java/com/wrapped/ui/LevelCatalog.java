package com.wrapped.ui;

import com.wrapped.record.ThothRecord;

import java.util.ArrayList;
import java.util.List;

/** The levels the home screen offers: the four gods' regions (only built ones open) and the two arena modes. */
public final class LevelCatalog {
    /** One level card: its art (an asset path), whether it can be entered, and a line of progress. */
    public record Level(String id, String title, String subtitle, String art, boolean playable, String progress) {
    }

    private static final List<String> SOBEK_BOSSES = List.of("sobek/priests_sanctum#boss", "sobek/sobeks_throne#boss");

    private LevelCatalog() {
    }

    public static List<Level> levels(ThothRecord record) {
        List<Level> out = new ArrayList<>();
        out.add(new Level("sobek", "SOBEK", "THE FLOODED TEMPLE", "ui/card_sobek.png", true, sobekProgress(record)));
        out.add(new Level("seth", "SETH", "THE RED DESERT", "ui/card_seth.png", false, "SEALED"));
        out.add(new Level("anubis", "ANUBIS", "THE HALL OF JUDGMENT", "ui/card_anubis.png", false, "SEALED"));
        out.add(new Level("apep", "APEP", "THE ENDLESS COILS", "ui/card_apep.png", false, "SEALED"));
        out.add(new Level("gate", "GATE OF SOBEK", "WAVES, THEN THE DROWNED JAW", "ui/card_gate.png", true, "ARENA"));
        out.add(new Level("training", "TRAINING HALL", "PRACTICE ON THE DUMMIES", "ui/prince_chibi.png", true, "PRACTICE"));
        return out;
    }

    private static String sobekProgress(ThothRecord record) {
        long beaten = SOBEK_BOSSES.stream().filter(record::isDone).count();
        String line = "BOSSES " + beaten + " / " + SOBEK_BOSSES.size();
        return record.relics().contains("scale_of_sobek") ? line + "  ·  RELIC WRAPPED" : line;
    }
}
