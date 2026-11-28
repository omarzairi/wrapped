package com.wrapped.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;

/**
 * A Ba, the human-headed bird of a soul, gone over to chaos. It hovers high off one of the prince's shoulders, then
 * swoops: a dive through the spot where he stood that climbs back up on his other side, where it hovers again. It
 * flies through terrain like the souls of the hall, never leaving the room; two hits kill it.
 */
public final class FallenBa implements Enemy {
    private static final int MAX_HP = 2;
    private static final float HOVER_ABOVE = 250, SIDE = 170, DRIFT_X = 160, DRIFT_Y = 220, BOB = 12, BOB_HZ = 2.4f;
    private static final float SWOOP_TIME = 1.25f, SWOOP_EVERY = 2.6f, FIRST_SWOOP = 1.4f, SWOOP_JITTER = 0.6f, READY = 60;
    private static final float DIVE_TO = 50, WIDTH = 80, HEIGHT = 64, WALL_MARGIN = 40, CEILING_MARGIN = 60, FLASH_TIME = 0.1f;

    private final Arena arena;
    private final RandomXS128 rng;
    private float x, y, heroX, heroY, flash, time, swoopTimer, swoop = -1, fromX, fromY, toX, toY;
    private int hp = MAX_HP, side = 1, facing = -1;

    /** A Ba hovering at (x, y), its body's centre. */
    public FallenBa(Arena arena, float x, float y, RandomXS128 rng) {
        this.arena = arena;
        this.x = x;
        this.y = y;
        this.rng = rng;
        swoopTimer = FIRST_SWOOP + rng.nextFloat() * SWOOP_JITTER;
    }

    @Override
    public void track(float heroX, float heroY) {
        this.heroX = heroX;
        this.heroY = heroY;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        if (swoop >= 0) dive(dt);
        else hover(dt);
        x = MathUtils.clamp(x, arena.minX() + WALL_MARGIN, arena.maxX() - WALL_MARGIN);
        y = Math.min(y, arena.ceilingY() - CEILING_MARGIN);
    }

    private void hover(float dt) {
        float hx = heroX + side * SIDE, hy = heroY + HOVER_ABOVE + BOB * MathUtils.sin(time * BOB_HZ);
        x += MathUtils.clamp(hx - x, -DRIFT_X * dt, DRIFT_X * dt);
        y += MathUtils.clamp(hy - y, -DRIFT_Y * dt, DRIFT_Y * dt);
        facing = heroX >= x ? 1 : -1;
        swoopTimer -= dt;
        if (swoopTimer <= 0 && Math.abs(x - hx) < READY) {
            swoop = 0;
            fromX = x;
            fromY = y;
            toX = heroX;
            toY = heroY + DIVE_TO;
        }
    }

    /** Along a dip through (toX, toY) that climbs back to its starting height on the far side. */
    private void dive(float dt) {
        swoop = Math.min(1, swoop + dt / SWOOP_TIME);
        x = fromX + (toX - fromX) * 2 * swoop;
        y = toY + (fromY - toY) * (1 - 4 * swoop * (1 - swoop));
        facing = toX >= fromX ? 1 : -1;
        if (swoop >= 1) {
            swoop = -1;
            side = -side;
            swoopTimer = SWOOP_EVERY + rng.nextFloat() * SWOOP_JITTER;
        }
    }

    /** True while it dives. */
    public boolean swooping() {
        return swoop >= 0;
    }

    /** How far through its dive it is, 0..1, or -1 while it hovers. */
    public float swoopProgress() {
        return swoop;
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

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(x - WIDTH / 2, y - HEIGHT / 2, WIDTH, HEIGHT);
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
        return hp == 0;
    }

    @Override
    public float flash() {
        return flash;
    }
}
