package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Apep breathes out two orbs of the eclipse, one above the other, that drift after the prince and burn out. */
public final class EclipseOrbs extends TimedPattern {
    private static final int RELEASE = 1, DAMAGE = 1;
    private static final float AHEAD = 90, LOW = 30, STACK = 110, SPEED = 80, SIZE = 64, LIFE = 4.5f, HOMING = 120;

    public EclipseOrbs() {
        super(0.8f, 0.3f, 0.6f);
    }

    @Override
    public String name() {
        return "eclipse_orbs";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != RELEASE) return;
        for (int i = 0; i < 2; i++) {
            hazards.spawn("chaos_orb", boss.x + boss.facing * AHEAD, boss.heroY + LOW + i * STACK, boss.facing * SPEED,
                    SIZE, SIZE, DAMAGE, LIFE, HOMING);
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
        return phase() == 0 ? Stance.CHANNEL : phase() == RELEASE ? Stance.CAST : Stance.RECOVER;
    }
}
