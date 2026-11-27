package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Anubis gathers soul-fire into a spear and hurls it at the prince at chest height: jump it or dash through. */
public final class SoulLance extends TimedPattern {
    private static final int THROW = 1;
    private static final float SPEED = 700, WIDTH = 120, HEIGHT = 30, CHEST = 110, AHEAD = 70;
    private static final int DAMAGE = 1;

    public SoulLance() {
        super(0.6f, 0.15f, 0.5f);
    }

    @Override
    public String name() {
        return "soul_lance";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != THROW) return;
        boss.face(heroX);
        hazards.spawn("lance", boss.x + boss.facing * AHEAD, boss.y + CHEST, boss.facing * SPEED, WIDTH, HEIGHT, DAMAGE, 0, 0);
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
        return phase() == 0 ? Stance.CHANNEL : phase() == THROW ? Stance.CAST : Stance.RECOVER;
    }
}
