package com.wrapped.ui;

import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LevelCatalogTest {
    private final RunMemento before = ThothRecord.getInstance().save();

    @BeforeEach
    void blank() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
    }

    @AfterEach
    void restore() {
        ThothRecord.getInstance().restore(before);
    }

    @Test
    void onlyBuiltRegionsArePlayable() {
        List<LevelCatalog.Level> levels = LevelCatalog.levels(ThothRecord.getInstance(), "sobek"::equals);
        assertEquals(List.of("sobek", "seth", "anubis", "apep", "gate", "training"), levels.stream().map(LevelCatalog.Level::id).toList());
        assertTrue(levels.get(0).playable());
        assertFalse(levels.get(1).playable());
        assertFalse(levels.get(3).playable());
        assertTrue(levels.get(4).playable() && levels.get(5).playable());
    }

    @Test
    void sobekProgressCountsBeatenBosses() {
        ThothRecord record = ThothRecord.getInstance();
        assertEquals("BOSSES 0 / 2", LevelCatalog.levels(record, "sobek"::equals).get(0).progress());
        record.markDone("sobek/priests_sanctum#boss");
        record.markDone("sobek/sobeks_throne#boss");
        record.addRelic("scale_of_sobek");
        assertEquals("BOSSES 2 / 2  ·  RELIC WRAPPED", LevelCatalog.levels(record, "sobek"::equals).get(0).progress());
    }

    @Test
    void sethOpensAfterSobeksRelic() {
        ThothRecord record = ThothRecord.getInstance();
        Predicate<String> bothBuilt = Set.of("sobek", "seth")::contains;
        LevelCatalog.Level seth = LevelCatalog.levels(record, bothBuilt).get(1);
        assertFalse(seth.playable(), "sealed until Sobek falls");
        assertEquals("SEALED  ·  BEAT SOBEK FIRST", seth.progress());

        record.addRelic("scale_of_sobek");
        seth = LevelCatalog.levels(record, bothBuilt).get(1);
        assertTrue(seth.playable());
        assertEquals("BOSSES 0 / 1", seth.progress());
        record.markDone("seth/seths_storm#boss");
        record.addRelic("feather_of_chaos");
        assertEquals("BOSSES 1 / 1  ·  RELIC WRAPPED", LevelCatalog.levels(record, bothBuilt).get(1).progress());

        assertFalse(LevelCatalog.levels(record, "sobek"::equals).get(1).playable(), "a region with no rooms yet never opens");
        assertEquals("SEALED", LevelCatalog.levels(record, "sobek"::equals).get(1).progress());
    }

    @Test
    void anubisOpensAfterSethsFeatherAndApepAfterAnubis() {
        ThothRecord record = ThothRecord.getInstance();
        Predicate<String> allBuilt = id -> true;
        assertEquals("SEALED  ·  BEAT SETH FIRST", LevelCatalog.levels(record, allBuilt).get(2).progress());
        record.addRelic("feather_of_chaos");
        LevelCatalog.Level anubis = LevelCatalog.levels(record, allBuilt).get(2);
        assertTrue(anubis.playable());
        assertEquals("BOSSES 0 / 2", anubis.progress(), "Ammit and Anubis");
        assertEquals("SEALED  ·  BEAT ANUBIS FIRST", LevelCatalog.levels(record, allBuilt).get(3).progress());
        record.addRelic("feather_of_maat");
        assertTrue(LevelCatalog.levels(record, allBuilt).get(3).playable());
    }

    @Test
    void apepsCardCountsTheScorpionAndApepAndShowsTheEyeOfRa() {
        ThothRecord record = ThothRecord.getInstance();
        Predicate<String> allBuilt = id -> true;
        record.addRelic("feather_of_maat");
        assertEquals("BOSSES 0 / 2", LevelCatalog.levels(record, allBuilt).get(3).progress(), "Serket's scorpion and Apep");
        record.markDone("apep/serkets_lair#boss");
        record.addRelic("eye_of_ra");
        assertEquals("BOSSES 1 / 2", LevelCatalog.levels(record, allBuilt).get(3).progress(),
                "the Eye of Ra is wrapped mid-fight, but Apep is not beaten yet");
        record.markDone("apep/apeps_coils#boss");
        assertEquals("BOSSES 2 / 2  ·  RELIC WRAPPED", LevelCatalog.levels(record, allBuilt).get(3).progress());
    }
}
