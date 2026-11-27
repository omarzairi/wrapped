package com.wrapped.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards;
import com.wrapped.world.Arena;

/**
 * A hooded ghost of sand. It hovers level with the prince, out of slash reach, winds up and throws a sand orb at
 * him, then comes apart into sand (it cannot be struck while it is) and gathers again on his other side. A spirit:
 * it drifts through terrain but never leaves the room. Two hits kill it.
 */
public final class SandWraith implements Enemy {
    private static final int MAX_HP = 2, ORB_DAMAGE = 1;
    private static final float WIDTH = 80, HEIGHT = 130, HOVER_GAP = 260, HOVER_HEIGHT = 50, MARGIN = 60;
    private static final float DRIFT_SPEED = 170, SLIP_SPEED = 700, BOB = 10, BOB_HZ = 2.4f, MAX_START_DELAY = 0.4f;
    private static final float WIND_UP_AT = 0.8f, THROW_AT = 1.3f, VISIBLE = 2.4f, FADE = 0.35f, HIDDEN = 0.9f;
    private static final float CYCLE = VISIBLE + FADE + HIDDEN + FADE;
    private static final float ORB_SPEED = 320, ORB_SIZE = 34, ORB_HEIGHT = 10, HAND_AHEAD = 36;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 220, KNOCK_DECAY = 8;

    private final Arena arena;
    private final Hazards orbs = new Hazards();
    private float baseX, baseY, heroX, heroY, cycleTime, knockVx, flash, time;
    private int hp = MAX_HP, facing = -1, side;
    private boolean thrown;

    public SandWraith(Arena arena, float x, float y, RandomXS128 rng) {
        this.arena = arena;
        this.baseX = x;
        this.baseY = y;
        this.heroX = x;
        this.heroY = y;
        this.cycleTime = -rng.nextFloat() * MAX_START_DELAY;
    }

    @Override
    public void track(float heroX, float heroY) {
        if (side == 0) side = baseX >= heroX ? 1 : -1;
        this.heroX = heroX;
        this.heroY = heroY;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        orbs.update(dt, arena);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        float before = cycleTime;
        cycleTime += dt;
        if (before < VISIBLE + FADE && cycleTime >= VISIBLE + FADE) side = -side;
        if (cycleTime >= CYCLE) {
            cycleTime -= CYCLE;
            thrown = false;
        }
        if (visible()) facing = heroX >= baseX ? 1 : -1;
        if (!thrown && cycleTime >= THROW_AT) {
            orbs.spawn(baseX + facing * HAND_AHEAD, y() + ORB_HEIGHT, facing * ORB_SPEED, ORB_SIZE, ORB_SIZE, ORB_DAMAGE);
            thrown = true;
        }
        drift(dt);
    }

    /** Moves toward its hover spot beside the prince: slowly while seen, fast while it is only sand. */
    private void drift(float dt) {
        if (side == 0) side = 1;
        float targetX = heroX + side * HOVER_GAP;
        if (targetX < MARGIN || targetX > arena.width() - MARGIN) {
            side = -side;
            targetX = heroX + side * HOVER_GAP;
        }
        float targetY = heroY + HOVER_HEIGHT, dx = targetX - baseX, dy = targetY - baseY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy), speed = cycleTime < VISIBLE + FADE ? DRIFT_SPEED : SLIP_SPEED;
        if (dist > 1) {
            float step = Math.min(dist, speed * dt);
            baseX += dx / dist * step;
            baseY += dy / dist * step;
        }
        baseX += knockVx * dt;
        baseX = MathUtils.clamp(baseX, MARGIN, arena.width() - MARGIN);
        baseY = MathUtils.clamp(baseY, 0, arena.height() - HEIGHT);
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
    }

    private boolean visible() {
        return cycleTime < VISIBLE;
    }

    /** How solid it is, 0 (scattered sand) to 1 (whole), for drawing and for whether a blade can find it. */
    public float opacity() {
        if (cycleTime < VISIBLE) return 1;
        if (cycleTime < VISIBLE + FADE) return 1 - (cycleTime - VISIBLE) / FADE;
        if (cycleTime < VISIBLE + FADE + HIDDEN) return 0;
        return (cycleTime - VISIBLE - FADE - HIDDEN) / FADE;
    }

    /** How far through the wind-up before a throw, 0..1; 0 at all other times. */
    public float casting() {
        if (thrown || cycleTime < WIND_UP_AT || cycleTime >= THROW_AT) return 0;
        return (cycleTime - WIND_UP_AT) / (THROW_AT - WIND_UP_AT);
    }

    @Override
    public boolean isTangible() {
        return isAlive() && opacity() > 0.5f;
    }

    @Override
    public Hazards hazards() {
        return orbs;
    }

    @Override
    public float x() {
        return baseX;
    }

    /** The bottom of its body, bobbing gently. */
    @Override
    public float y() {
        return baseY + MathUtils.sin(time * BOB_HZ * MathUtils.PI2 / 2) * BOB;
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
        return out.set(baseX - WIDTH / 2, y(), WIDTH, HEIGHT);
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
        knockVx = fromFacing * KNOCK_SPEED;
        return hp == 0;
    }

    @Override
    public float flash() {
        return flash;
    }
}
