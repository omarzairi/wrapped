package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * A spit of Apep's venom: the spitter rears back, then throws globs on arcs that come down around the prince's feet,
 * one on him and the rest spread to either side. Apep spits three, Serket's scorpion two from its stinger.
 */
public final class VenomSpit extends TimedPattern {
    private static final int CAST = 1, DAMAGE = 1;
    private static final float SPREAD = 120;
    private final int count;
    private final float mouthAhead, mouthHeight;

    /** count globs from a mouth mouthAhead in front of the body and mouthHeight above its feet. */
    public VenomSpit(int count, float mouthAhead, float mouthHeight) {
        super(0.75f, 0.3f, 0.55f);
        this.count = count;
        this.mouthAhead = mouthAhead;
        this.mouthHeight = mouthHeight;
    }

    @Override
    public String name() {
        return "venom_spit";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != CAST) return;
        float x = boss.x + boss.facing * mouthAhead, y = boss.y + mouthHeight;
        for (int i = 0; i < count; i++) {
            Venom.spit(hazards, x, y, heroX + (i - (count - 1) / 2f) * SPREAD, boss.heroY, DAMAGE);
        }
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
        return phase() == 0 ? Stance.WIND_UP : phase() == CAST ? Stance.CAST : Stance.RECOVER;
    }
}
