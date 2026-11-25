package com.wrapped.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;

/** A flying scarab: drifts toward the hero's chest with a bobbing flight, dies in one hit. */
public final class Scarab implements Enemy {
    private static final float WIDTH = 36, HEIGHT = 28, SPEED = 170;
    private static final float BOB_AMPLITUDE = 40, BOB_HZ = 3, CHEST_HEIGHT = 70;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 260, KNOCK_DECAY = 8, ARRIVE_RADIUS = 4;

    private final float bobPhase;
    private float baseX, baseY, targetX, targetY, knockVx, flash, time;
    private int hp = 1, facing = -1;

    public Scarab(float x, float y, RandomXS128 random) {
        this.baseX = x;
        this.baseY = y;
        this.targetX = x;
        this.targetY = y;
        this.bobPhase = random.nextFloat() * MathUtils.PI2;
    }

    @Override
    public void track(float heroX, float heroY) {
        targetX = heroX;
        targetY = heroY + CHEST_HEIGHT;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive()) return;
        time += dt;
        float dx = targetX - baseX, dy = targetY - baseY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist > ARRIVE_RADIUS) {
            float step = Math.min(dist, SPEED * dt);
            baseX += dx / dist * step;
            baseY += dy / dist * step;
            if (Math.abs(dx) > 1) facing = dx > 0 ? 1 : -1;
        }
        baseX += knockVx * dt;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
    }

    @Override
    public float x() {
        return baseX;
    }

    @Override
    public float y() {
        return baseY + BOB_AMPLITUDE * MathUtils.sin(MathUtils.PI2 * BOB_HZ * time + bobPhase);
    }

    public int facing() {
        return facing;
    }

    public float time() {
        return time;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(x() - WIDTH / 2, y() - HEIGHT / 2, WIDTH, HEIGHT);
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
