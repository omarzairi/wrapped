package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Sobek slams the water and sends a wave rolling out to each side. */
public final class WaterWave extends TimedPattern {
    private static final int RECOVER = 1;
    private static final float WAVE_SPEED = 420, WAVE_WIDTH = 70, WAVE_HEIGHT = 60;
    private static final int WAVE_DAMAGE = 1;

    public WaterWave() {
        super(0.5f, 0.6f);
    }

    @Override
    public String name() {
        return "water_wave";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != RECOVER) return;
        hazards.spawn(boss.x, boss.y, -WAVE_SPEED, WAVE_WIDTH, WAVE_HEIGHT, WAVE_DAMAGE);
        hazards.spawn(boss.x, boss.y, WAVE_SPEED, WAVE_WIDTH, WAVE_HEIGHT, WAVE_DAMAGE);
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
        return phase() == 0 ? Stance.WIND_UP : Stance.RECOVER;
    }
}
