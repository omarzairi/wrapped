package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * Apep sinks into the void, out of reach, and rises again at the rising nearest the prince, facing him: the only way
 * the serpent moves.
 */
public final class CoilShift extends TimedPattern {
    private static final int UNDER = 1, RISE = 2;
    private final float[] risings;

    public CoilShift(float[] risings) {
        super(0.35f, 0.6f, 0.45f, 0.3f);
        this.risings = risings.clone();
    }

    @Override
    public String name() {
        return "coil_shift";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase == UNDER) {
            boss.submerged = true;
        } else if (phase == RISE) {
            float best = boss.x;
            for (float r : risings) if (Math.abs(r - heroX) < Math.abs(best - heroX)) best = r;
            boss.x = boss.inside(best, boss.halfWidth);
            boss.face(heroX);
            boss.submerged = false;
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
        return switch (phase()) {
            case 0 -> Stance.WIND_UP;
            case UNDER -> Stance.DIVE;
            case RISE -> Stance.ERUPT;
            default -> Stance.RECOVER;
        };
    }
}
