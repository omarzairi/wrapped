package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * Seth raises his sceptre to the storm: three chaos sigils light up on the ground, one under the prince and one
 * either side of him, and a moment later red lightning falls on each. Step off the sigil under you.
 */
public final class LightningColumns extends TimedPattern {
    private static final int STRIKE = 1;
    private static final float SPACING = 260, SIGIL_WIDTH = 140, SIGIL_HEIGHT = 30, BOLT_WIDTH = 70, BOLT_HEIGHT = 620, MARGIN = 60;
    private static final int DAMAGE = 1;
    private final float[] targets = new float[3];

    public LightningColumns() {
        super(0.9f, 0.35f, 0.5f);
    }

    @Override
    public String name() {
        return "lightning_columns";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
        targets[0] = boss.inside(heroX, MARGIN);
        targets[1] = boss.inside(heroX - SPACING, MARGIN);
        targets[2] = boss.inside(heroX + SPACING, MARGIN);
        for (float x : targets) hazards.spawn("sigil", x, boss.y, 0, SIGIL_WIDTH, SIGIL_HEIGHT, 0, length(0), 0);
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != STRIKE) return;
        for (float x : targets) hazards.spawn("lightning", x, boss.y, 0, BOLT_WIDTH, BOLT_HEIGHT, DAMAGE, length(STRIKE), 0);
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
        return phase() == 0 ? Stance.CHANNEL : phase() == STRIKE ? Stance.CAST : Stance.RECOVER;
    }
}
