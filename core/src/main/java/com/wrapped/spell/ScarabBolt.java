package com.wrapped.spell;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/** The Scarab Bolt spell: a glowing scarab that flies straight and bursts on the first enemy, a wall, or at the end of its range. */
public final class ScarabBolt extends HeroProjectile {
    public static final float SPEED = 950, LIFE = 1.0f, BURST_TIME = 0.1f;
    private static final float WIDTH = 48, HEIGHT = 48, BURST_WIDTH = 240, BURST_HEIGHT = 200;
    private static final int DAMAGE = 3;

    private boolean bursting;
    private float burstTimer;

    public ScarabBolt(float x, float y, int facing) {
        super(x, y, facing);
    }

    @Override
    public ProjectileKind kind() {
        return ProjectileKind.SCARAB_BOLT;
    }

    @Override
    public void update(float dt, List<Enemy> enemies, Arena arena) {
        age += dt;
        if (bursting) {
            burstTimer -= dt;
            if (burstTimer <= 0) alive = false;
            return;
        }
        float before = x;
        x += facing * SPEED * dt;
        if (x <= arena.minX() || x >= arena.maxX()) {
            x = Math.max(arena.minX(), Math.min(arena.maxX(), x));
            burst();
        } else if (arena.solidAt(x, y)) {
            x = before;
            burst();
        } else if (age >= LIFE) {
            burst();
        }
    }

    private void burst() {
        bursting = true;
        burstTimer = BURST_TIME;
        markBurst();
    }

    @Override
    public void onHit(Enemy enemy) {
        super.onHit(enemy);
        if (!bursting) burst();
    }

    @Override
    public boolean hitbox(Rectangle out) {
        if (bursting) out.set(x - BURST_WIDTH / 2, y - BURST_HEIGHT / 2, BURST_WIDTH, BURST_HEIGHT);
        else out.set(x - WIDTH / 2, y - HEIGHT / 2, WIDTH, HEIGHT);
        return alive;
    }

    @Override
    public int damage() {
        return DAMAGE;
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SPELL;
    }

    public boolean bursting() {
        return bursting;
    }

    /** 0..1 through the burst, for drawing the explosion. */
    public float burstProgress() {
        return bursting ? 1 - Math.max(0, burstTimer) / BURST_TIME : 0;
    }
}
