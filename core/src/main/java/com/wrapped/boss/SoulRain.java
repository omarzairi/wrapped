package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** Anubis lifts his hands: five judgment marks light across the floor, and the souls of the condemned fall onto them. */
public final class SoulRain extends TimedPattern {
    private static final int FALL = 1;
    private static final float SPACING = 220, MARK_WIDTH = 110, MARK_HEIGHT = 24, DROP_FROM = 560, FALL_SPEED = 720;
    private static final float SOUL_WIDTH = 50, SOUL_HEIGHT = 60, MARGIN = 60;
    private static final int DAMAGE = 1;
    private final float[] targets = new float[5];

    public SoulRain() {
        super(1.0f, 0.3f, 0.7f);
    }

    @Override
    public String name() {
        return "soul_rain";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
    }

    @Override
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
        for (int i = 0; i < targets.length; i++) {
            targets[i] = boss.inside(heroX + (i - 2) * SPACING, MARGIN);
            hazards.spawn("judgment_mark", targets[i], boss.y, 0, MARK_WIDTH, MARK_HEIGHT, 0, length(0), 0);
        }
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != FALL) return;
        for (float x : targets) hazards.spawnFalling("soul_drop", x, boss.y + DROP_FROM, FALL_SPEED, SOUL_WIDTH, SOUL_HEIGHT, DAMAGE);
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
        return phase() == 0 ? Stance.CHANNEL : phase() == FALL ? Stance.CAST : Stance.RECOVER;
    }
}
