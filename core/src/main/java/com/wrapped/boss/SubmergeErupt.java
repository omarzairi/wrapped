package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Sobek sinks into the black water, glides under the hero, holds still a breath, then erupts. */
public final class SubmergeErupt extends TimedPattern {
    private static final int TRAVEL = 1, ERUPT = 2;
    private static final float TRACK_TIME = 0.2f, TRACK_SPEED = 4800, WIDTH = 200, HEIGHT = 300;

    public SubmergeErupt() {
        super(0.6f, 0.5f, 0.35f);
    }

    @Override
    public String name() {
        return "submerge_erupt";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.submerged = true;
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase >= ERUPT) boss.submerged = false;
    }

    @Override
    protected void tick(int phase, BossBody boss, float heroX, float dt) {
        if (phase != TRAVEL || phaseTime() > TRACK_TIME / speed()) return;
        float dx = heroX - boss.x;
        boss.face(heroX);
        boss.moveBy(Math.signum(dx) * Math.min(Math.abs(dx), TRACK_SPEED * dt));
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != ERUPT) return false;
        out.set(boss.x - WIDTH / 2, boss.y, WIDTH, HEIGHT);
        return true;
    }

    @Override
    public int damage() {
        return 2;
    }

    @Override
    public Stance stance() {
        if (phase() == ERUPT) return Stance.ERUPT;
        boolean lurking = phase() == TRAVEL && phaseTime() > TRACK_TIME / speed();
        return lurking ? Stance.LURK : Stance.DIVE;
    }
}
