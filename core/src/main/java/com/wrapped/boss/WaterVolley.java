package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** The priest draws water up through his staff and throws three bolts at the hero, low, high, low. */
public final class WaterVolley extends TimedPattern {
    private static final int FIRST = 1, LAST = 3;
    private static final float SPEED = 360, WIDTH = 36, HEIGHT = 26, AHEAD = 60;
    private static final float[] HEIGHTS = {30, 110, 30};
    private static final int DAMAGE = 1;

    public WaterVolley() {
        super(0.6f, 0.22f, 0.22f, 0.22f, 0.4f);
    }

    @Override
    public String name() {
        return "water_volley";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase < FIRST || phase > LAST) return;
        boss.face(heroX);
        hazards.spawn(boss.x + boss.facing * AHEAD, boss.y + HEIGHTS[phase - FIRST], boss.facing * SPEED, WIDTH, HEIGHT, DAMAGE);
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
        return phase() == 0 ? Stance.WIND_UP : phase() <= LAST ? Stance.LUNGE : Stance.RECOVER;
    }
}
