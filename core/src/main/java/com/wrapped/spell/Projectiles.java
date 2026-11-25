package com.wrapped.spell;

import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.world.Arena;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** The hero's live projectiles: moves them, reports explosions, and drops the spent or out-of-bounds ones. */
public final class Projectiles {
    private static final float MARGIN = 100;

    private final Arena arena;
    private final EventBus events;
    private final List<HeroProjectile> live = new ArrayList<>();

    public Projectiles(Arena arena, EventBus events) {
        this.arena = arena;
        this.events = events;
    }

    public void spawn(HeroProjectile projectile) {
        live.add(projectile);
    }

    public void update(float dt, List<Enemy> enemies) {
        if (dt <= 0) return;
        for (HeroProjectile p : live) {
            p.update(dt, enemies, arena);
            publishBurst(p);
        }
        live.removeIf(p -> !p.alive() || p.x() < arena.minX() - MARGIN || p.x() > arena.maxX() + MARGIN);
    }

    /** Publishes the projectile's explosion if it has one pending; combat calls this right after a hit. */
    public void publishBurst(HeroProjectile p) {
        if (p.pollBurst()) events.publish(new SpellBurst(p.x(), p.y()));
    }

    public List<HeroProjectile> live() {
        return Collections.unmodifiableList(live);
    }

    public void forEach(Consumer<HeroProjectile> action) {
        live.forEach(action);
    }

    public int count() {
        return live.size();
    }

    public void clear() {
        live.clear();
    }
}
