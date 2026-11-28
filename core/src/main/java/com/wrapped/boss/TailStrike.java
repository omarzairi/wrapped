package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/**
 * Serket's scorpion lifts its tail high over its back while a mark glows where the prince stands (as far as the tail
 * reaches), then plunges the stinger down onto the mark.
 */
public final class TailStrike extends TimedPattern {
    /** How far from its body the stinger can come down. */
    public static final float REACH = 340;
    private static final int STRIKE = 1;
    private static final float MARK_WIDTH = 100, MARK_HEIGHT = 20, STING_WIDTH = 100, STING_HEIGHT = 200;
    private float markX;

    public TailStrike() {
        super(0.8f, 0.18f, 0.5f);
    }

    @Override
    public String name() {
        return "tail_strike";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
        markX = Math.max(boss.x - REACH, Math.min(boss.x + REACH, heroX));
    }

    @Override
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
        hazards.spawn("sting_mark", markX, boss.y, 0, MARK_WIDTH, MARK_HEIGHT, 0, length(0) + length(STRIKE), 0);
    }

    /** Where the stinger comes down. */
    public float markX() {
        return markX;
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        if (phase() != STRIKE) return false;
        out.set(markX - STING_WIDTH / 2, boss.y, STING_WIDTH, STING_HEIGHT);
        return true;
    }

    @Override
    public int damage() {
        return 1;
    }

    @Override
    public Stance stance() {
        return phase() == 0 ? Stance.WIND_UP : phase() == STRIKE ? Stance.SWEEP : Stance.RECOVER;
    }
}
