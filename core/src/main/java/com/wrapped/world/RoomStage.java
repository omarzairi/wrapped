package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.AnkhShard;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.record.ThothRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One visit to a room: its geometry, a fresh set of its enemies made by the region's factory, and whatever
 * one-off things (secret walls, shards) the run record says are still there.
 */
public final class RoomStage {
    private static final float PICKUP_RADIUS = 60, HERO_CENTRE = 75;

    private final RoomDef def;
    private final List<Scales> scales = new ArrayList<>();
    private final List<Barque> barques = new ArrayList<>();
    private final Arena arena;
    private final EventBus events;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<PickupDef> pickups = new ArrayList<>();
    private final Ambush ambush;
    private final BossFight bossFight;

    public RoomStage(RoomDef def, ArenaFactory factory, RandomXS128 rng, EventBus events) {
        this.def = def;
        this.events = events;
        this.arena = Arena.room(def.width(), def.height(), def.solids(), def.platforms());
        for (ScalesDef s : def.scales()) scales.add(new Scales(s));
        for (BarqueDef b : def.barques()) barques.add(new Barque(b));
        placeMovingPlatforms();
        ThothRecord record = ThothRecord.getInstance();
        for (SpawnDef spawn : def.spawns()) enemies.add(factory.createMinion(spawn.type(), arena, spawn.x(), spawn.y(), rng));
        for (BreakableDef wall : def.breakables()) {
            String key = def.id() + "#" + wall.id();
            if (!record.isDone(key)) enemies.add(new BreakableWall(wall, arena, events, key));
        }
        for (PickupDef pickup : def.pickups()) {
            if (!record.shards().contains(pickup.id())) pickups.add(pickup);
        }
        boolean trap = def.ambush() != null && !record.isDone(Ambush.key(def.id()));
        ambush = trap ? new Ambush(def.ambush(), def.id(), arena, factory, rng, events) : null;
        boolean guarded = def.boss() != null && !record.isDone(BossFight.key(def.id()));
        bossFight = guarded ? new BossFight(def.boss(), def.id(), arena, factory, rng, events) : null;
        if (bossFight != null) enemies.add(bossFight.boss());
    }

    /** This visit's boss fight, or null when the room has no boss or he was beaten earlier in the run. */
    public BossFight bossFight() {
        return bossFight;
    }

    /** This visit's ambush, or null when the room has none or it was cleared earlier in the run. */
    public Ambush ambush() {
        return ambush;
    }

    public RoomDef def() {
        return def;
    }

    /** The room's balances of two pans, in file order. */
    public List<Scales> scales() {
        return scales;
    }

    /** The room's barques of Ra, in file order. */
    public List<Barque> barques() {
        return barques;
    }

    /** The pans and decks become the arena's moving platforms, where they are this frame. */
    private void placeMovingPlatforms() {
        List<Platform> moving = new ArrayList<>();
        for (Scales s : scales) {
            moving.add(s.left());
            moving.add(s.right());
        }
        for (Barque b : barques) moving.add(b.platform());
        arena.setMovingPlatforms(moving);
    }

    public Arena arena() {
        return arena;
    }

    /** The live enemy list (combat and the screen iterate it every frame). */
    public List<Enemy> enemies() {
        return enemies;
    }

    /** Shards still lying in the room. */
    public List<PickupDef> pickups() {
        return Collections.unmodifiableList(pickups);
    }

    /** Runs the ambush and the boss fight, if any, and drops enemies that died for good. */
    public void update(float dt, Hero hero) {
        for (Scales s : scales) s.update(dt, hero.body(), !hero.isDead());
        for (Barque b : barques) b.update(dt, hero.body(), !hero.isDead(), arena);
        if (!scales.isEmpty() || !barques.isEmpty()) placeMovingPlatforms();
        if (ambush != null) ambush.update(dt, hero, enemies);
        if (bossFight != null) bossFight.update(hero, enemies);
        enemies.removeIf(e -> !e.isAlive() && !e.respawns());
    }

    /** Picks up any shard the prince is touching: one more ankh, filled at once, kept for the rest of the run. */
    public void collectPickups(Hero hero) {
        float cx = hero.body().x, cy = hero.body().y + HERO_CENTRE;
        pickups.removeIf(p -> {
            float dx = p.x() - cx, dy = p.y() + HERO_CENTRE - cy;
            if (dx * dx + dy * dy > PICKUP_RADIUS * PICKUP_RADIUS) return false;
            ThothRecord.getInstance().addShard(p.id());
            hero.setStats(RelicDecorator.wrapOnce(hero.stats(), s -> new AnkhShard(s, p.id()), p.id()));
            hero.heal(1);
            events.publish(new ShardGained(p.id()));
            return true;
        });
    }

    /** The exit whose zone holds the body's centre, or null. */
    public ExitDef exitFor(Body body) {
        float cx = body.x, cy = body.y + body.height / 2;
        for (ExitDef exit : def.exits()) {
            if (exit.contains(cx, cy)) return exit;
        }
        return null;
    }
}
