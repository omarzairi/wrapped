package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards;
import com.wrapped.world.Arena;

/**
 * A serpent hiding under the flooded floor. While the prince is far it stays under, where it cannot be struck
 * and has no body to bump into. Once he comes within reach it rises, spits a water bolt at him, holds a moment
 * and sinks, every three seconds while he stays close. Two hits kill it, but only while it is up.
 */
public final class ReedLurker implements Enemy {
    private static final int MAX_HP = 2, BOLT_DAMAGE = 1;
    private static final float REACH = 420, RISE = 0.4f, UP = 1.2f, SINK = 0.4f, CYCLE = 3f, MAX_DELAY = 0.4f;
    private static final float BOLT_SPEED = 380, BOLT_WIDTH = 36, BOLT_HEIGHT = 26, MOUTH = 52, MOUTH_AHEAD = 40;
    /** Neck and head, leaning the way it faces so a slash at its head lands. */
    private static final float WIDTH = 90, HEIGHT = 110, HEAD_REACH = 14, FLASH_TIME = 0.1f;

    private final Arena arena;
    private final float x, surfaceY;
    private final RandomXS128 rng;
    private final Hazards bolts = new Hazards();
    private float cycleTime = -1, delay, flash, time;
    private int hp = MAX_HP, facing = -1;
    private boolean near, spat;

    public ReedLurker(Arena arena, float x, float surfaceY, RandomXS128 rng) {
        this.arena = arena;
        this.x = x;
        this.surfaceY = surfaceY;
        this.rng = rng;
    }

    @Override
    public void track(float heroX, float heroY) {
        boolean nowNear = Math.hypot(heroX - x, heroY - surfaceY) <= REACH;
        if (nowNear && !near) delay = rng.nextFloat() * MAX_DELAY;
        near = nowNear;
        facing = heroX >= x ? 1 : -1;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        bolts.update(dt, arena);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        if (cycleTime < 0) {
            if (!near) return;
            delay -= dt;
            if (delay > 0) return;
            cycleTime = 0;
            spat = false;
        }
        cycleTime += dt;
        if (!spat && cycleTime >= RISE) {
            bolts.spawn(x + facing * MOUTH_AHEAD, surfaceY + MOUTH, facing * BOLT_SPEED, BOLT_WIDTH, BOLT_HEIGHT, BOLT_DAMAGE);
            spat = true;
        }
        if (cycleTime >= CYCLE) {
            cycleTime = -1;
            delay = 0;
        }
    }

    /** How far out of the water it is, 0 (under) to 1 (fully up). */
    public float emergence() {
        if (cycleTime < 0) return 0;
        if (cycleTime < RISE) return cycleTime / RISE;
        if (cycleTime < RISE + UP) return 1;
        if (cycleTime < RISE + UP + SINK) return 1 - (cycleTime - RISE - UP) / SINK;
        return 0;
    }

    @Override
    public boolean isTangible() {
        return isAlive() && emergence() > 0.5f;
    }

    @Override
    public Hazards hazards() {
        return bolts;
    }

    @Override
    public float x() {
        return x;
    }

    /** The water surface it hides under. */
    @Override
    public float y() {
        return surfaceY;
    }

    public int facing() {
        return facing;
    }

    public float time() {
        return time;
    }

    /** How wide its jaw gapes around the spit, 0..1, so the puppet can snap it open. */
    public float spitting() {
        float since = cycleTime - RISE;
        return cycleTime < 0 || since < -0.15f || since > 0.3f ? 0 : 1 - Math.abs(since - 0.05f) / 0.25f;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(x + facing * HEAD_REACH - WIDTH / 2, surfaceY, WIDTH, HEIGHT * emergence());
    }

    @Override
    public int contactDamage() {
        return 1;
    }

    @Override
    public boolean takeHit(int damage, int fromFacing) {
        if (!isTangible()) return false;
        hp = Math.max(0, hp - damage);
        flash = FLASH_TIME;
        return hp == 0;
    }

    @Override
    public float flash() {
        return flash;
    }
}
