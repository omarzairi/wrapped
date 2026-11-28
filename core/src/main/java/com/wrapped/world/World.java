package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.Events.AmbushCleared;
import com.wrapped.events.Events.CheckpointReached;
import com.wrapped.events.Events.HeroRested;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.events.Events.RunResumed;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.AnkhShard;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.Relics;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.record.RestPoint;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;

import java.util.List;
import java.util.function.Consumer;

/**
 * A run through one region: the room the prince is in, the doors out of it, and the fades between rooms.
 * Each arrival builds a fresh {@link RoomStage}, so ordinary enemies are back whenever he re-enters a room.
 * The screen calls {@link #update} first each frame and skips the simulation while {@link #frozen()}.
 */
public final class World {
    private static final float REST_REACH = 80, SAFE_DISTANCE = 500, CHECKPOINT_REACH = 70, CHECKPOINT_HEIGHT = 120;
    private final RoomCatalog catalog;
    private final ArenaFactory factory;
    private final Hero hero;
    private final EventBus events;
    private final RandomXS128 rng;
    private final Transition transition = new Transition();
    private RoomStage stage;
    private ExitDef pendingExit;
    private boolean pendingRespawn, pendingVoidReturn;
    private final VoidFall voidFall = new VoidFall();
    private Consumer<RunMemento> saver = memento -> { };

    public World(RoomCatalog catalog, ArenaFactory factory, Hero hero, EventBus events, RandomXS128 rng) {
        this.catalog = catalog;
        this.factory = factory;
        this.hero = hero;
        this.events = events;
        this.rng = rng;
        events.subscribe(ShardGained.class, e -> saveRun());
        events.subscribe(AmbushCleared.class, e -> saveRun());
        events.subscribe(com.wrapped.events.Events.WallBroken.class, e -> saveRun());
        events.subscribe(com.wrapped.events.Events.BossRoomCleared.class, e -> saveRun());
    }

    /** Where snapshots of the run go: the save file in play, nowhere in tests and showcase runs. */
    public void setSaver(Consumer<RunMemento> saver) {
        this.saver = saver;
    }

    /** Saves the run as it stands (leaving for the title screen). */
    public void saveNow() {
        saveRun();
    }

    private void saveRun() {
        saver.accept(ThothRecord.getInstance().save());
    }

    /**
     * Rests at the room's shrine if the prince stands at it, on the ground, with no enemy close by: full health
     * and Ka, this shrine becomes his respawn point, the room's enemies come back, and the run is saved.
     */
    public boolean tryRest() {
        ShrineDef shrine = stage.def().shrine();
        if (shrine == null || hero.isDead() || !hero.grounded() || transition.active()) return false;
        if (Math.abs(hero.body().x - shrine.x()) > REST_REACH) return false;
        if (stage.ambush() != null && stage.ambush().fighting()) return false;
        for (Enemy e : stage.enemies()) {
            if (e.isAlive() && e.contactDamage() > 0 && Math.abs(e.x() - hero.body().x) < SAFE_DISTANCE) return false;
        }
        hero.refresh();
        String room = stage.def().id();
        ThothRecord.getInstance().setRestPoint(room, shrine.entry());
        stage = new RoomStage(catalog.room(room), factory, rng, events);
        hero.enterRoom(stage.arena(), hero.body().x, hero.body().y);
        events.publish(new HeroRested(room));
        saveRun();
        return true;
    }

    /**
     * Resumes a saved run: the record is restored from the snapshot, the prince gets back his shards and the
     * relics from every region (rebuilt from base stats, so nothing doubles), and he wakes at his last shrine.
     */
    public void resume(RunMemento memento) {
        ThothRecord record = ThothRecord.getInstance();
        record.restore(memento);
        HeroStats stats = new BaseHeroStats();
        for (String relic : record.relics()) stats = Relics.wrap(stats, relic);
        for (String shard : record.shards()) stats = RelicDecorator.wrapOnce(stats, s -> new AnkhShard(s, shard), shard);
        hero.setStats(stats);
        hero.refresh();
        events.publish(new RunResumed(List.copyOf(record.relics())));
        RestPoint rest = record.restPoint();
        if (restsHere(rest)) start(rest.room(), rest.entry());
        else start(catalog.region().startRoom(), catalog.region().startEntry());
    }

    /** True when the rest point names a room of this region and an entry that still exists in it (an old save may not). */
    private boolean restsHere(RestPoint rest) {
        return rest != null && catalog.has(rest.room()) && catalog.room(rest.room()).entries().containsKey(rest.entry());
    }

    /** Puts the prince, standing still, at an entry of a room, with no fade. */
    public void start(String room, String entry) {
        hero.body().vx = hero.body().vy = 0;
        arrive(room, entry);
    }

    public void update(float realDt) {
        hero.setWind(0);
        if (transition.active()) {
            if (transition.update(realDt)) swap();
            return;
        }
        if (hero.isDead()) return;
        hero.setWind(windAt(hero.body()));
        stage.collectPickups(hero);
        touchCheckpoints();
        ExitDef exit = stage.exitFor(hero.body());
        if (exit != null) {
            pendingExit = exit;
            transition.start();
            return;
        }
        voidFall.watch(hero.body(), stage.arena());
        if (voidFall.fell(hero.body())) {
            hero.hurtByFall(1);
            if (hero.isDead()) return;
            pendingVoidReturn = true;
            transition.start();
        }
    }

    /** The push of every sandstorm zone the prince's middle is in, or 0 in still air. */
    private float windAt(Body body) {
        float push = 0, middle = body.y + body.height / 2;
        for (WindDef w : stage.def().wind()) if (w.contains(body.x, middle)) push += w.push();
        return push;
    }

    /**
     * A checkpoint the prince stands at becomes his respawn point and lights for the run; the run is saved. Unlike a
     * shrine it neither heals nor brings the room's enemies back.
     */
    private void touchCheckpoints() {
        ThothRecord record = ThothRecord.getInstance();
        String room = stage.def().id();
        for (CheckpointDef c : stage.def().checkpoints()) {
            boolean near = Math.abs(hero.body().x - c.x()) <= CHECKPOINT_REACH && Math.abs(hero.body().y - c.y()) <= CHECKPOINT_HEIGHT;
            RestPoint here = new RestPoint(room, c.entry());
            if (!near || here.equals(record.restPoint())) continue;
            record.setRestPoint(room, c.entry());
            record.markDone(room + "#" + c.entry());
            events.publish(new CheckpointReached(room, c.id()));
            saveRun();
        }
    }

    /** Fades out, then brings the prince back at his last shrine (or the region's start) with a fresh room. */
    public void respawnHero() {
        pendingRespawn = true;
        transition.start();
    }

    private void swap() {
        if (pendingRespawn) {
            pendingRespawn = false;
            RestPoint rest = ThothRecord.getInstance().restPoint();
            boolean atShrine = restsHere(rest);
            String room = atShrine ? rest.room() : catalog.region().startRoom();
            String entryName = atShrine ? rest.entry() : catalog.region().startEntry();
            stage = new RoomStage(catalog.room(room), factory, rng, events);
            EntryDef entry = stage.def().entries().get(entryName);
            hero.respawnAt(stage.arena(), entry.x(), entry.y());
            voidFall.reset(entry.x(), entry.y());
            events.publish(new RoomEntered(room, entryName));
        } else if (pendingVoidReturn) {
            pendingVoidReturn = false;
            hero.body().vx = hero.body().vy = 0;
            hero.enterRoom(stage.arena(), voidFall.safeX(), voidFall.safeY());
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
        voidFall.reset(entry.x(), entry.y());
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
