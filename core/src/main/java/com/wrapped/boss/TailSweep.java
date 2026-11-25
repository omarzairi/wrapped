package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Sobek coils, then sweeps his tail low across both sides: jump it. */
public final class TailSweep extends TimedPattern {
    private static final int SWEEP = 1;
    private static final float WIDTH = 520, HEIGHT = 60;

    public TailSweep() {
        super(0.45f, 0.3f, 0.35f);
    }

    @Override
    public String name() {
        return "tail_sweep";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != SWEEP) return false;
        out.set(boss.x - WIDTH / 2, boss.y, WIDTH, HEIGHT);
        return true;
    }

    @Override
    public int damage() {
        return 2;
    }

    @Override
    public Stance stance() {
        return phase() == 0 ? Stance.WIND_UP : phase() == SWEEP ? Stance.SWEEP : Stance.RECOVER;
    }
}
