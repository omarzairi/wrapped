package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Seth lifts his was-sceptre high, then steps in and sweeps it wide through the space in front of him. */
public final class ScepterSweep extends TimedPattern {
    private static final int SWEEP = 1;
    private static final float REACH = 300, HEIGHT = 200, BEHIND = 30, STEP_SPEED = 260;

    public ScepterSweep() {
        super(0.6f, 0.25f, 0.5f);
    }

    @Override
    public String name() {
        return "scepter_sweep";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void tick(int phase, BossBody boss, float heroX, float dt) {
        if (phase == SWEEP) boss.moveBy(boss.facing * STEP_SPEED * speed() * dt);
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != SWEEP) return false;
        float left = boss.facing > 0 ? boss.x - BEHIND : boss.x - REACH + BEHIND;
        out.set(left, boss.y, REACH, HEIGHT);
        return true;
    }

    @Override
    public int damage() {
        return 1;
    }

    @Override
    public Stance stance() {
        return phase() == 0 ? Stance.WIND_UP : phase() == SWEEP ? Stance.SWEEP : Stance.RECOVER;
    }
}
