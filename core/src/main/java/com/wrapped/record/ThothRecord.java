package com.wrapped.record;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.HeroDied;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Singleton: Thoth, scribe of the dead, keeps the one record of the current run. The hub, every arena,
 * the HUD and the save code all read and write this same object instead of passing it around.
 */
public final class ThothRecord {
    private static ThothRecord instance;

    private final Set<String> relics = new LinkedHashSet<>(), shards = new LinkedHashSet<>(), done = new LinkedHashSet<>();
    private int deaths;
    private float playTimeSeconds;
    private boolean demoInvincible;
    private RestPoint restPoint;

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

    /** Ankh shards picked up this run, by id; each raises max health by one. */
    public Set<String> shards() {
        return Collections.unmodifiableSet(shards);
    }

    public void addShard(String id) {
        shards.add(id);
    }

    /** True once something one-off is finished for good: a secret wall opened, an ambush cleared. */
    public boolean isDone(String key) {
        return done.contains(key);
    }

    public void markDone(String key) {
        done.add(key);
    }

    /** The last shrine rested at, or null before the first rest. */
    public RestPoint restPoint() {
        return restPoint;
    }

    public void setRestPoint(String room, String entry) {
        restPoint = new RestPoint(room, entry);
    }

    /** Memento originator: packs the run into a snapshot nobody else can change. */
    /** Starts a journey from nothing: no relics, shards, beaten rooms, deaths or rest point (the menus call this). */
    public void beginNewJourney() {
        restore(RunMemento.fromJson("{}"));
    }

    public RunMemento save() {
        return new RunMemento(List.copyOf(relics), List.copyOf(shards), List.copyOf(done), deaths, playTimeSeconds, restPoint);
    }

    /** Brings the run back exactly as it was when the snapshot was taken. */
    public void restore(RunMemento memento) {
        relics.clear();
        relics.addAll(memento.relics);
        shards.clear();
        shards.addAll(memento.shards);
        done.clear();
        done.addAll(memento.done);
        deaths = memento.deaths;
        playTimeSeconds = memento.playTime;
        restPoint = memento.rest;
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
