package com.wrapped.spell;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** Something the prince fires. Each enemy is hit at most once per projectile, so piercing shots never double-count. */
public abstract class HeroProjectile {
    private final Set<Enemy> struck = Collections.newSetFromMap(new IdentityHashMap<>());
    protected final int facing;
    protected float x, y, age;
    protected boolean alive = true;
    private boolean burstPending;

    protected HeroProjectile(float x, float y, int facing) {
        this.x = x;
        this.y = y;
        this.facing = facing < 0 ? -1 : 1;
    }

    public abstract ProjectileKind kind();

    public abstract void update(float dt, List<Enemy> enemies, Arena arena);

    /** Fills out with the area that can hurt right now; false while it cannot. */
    public abstract boolean hitbox(Rectangle out);

    public abstract int damage();

    public abstract HitKind hitKind();

    public boolean canHit(Enemy enemy) {
        return alive && !struck.contains(enemy);
    }

    /** Called by combat after this projectile damaged the enemy. */
    public void onHit(Enemy enemy) {
        struck.add(enemy);
    }

    /** Marks an explosion for {@link #pollBurst()} to report once. */
    protected void markBurst() {
        burstPending = true;
    }

    /** True once after the projectile exploded, so its owner can publish the explosion exactly once. */
    public boolean pollBurst() {
        boolean was = burstPending;
        burstPending = false;
        return was;
    }

    public boolean alive() {
        return alive;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public int facing() {
        return facing;
    }

    public float age() {
        return age;
    }
}
