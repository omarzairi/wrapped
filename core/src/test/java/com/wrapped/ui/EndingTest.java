package com.wrapped.ui;

import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import com.wrapped.world.BossFight;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The journey ends when Apep falls in his coils: the sun rises, and the credits name every design pattern and where it lives. */
class EndingTest {
    private final RunMemento before = ThothRecord.getInstance().save();

    @BeforeEach
    void freshRun() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    @Test
    void beatingApepCompletesTheJourney() {
        ThothRecord record = ThothRecord.getInstance();
        assertFalse(Ending.reached(record));
        record.markDone(BossFight.key("apep/serkets_lair"));
        assertFalse(Ending.reached(record), "the scorpion is not the end");
        record.markDone(BossFight.key(Ending.FINAL_ROOM));
        assertTrue(Ending.reached(record), "Apep falls and the sun rises");
        RunMemento saved = record.save();
        record.restore(RunMemento.fromJson("{}"));
        record.restore(saved);
        assertTrue(Ending.reached(record), "and a saved journey remembers it");
    }

    @Test
    void theCreditsNameEveryDesignPatternAndWhereItLives() {
        List<String> credits = Ending.credits();
        String all = String.join("\n", credits);
        for (String pattern : new String[]{"SINGLETON", "STATE", "STRATEGY", "OBSERVER", "COMPOSITE", "DECORATOR", "ABSTRACT FACTORY",
                "MEMENTO", "TEMPLATE METHOD"}) {
            assertTrue(all.contains(pattern), "the credits name " + pattern);
        }
        for (String home : new String[]{"ThothRecord", "BossPhase", "AttackPattern", "EventBus", "Skeleton", "RelicDecorator",
                "ArenaFactory", "RunMemento", "TimedPattern"}) {
            assertTrue(all.contains(home), "and where it lives: " + home);
        }
        assertTrue(credits.get(0).contains("WRAPPED"));
    }

    @Test
    void theEndingIsPaintedWithRaRising() {
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve(Ending.PAINTING)));
    }
}
