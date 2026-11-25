package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;

/** A baby crocodile: scuttles toward the hero and hops every few seconds; two hits to kill. */
public final class CrocHatchling implements Enemy {
    private static final int MAX_HP = 2;
    private static final float WIDTH = 64, HEIGHT = 40, SPEED = 210;
    private static final float HOP_VELOCITY = 520, GRAVITY = 2000, HOP_INTERVAL = 1.4f, FIRST_HOP = 0.7f;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 300, KNOCK_DECAY = 8, ARRIVE_RADIUS = 10;

    private final float floorY;
    private float x, y, vy, targetX, knockVx, flash, time, hopTimer = FIRST_HOP;
    private int hp = MAX_HP, facing = -1;

    public CrocHatchling(float x, float floorY) {
        this.x = x;
        this.y = floorY;
        this.floorY = floorY;
        this.targetX = x;
    }

    @Override
    public void track(float heroX, float heroY) {
        targetX = heroX;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive()) return;
        time += dt;
        float dx = targetX - x;
        if (Math.abs(dx) > ARRIVE_RADIUS) {
            facing = dx > 0 ? 1 : -1;
            x += facing * Math.min(Math.abs(dx), SPEED * dt);
        }
        x += knockVx * dt;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);

        boolean grounded = y <= floorY && vy <= 0;
        hopTimer -= dt;
        if (grounded && hopTimer <= 0) {
            vy = HOP_VELOCITY;
            hopTimer = HOP_INTERVAL;
        }
        vy -= GRAVITY * dt;
        y += vy * dt;
        if (y <= floorY) {
            y = floorY;
            vy = 0;
        }
    }

    @Override
    public float x() {
        return x;
    }

    @Override
    public float y() {
        return y;
    }

    public int facing() {
        return facing;
    }

    public float time() {
        return time;
    }

    public boolean airborne() {
        return y > floorY;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(x - WIDTH / 2, y, WIDTH, HEIGHT);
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
