package com.wrapped.record;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Memento: the run record (originator) packs itself into an opaque snapshot that the save file (caretaker) keeps on disk. */
class MementoTest {
    @TempDir
    Path dir;

    @BeforeEach
    @AfterEach
    void fresh() {
        ThothRecord.resetForTests();
    }

    private static ThothRecord playedRun() {
        ThothRecord r = ThothRecord.getInstance();
        r.addRelic("scale_of_sobek");
        r.addShard("sobek_shard");
        r.markDone("sobek/hall_of_offerings#ambush");
        r.recordDeath();
        r.setRestPoint("sobek/shrine_of_osiris", "shrine");
        return r;
    }

    @Test
    void mementoRoundTripsTheRun() {
        RunMemento snapshot = RunMemento.fromJson(playedRun().save().toJson());
        ThothRecord.resetForTests();
        ThothRecord restored = ThothRecord.getInstance();
        restored.restore(snapshot);
        assertEquals(Set.of("scale_of_sobek"), restored.relics());
        assertEquals(Set.of("sobek_shard"), restored.shards());
        assertTrue(restored.isDone("sobek/hall_of_offerings#ambush"));
        assertFalse(restored.isDone("sobek/reliquary#wall"));
        assertEquals(1, restored.deaths());
        assertEquals(new RestPoint("sobek/shrine_of_osiris", "shrine"), restored.restPoint());
    }

    @Test
    void restoreReplacesTheRecord() {
        RunMemento blank = ThothRecord.getInstance().save();
        ThothRecord r = playedRun();
        r.restore(blank);
        assertTrue(r.shards().isEmpty());
        assertTrue(r.relics().isEmpty());
        assertNull(r.restPoint());
    }

    @Test
    void saveFileWritesAndReadsBack() {
        SaveFile file = new SaveFile(dir.resolve("wrapped-save.json"));
        file.write(playedRun().save());
        ThothRecord.resetForTests();
        ThothRecord.getInstance().restore(file.read().orElseThrow());
        assertEquals(Set.of("sobek_shard"), ThothRecord.getInstance().shards());
    }

    @Test
    void corruptSaveStartsFresh() throws IOException {
        Path path = dir.resolve("wrapped-save.json");
        Files.writeString(path, "{not json");
        assertTrue(new SaveFile(path).read().isEmpty());
        Files.writeString(path, "[1, 2, 3]");
        assertTrue(new SaveFile(path).read().isEmpty());
    }

    @Test
    void failedWriteReportsFalseInsteadOfCrashing() {
        SaveFile nowhere = new SaveFile(dir.resolve("no_such_folder").resolve("wrapped-save.json"));
        assertFalse(nowhere.write(playedRun().save()), "a save that cannot be written must not crash the game");
    }

    @Test
    void futureSaveVersionStartsFresh() throws IOException {
        Path path = dir.resolve("wrapped-save.json");
        Files.writeString(path, "{ \"version\": 2, \"relics\": [], \"shards\": [] }");
        assertTrue(new SaveFile(path).read().isEmpty(), "a save from a newer game is not misread as ours");
    }

    @Test
    void aNewJourneyForgetsTheRunHeldInMemory() {
        ThothRecord r = playedRun();
        r.beginNewJourney();
        assertTrue(r.relics().isEmpty());
        assertTrue(r.shards().isEmpty());
        assertFalse(r.isDone("sobek/hall_of_offerings#ambush"), "beaten rooms are back");
        assertNull(r.restPoint(), "no old checkpoint to wake at");
        assertEquals(0, r.deaths());
    }

    @Test
    void deletingTheSaveStartsTheNextJourneyFresh() {
        SaveFile file = new SaveFile(dir.resolve("wrapped-save.json"));
        file.write(playedRun().save());
        assertTrue(file.delete());
        assertTrue(file.read().isEmpty());
        assertFalse(file.delete(), "nothing left to delete");
    }

    @Test
    void missingSaveIsEmpty() {
        assertTrue(new SaveFile(dir.resolve("none.json")).read().isEmpty());
    }
}
