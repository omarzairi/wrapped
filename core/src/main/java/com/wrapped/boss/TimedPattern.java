package com.wrapped.boss;

/** Base for attacks made of back-to-back timed phases; phase 0 is the telegraph. Durations shrink with the boss's speed multiplier. */
abstract class TimedPattern implements AttackPattern {
    private final float[] durations;
    private float elapsed, speed = 1;
    private int phase;
    private boolean begun;

    protected TimedPattern(float... durations) {
        this.durations = durations;
    }

    @Override
    public final void start(BossBody boss, float heroX) {
        elapsed = 0;
        phase = 0;
        speed = boss.speedMultiplier;
        begun = false;
        onStart(boss, heroX);
    }

    @Override
    public final boolean update(BossBody boss, float heroX, float dt, Hazards hazards) {
        if (phase >= durations.length) return true;
        if (!begun) {
            begun = true;
            onBegin(boss, heroX, hazards);
        }
        elapsed += dt;
        while (phase < durations.length && elapsed >= length(phase)) {
            elapsed -= length(phase);
            phase++;
            onPhase(phase, boss, heroX, hazards);
        }
        if (phase >= durations.length) return true;
        tick(phase, boss, heroX, dt);
        return false;
    }

    @Override
    public float telegraph() {
        return phase == 0 ? Math.min(1, elapsed / length(0)) : 0;
    }

    protected final int phase() {
        return phase;
    }

    /** Seconds spent in the current phase. */
    protected final float phaseTime() {
        return elapsed;
    }

    protected final float speed() {
        return speed;
    }

    protected final float length(int phase) {
        return durations[phase] / speed;
    }

    protected void onStart(BossBody boss, float heroX) {
    }

    /** Called once, on the attack's first update, so a telegraph can lay its marks among the hazards. */
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
    }

    /** Called once when the pattern enters a phase; phase == count of phases means it just finished. */
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
    }

    protected void tick(int phase, BossBody boss, float heroX, float dt) {
    }
}
