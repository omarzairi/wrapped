package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** The priest raises his ankh-staff, then sweeps it through the space in front of him: back off or jump it. */
public final class StaffSweep extends TimedPattern {
    private static final int SWEEP = 1;
    private static final float REACH = 250, HEIGHT = 150, BEHIND = 20;

    public StaffSweep() {
        super(0.55f, 0.22f, 0.45f);
    }

    @Override
    public String name() {
        return "staff_sweep";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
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
