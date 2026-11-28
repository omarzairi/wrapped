package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Anubis strikes the floor and two ushabti soldiers step out of it, one either side of him. */
public final class SummonUshabti extends TimedPattern {
    private static final int CALL = 1;
    private static final float SPREAD = 260;

    public SummonUshabti() {
        super(0.7f, 0.1f, 0.6f);
    }

    @Override
    public String name() {
        return "summon_ushabti";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != CALL) return;
        boss.summon("ushabti", boss.inside(boss.x - SPREAD, 60), boss.y);
        boss.summon("ushabti", boss.inside(boss.x + SPREAD, 60), boss.y);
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
        return phase() == 0 ? Stance.SUMMON : phase() == CALL ? Stance.CAST : Stance.RECOVER;
    }
}
