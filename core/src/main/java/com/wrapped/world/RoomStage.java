package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.gate.ArenaFactory;

import java.util.ArrayList;
import java.util.List;

/** One visit to a room: its geometry and a fresh set of its enemies, made by the region's factory. */
public final class RoomStage {
    private final RoomDef def;
    private final Arena arena;
    private final List<Enemy> enemies = new ArrayList<>();

    public RoomStage(RoomDef def, ArenaFactory factory, RandomXS128 rng) {
        this.def = def;
        this.arena = Arena.room(def.width(), def.height(), def.solids(), def.platforms());
        for (SpawnDef spawn : def.spawns()) enemies.add(factory.createMinion(spawn.type(), arena, spawn.x(), spawn.y(), rng));
    }

    public RoomDef def() {
        return def;
    }

    public Arena arena() {
        return arena;
    }

    /** The live enemy list (combat and the screen iterate it every frame). */
    public List<Enemy> enemies() {
        return enemies;
    }

    /** Drops enemies that died for good. */
    public void update(float dt) {
        enemies.removeIf(e -> !e.isAlive() && !e.respawns());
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
