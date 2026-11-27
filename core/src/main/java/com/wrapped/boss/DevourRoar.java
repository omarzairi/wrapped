package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Ammit rears and roars: a shockwave runs along the floor both ways from her feet. Low enough to jump. */
public final class DevourRoar extends TimedPattern {
    private static final int ROAR = 1;
    private static final float SPEED = 520, WIDTH = 70, HEIGHT = 90, LIFE = 2.5f;
    private static final int DAMAGE = 1;

    public DevourRoar() {
        super(0.7f, 0.25f, 0.5f);
    }

    @Override
    public String name() {
        return "devour_roar";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != ROAR) return;
        hazards.spawn("roar", boss.x, boss.y, -SPEED, WIDTH, HEIGHT, DAMAGE, LIFE, 0);
        hazards.spawn("roar", boss.x, boss.y, SPEED, WIDTH, HEIGHT, DAMAGE, LIFE, 0);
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
        return phase() == 0 ? Stance.WIND_UP : phase() == ROAR ? Stance.CAST : Stance.RECOVER;
    }
}
