package com.wrapped.ui;

import com.wrapped.record.ThothRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The levels the home screen offers: the four gods' regions and the two arena modes. A region opens once its rooms
 * exist and the god before it has given up his relic; Sobek's is open from the start.
 */
public final class LevelCatalog {
    /** One level card: its art (an asset path), whether it can be entered, and a line of progress. */
    public record Level(String id, String title, String subtitle, String art, boolean playable, String progress) {
    }

    /** A god's region: the bosses whose rooms count as progress, its relic, and the relic that opens it (null: always open). */
    private record Region(String id, String title, String subtitle, List<String> bosses, String relic, String openedBy, String sealedHint) {
    }

    private static final List<Region> REGIONS = List.of(
            new Region("sobek", "SOBEK", "THE FLOODED TEMPLE", List.of("sobek/priests_sanctum#boss", "sobek/sobeks_throne#boss"),
                    "scale_of_sobek", null, null),
            new Region("seth", "SETH", "THE RED DESERT", List.of("seth/seths_storm#boss"),
                    "feather_of_chaos", "scale_of_sobek", "BEAT SOBEK FIRST"),
            new Region("anubis", "ANUBIS", "THE HALL OF JUDGMENT", List.of("anubis/devourers_den#boss", "anubis/anubis_judgment#boss"),
                    "feather_of_maat", "feather_of_chaos", "BEAT SETH FIRST"),
            new Region("apep", "APEP", "THE ENDLESS COILS", List.of("apep/serkets_lair#boss", "apep/apeps_coils#boss"),
                    "eye_of_ra", "feather_of_maat", "BEAT ANUBIS FIRST"));

    private LevelCatalog() {
    }

    /** The cards in screen order; {@code regionBuilt} says whether a region's rooms exist yet. */
    public static List<Level> levels(ThothRecord record, Predicate<String> regionBuilt) {
        List<Level> out = new ArrayList<>();
        for (Region region : REGIONS) out.add(card(region, record, regionBuilt.test(region.id())));
        out.add(new Level("gate", "GATE OF SOBEK", "WAVES, THEN THE DROWNED JAW", "ui/card_gate.png", true, "ARENA"));
        out.add(new Level("training", "TRAINING HALL", "PRACTICE ON THE DUMMIES", "ui/prince_chibi.png", true, "PRACTICE"));
        return out;
    }

    private static Level card(Region region, ThothRecord record, boolean built) {
        String art = "ui/card_" + region.id() + ".png";
        if (!built) return new Level(region.id(), region.title(), region.subtitle(), art, false, "SEALED");
        if (region.openedBy() != null && !record.relics().contains(region.openedBy())) {
            return new Level(region.id(), region.title(), region.subtitle(), art, false, "SEALED  ·  " + region.sealedHint());
        }
        return new Level(region.id(), region.title(), region.subtitle(), art, true, progress(region, record));
    }

    private static String progress(Region region, ThothRecord record) {
        long beaten = region.bosses().stream().filter(record::isDone).count();
        String line = "BOSSES " + beaten + " / " + region.bosses().size();
        boolean won = beaten == region.bosses().size() && region.relic() != null && record.relics().contains(region.relic());
        return won ? line + "  ·  RELIC WRAPPED" : line;
    }
}
