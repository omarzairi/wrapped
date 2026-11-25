package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import com.wrapped.world.Body;
import com.wrapped.world.Physics;

/**
 * A baby crocodile: scuttles toward the hero and hops every few seconds; two hits to kill. It stays on the
 * ledge it stands on: at an edge it stops and waits instead of running off.
 */
public final class CrocHatchling implements Enemy {
    private static final int MAX_HP = 2;
    private static final float WIDTH = 64, HEIGHT = 40, SPEED = 210, EDGE_PROBE = WIDTH / 2 + 4;
    private static final float HOP_VELOCITY = 520, GRAVITY = 2000, HOP_INTERVAL = 1.4f, FIRST_HOP = 0.7f;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 300, KNOCK_DECAY = 8, ARRIVE_RADIUS = 10;

    private final Arena arena;
    private final Body body = new Body();
    private float groundY, targetX, knockVx, flash, time, hopTimer = FIRST_HOP;
    private int hp = MAX_HP, facing = -1;

    public CrocHatchling(Arena arena, float x, float y) {
        this.arena = arena;
        body.x = x;
        body.y = y;
        body.halfWidth = WIDTH / 2;
        body.height = HEIGHT;
        body.grounded = arena.groundBelow(x, y) >= y - 0.01f;
        this.groundY = y;
        this.targetX = x;
    }

    @Override
    public void track(float heroX, float heroY) {
        targetX = heroX;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        float dx = targetX - body.x, run = 0;
        if (Math.abs(dx) > ARRIVE_RADIUS) {
            facing = dx > 0 ? 1 : -1;
            if (groundContinuesAhead()) run = facing * Math.min(Math.abs(dx) / dt, SPEED);
        }
        hopTimer -= dt;
        if (body.grounded && hopTimer <= 0) {
            body.vy = HOP_VELOCITY;
            hopTimer = HOP_INTERVAL;
        }
        body.vy -= GRAVITY * dt;
        body.vx = run + knockVx;
        Physics.move(body, arena, dt);
        if (body.grounded) groundY = body.y;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
    }

    /** True when the ledge it last stood on carries on just ahead, so the next step does not run off the edge. */
    private boolean groundContinuesAhead() {
        return arena.groundBelow(body.x + facing * EDGE_PROBE, groundY) >= groundY - 1;
    }

    @Override
    public float x() {
        return body.x;
    }

    @Override
    public float y() {
        return body.y;
    }

    public int facing() {
        return facing;
    }

    public float time() {
        return time;
    }

    public boolean airborne() {
        return !body.grounded;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(body.x - WIDTH / 2, body.y, WIDTH, HEIGHT);
    }

    @Override
    public int contactDamage() {
        return 1;
    }

    @Override
    public boolean takeHit(int damage, int fromFacing) {
        if (!isAlive()) return false;
        hp = Math.max(0, hp - damage);
        flash = FLASH_TIME;
        knockVx = fromFacing * KNOCK_SPEED;
        return hp == 0;
    }

    @Override
    public float flash() {
        return flash;
    }
}
