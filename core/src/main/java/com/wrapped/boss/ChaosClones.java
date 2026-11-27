package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * Seth splits off two shades of himself, one either side of the prince; they gather, then rush through the spot
 * where he stood and on past it. Jump them or dash through.
 */
public final class ChaosClones extends TimedPattern {
    private static final int RUSH = 1;
    private static final float OFFSET = 340, SPEED = 620, WIDTH = 90, HEIGHT = 220, MARGIN = 60;
    private static final int DAMAGE = 1;
    private float target, left, right;

    public ChaosClones() {
        super(0.85f, 1.1f, 0.4f);
    }

    @Override
    public String name() {
        return "chaos_clones";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
        target = heroX;
        left = boss.inside(heroX - OFFSET, MARGIN);
        right = boss.inside(heroX + OFFSET, MARGIN);
        hazards.spawn("clone", left, boss.y, 0, WIDTH, HEIGHT, 0, length(0), 0);
        hazards.spawn("clone", right, boss.y, 0, WIDTH, HEIGHT, 0, length(0), 0);
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != RUSH) return;
        hazards.spawn("clone", left, boss.y, Math.signum(target - left) * SPEED, WIDTH, HEIGHT, DAMAGE, length(RUSH), 0);
        hazards.spawn("clone", right, boss.y, Math.signum(target - right) * SPEED, WIDTH, HEIGHT, DAMAGE, length(RUSH), 0);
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
        return phase() == 0 ? Stance.SUMMON : phase() == RUSH ? Stance.CAST : Stance.RECOVER;
    }
}
