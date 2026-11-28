package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * Anubis dissolves into black-and-gold smoke (out of reach), comes back on the far side of the prince from where he
 * stood, facing the prince's back, and sweeps his khopesh through him. Never outside the walls he is held between.
 */
public final class ShadowStep extends TimedPattern {
    private static final int VANISHED = 1, SLASH = 3;
    private static final float BEHIND = 150, REACH = 240, HEIGHT = 190, BACK = 30;

    public ShadowStep() {
        super(0.35f, 0.35f, 0.2f, 0.22f, 0.45f);
    }

    @Override
    public String name() {
        return "shadow_step";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase == VANISHED) {
            boss.submerged = true;
        } else if (phase == VANISHED + 1) {
            float side = boss.x >= heroX ? -1 : 1;
            boss.x = boss.inside(heroX + side * BEHIND, boss.halfWidth);
            if (Math.abs(boss.x - heroX) < 1) boss.x = boss.inside(heroX - side * BEHIND, boss.halfWidth);
            boss.face(heroX);
            boss.submerged = false;
        }
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != SLASH) return false;
        float left = boss.facing > 0 ? boss.x - BACK : boss.x - REACH + BACK;
        out.set(left, boss.y, REACH, HEIGHT);
        return true;
    }

    @Override
    public int damage() {
        return 1;
    }

    @Override
    public Stance stance() {
        return switch (phase()) {
            case 0 -> Stance.WIND_UP;
            case VANISHED -> Stance.DIVE;
            case VANISHED + 1 -> Stance.ERUPT;
            case SLASH -> Stance.SWEEP;
            default -> Stance.RECOVER;
        };
    }
}
