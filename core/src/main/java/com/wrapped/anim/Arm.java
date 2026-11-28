package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;

/**
 * A puppet's arm: a shoulder and an elbow {@link Joint}, driven together so the forearm trails a fast swing of the
 * shoulder and whips through after it (follow-through), the way a real arm moves rather than a rigid stick.
 */
public final class Arm {
    /** How far the forearm trails, in degrees per degree-per-second of the shoulder's swing, and at most. */
    private static final float DRAG = 0.035f, MAX_DRAG = 22;
    private final Joint shoulder, elbow;

    public Arm(Joint shoulder, Joint elbow) {
        this.shoulder = shoulder;
        this.elbow = elbow;
    }

    public void drive(float shoulderAim, float elbowAim, float dt) {
        shoulder.aim(shoulderAim);
        shoulder.update(dt);
        elbow.aim(elbowAim - MathUtils.clamp(DRAG * shoulder.velocity(), -MAX_DRAG, MAX_DRAG));
        elbow.update(dt);
    }

    public float shoulder() {
        return shoulder.value();
    }

    public float elbow() {
        return elbow.value();
    }
}
