package com.wrapped.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;

/**
 * A soul of the unjudged dead: a pale-blue wisp that drifts toward the prince's chest, slower than a scarab, through
 * stone and pillars alike, but never out of the room. Its glow flickers. One hit releases it.
 */
public final class GhostSoul implements Enemy {
    private static final float RADIUS = 18, SPEED = 110, CHEST_HEIGHT = 70, BOB = 14, BOB_HZ = 1.6f, ARRIVE = 4;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 240, KNOCK_DECAY = 7;

    private final Arena arena;
    private final float phase;
    private float baseX, baseY, targetX, targetY, knockVx, flash, time;
    private int hp = 1, facing = -1;

    public GhostSoul(Arena arena, float x, float y, RandomXS128 rng) {
        this.arena = arena;
        this.baseX = x;
        this.baseY = y;
        this.targetX = x;
        this.targetY = y;
        this.phase = rng.nextFloat() * MathUtils.PI2;
    }

    @Override
    public void track(float heroX, float heroY) {
        targetX = heroX;
        targetY = heroY + CHEST_HEIGHT;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        float dx = targetX - baseX, dy = targetY - baseY, dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist > ARRIVE) {
            float step = Math.min(dist, SPEED * dt);
            baseX += dx / dist * step;
            baseY += dy / dist * step;
            if (Math.abs(dx) > 1) facing = dx > 0 ? 1 : -1;
        }
        baseX += knockVx * dt;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
        baseX = MathUtils.clamp(baseX, RADIUS, arena.width() - RADIUS);
        baseY = MathUtils.clamp(baseY, RADIUS, arena.height() - RADIUS);
    }

    /** How bright its glow is right now, 0.6..1, for drawing. */
    public float flicker() {
        return 0.8f + 0.2f * MathUtils.sin(time * 9 + phase) * MathUtils.sin(time * 3.7f + phase);
    }

    @Override
    public float x() {
        return baseX;
    }

    @Override
    public float y() {
        return baseY + MathUtils.sin(time * BOB_HZ * MathUtils.PI2 + phase) * BOB;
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
        return out.set(baseX - RADIUS, y() - RADIUS, RADIUS * 2, RADIUS * 2);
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
