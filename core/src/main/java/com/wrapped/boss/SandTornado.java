package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Seth whirls his sceptre and looses a sand tornado that wanders after the prince for a while: keep moving. */
public final class SandTornado extends TimedPattern {
    private static final int LOOSE = 1;
    private static final float AHEAD = 90, START_SPEED = 60, DRIFT = 150, WIDTH = 120, HEIGHT = 260, LIFE = 5;
    private static final int DAMAGE = 1;

    public SandTornado() {
        super(0.7f, 0.3f, 0.6f);
    }

    @Override
    public String name() {
        return "sand_tornado";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != LOOSE) return;
        hazards.spawn("tornado", boss.x + boss.facing * AHEAD, boss.y, boss.facing * START_SPEED, WIDTH, HEIGHT, DAMAGE, LIFE, DRIFT);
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
        return phase() == 0 ? Stance.CHANNEL : phase() == LOOSE ? Stance.CAST : Stance.RECOVER;
    }
}
