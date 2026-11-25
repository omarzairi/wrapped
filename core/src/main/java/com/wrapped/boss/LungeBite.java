package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Sobek rears back, then lunges jaws-first across the arena. */
public final class LungeBite extends TimedPattern {
    private static final int TELEGRAPH = 0, DASH = 1;
    private static final float DASH_SPEED = 950;

    public LungeBite() {
        super(0.55f, 0.35f, 0.4f);
    }

    @Override
    public String name() {
        return "lunge_bite";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        boss.vx = phase == DASH ? boss.facing * DASH_SPEED * speed() : 0;
    }

    @Override
    protected void tick(int phase, BossBody boss, float heroX, float dt) {
        if (phase == DASH) boss.moveBy(boss.vx * dt);
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != DASH) return false;
        float jawX = boss.facing > 0 ? boss.x + boss.halfWidth - 20 : boss.x - boss.halfWidth - 100;
        out.set(jawX, boss.y + 60, 120, 90);
        return true;
    }

    @Override
    public int damage() {
        return 2;
    }

    @Override
    public Stance stance() {
        return phase() == TELEGRAPH ? Stance.WIND_UP : phase() == DASH ? Stance.LUNGE : Stance.RECOVER;
    }
}
