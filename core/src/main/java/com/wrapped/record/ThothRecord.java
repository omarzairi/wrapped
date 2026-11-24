package com.wrapped.record;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroDied;

/**
 * Singleton: Thoth, scribe of the dead, keeps the one record of the current run. The hub, every arena,
 * the HUD and the save code all read and write this same object instead of passing it around.
 */
public final class ThothRecord {
    private static ThothRecord instance;

    private int deaths;
    private float playTimeSeconds;

    private ThothRecord() {
    }

    public static ThothRecord getInstance() {
        if (instance == null) instance = new ThothRecord();
        return instance;
    }

    public int deaths() {
        return deaths;
    }

    public void recordDeath() {
        deaths++;
    }

    public float playTimeSeconds() {
        return playTimeSeconds;
    }

    public void addPlayTime(float seconds) {
        if (seconds > 0) playTimeSeconds += seconds;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(HeroDied.class, e -> recordDeath());
    }

    static void resetForTests() {
        instance = null;
    }
}
