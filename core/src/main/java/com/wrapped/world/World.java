package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.hero.Hero;

/**
 * A run through one region: the room the prince is in, the doors out of it, and the fades between rooms.
 * Each arrival builds a fresh {@link RoomStage}, so ordinary enemies are back whenever he re-enters a room.
 * The screen calls {@link #update} first each frame and skips the simulation while {@link #frozen()}.
 */
public final class World {
    private final RoomCatalog catalog;
    private final ArenaFactory factory;
    private final Hero hero;
    private final EventBus events;
    private final RandomXS128 rng;
    private final Transition transition = new Transition();
    private RoomStage stage;
    private ExitDef pendingExit;
    private boolean pendingRespawn;

    public World(RoomCatalog catalog, ArenaFactory factory, Hero hero, EventBus events, RandomXS128 rng) {
        this.catalog = catalog;
        this.factory = factory;
        this.hero = hero;
        this.events = events;
        this.rng = rng;
    }

    /** Puts the prince, standing still, at an entry of a room, with no fade. */
    public void start(String room, String entry) {
        hero.body().vx = hero.body().vy = 0;
        arrive(room, entry);
    }

    public void update(float realDt) {
        if (transition.active()) {
            if (transition.update(realDt)) swap();
            return;
        }
        if (hero.isDead()) return;
        stage.collectPickups(hero);
        ExitDef exit = stage.exitFor(hero.body());
        if (exit != null) {
            pendingExit = exit;
            transition.start();
        }
    }

    /** Fades out, then brings the prince back at the region's start with a fresh room. */
    public void respawnHero() {
        pendingRespawn = true;
        transition.start();
    }

    private void swap() {
        if (pendingRespawn) {
            pendingRespawn = false;
            RegionDef region = catalog.region();
            stage = new RoomStage(catalog.room(region.startRoom()), factory, rng, events);
            EntryDef entry = stage.def().entries().get(region.startEntry());
            hero.respawnAt(stage.arena(), entry.x(), entry.y());
            events.publish(new RoomEntered(region.startRoom(), region.startEntry()));
        } else if (pendingExit != null) {
            arrive(pendingExit.toRoom(), pendingExit.toEntry());
        }
        pendingExit = null;
    }

    /** Enters a room through an entry, keeping the prince's speed; an entry's boost lifts an upward arrival. */
    private void arrive(String room, String entryName) {
        stage = new RoomStage(catalog.room(room), factory, rng, events);
        EntryDef entry = stage.def().entries().get(entryName);
        hero.enterRoom(stage.arena(), entry.x(), entry.y());
        if (entry.boostVy() > 0) hero.body().vy = Math.max(hero.body().vy, entry.boostVy());
        events.publish(new RoomEntered(room, entryName));
    }

    public boolean frozen() {
        return transition.freezesSimulation();
    }

    /** How dark the fade is right now, 0..1. */
    public float fade() {
        return transition.alpha();
    }

    public RoomStage stage() {
        return stage;
    }
}
