package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards;
import com.wrapped.boss.Venom;
import com.wrapped.world.Arena;

/**
 * A spawn of Apep coiled at the edge of a ledge over the void. It never leaves its coil: while the prince is far it
 * lies low, and once he comes within reach it rears up, spits a glob of venom that arcs down where he stands, holds a
 * moment and sinks back, every few seconds while he stays close. Coiled or reared it can be struck; two hits kill it.
 */
public final class ChaosSerpent implements Enemy {
    private static final int MAX_HP = 2, VENOM_DAMAGE = 1;
    private static final float REACH = 440, RISE = 0.45f, UP = 1.0f, LOWER = 0.4f, CYCLE = 2.4f, MAX_DELAY = 0.35f;
    private static final float MOUTH_HEIGHT = 92, MOUTH_AHEAD = 40, WIDTH = 80, COILED = 46, REARED = 124, FLASH_TIME = 0.1f;

    private final Arena arena;
    private final float x, y;
    private final RandomXS128 rng;
    private final Hazards venom = new Hazards();
    private float cycleTime = -1, delay, flash, time, heroX, heroY;
    private int hp = MAX_HP, facing = -1;
    private boolean near, spat;

    /** A serpent coiled with its belly on (x, y), the top of its ledge. */
    public ChaosSerpent(Arena arena, float x, float y, RandomXS128 rng) {
        this.arena = arena;
        this.x = x;
        this.y = y;
        this.rng = rng;
    }

    @Override
    public void track(float heroX, float heroY) {
        this.heroX = heroX;
        this.heroY = heroY;
        boolean nowNear = Math.hypot(heroX - x, heroY - y) <= REACH;
        if (nowNear && !near) delay = rng.nextFloat() * MAX_DELAY;
        near = nowNear;
        facing = heroX >= x ? 1 : -1;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        venom.update(dt, arena);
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
            Venom.spit(venom, x + facing * MOUTH_AHEAD, y + MOUTH_HEIGHT, heroX, heroY, VENOM_DAMAGE);
            spat = true;
        }
        if (cycleTime >= CYCLE) cycleTime = -1;
    }

    /** How far it has reared up out of its coil, 0 (coiled low) to 1 (reared to spit). */
    public float rear() {
        if (cycleTime < 0) return 0;
        if (cycleTime < RISE) return cycleTime / RISE;
        if (cycleTime < RISE + UP) return 1;
        if (cycleTime < RISE + UP + LOWER) return 1 - (cycleTime - RISE - UP) / LOWER;
        return 0;
    }

    /** How wide its jaw gapes around the spit, 0..1. */
    public float spitting() {
        float since = cycleTime - RISE;
        return cycleTime < 0 || since < -0.15f || since > 0.3f ? 0 : 1 - Math.abs(since - 0.05f) / 0.25f;
    }

    @Override
    public Hazards hazards() {
        return venom;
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
        return out.set(x + facing * 10 - WIDTH / 2, y, WIDTH, COILED + (REARED - COILED) * rear());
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
