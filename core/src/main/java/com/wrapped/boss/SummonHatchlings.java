package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** The priest lifts his staff and calls two hatchlings out of the water, one on each side of him. */
public final class SummonHatchlings extends TimedPattern {
    private static final int CALL = 1;
    private static final float SPREAD = 170;

    public SummonHatchlings() {
        super(0.7f, 0.5f);
    }

    @Override
    public String name() {
        return "summon_hatchlings";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != CALL) return;
        boss.summon("hatchling", boss.x - SPREAD, boss.y);
        boss.summon("hatchling", boss.x + SPREAD, boss.y);
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        return false;
    }

    @Override
    public int damage() {
        return 0;
    }

    @Override
    public Stance stance() {
        return phase() == 0 ? Stance.WIND_UP : Stance.RECOVER;
    }
}
