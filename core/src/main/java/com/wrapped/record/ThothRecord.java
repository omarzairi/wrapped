package com.wrapped.record;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.HeroDied;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Singleton: Thoth, scribe of the dead, keeps the one record of the current run. The hub, every arena,
 * the HUD and the save code all read and write this same object instead of passing it around.
 */
public final class ThothRecord {
    private static ThothRecord instance;

    private final Set<String> relics = new LinkedHashSet<>();
    private int deaths;
    private float playTimeSeconds;
    private boolean demoInvincible;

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

    /** Relic ids earned this run, in the order they were won. */
    public Set<String> relics() {
        return Collections.unmodifiableSet(relics);
    }

    public void addRelic(String id) {
        if (id != null) relics.add(id);
    }

    /** Demo mode: the hero shrugs off every hit so a showcase run never fails. */
    public boolean isDemoInvincible() {
        return demoInvincible;
    }

    public void setDemoInvincible(boolean demoInvincible) {
        this.demoInvincible = demoInvincible;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(HeroDied.class, e -> recordDeath());
        bus.subscribe(GateCleared.class, e -> addRelic(e.relicId()));
    }

    static void resetForTests() {
        instance = null;
    }
}
