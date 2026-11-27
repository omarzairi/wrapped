package com.wrapped.ui;

import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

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
        List<LevelCatalog.Level> levels = LevelCatalog.levels(ThothRecord.getInstance());
        assertEquals(List.of("sobek", "seth", "anubis", "apep", "gate", "training"), levels.stream().map(LevelCatalog.Level::id).toList());
        assertTrue(levels.get(0).playable());
        assertFalse(levels.get(1).playable());
        assertFalse(levels.get(3).playable());
        assertTrue(levels.get(4).playable() && levels.get(5).playable());
    }

    @Test
    void sobekProgressCountsBeatenBosses() {
        ThothRecord record = ThothRecord.getInstance();
        assertEquals("BOSSES 0 / 2", LevelCatalog.levels(record).get(0).progress());
        record.markDone("sobek/priests_sanctum#boss");
        record.markDone("sobek/sobeks_throne#boss");
        record.addRelic("scale_of_sobek");
        assertEquals("BOSSES 2 / 2  ·  RELIC WRAPPED", LevelCatalog.levels(record).get(0).progress());
    }
}
