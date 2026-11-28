package com.wrapped.anim;

/**
 * One joint of a puppet: an angle that springs toward where it is aimed but can never bend past what a shoulder,
 * elbow or wrist can. Aims outside the range settle at the limit, and an overshoot stops there instead of carrying
 * on, so a limb never swings through the body or folds backwards. Its speed lets a child joint trail it.
 */
public final class Joint {
    private final float min, max, stiffness, damping;
    private float value, velocity, target;

    public Joint(float rest, float min, float max, float stiffness, float damping) {
        this.min = min;
        this.max = max;
        this.stiffness = stiffness;
        this.damping = damping;
        this.value = this.target = clamp(rest);
    }

    public void aim(float angle) {
        target = clamp(angle);
    }

    public void update(float dt) {
        if (dt <= 0) return;
        velocity += ((target - value) * stiffness - velocity * damping) * dt;
        value += velocity * dt;
        if (value < min || value > max) {
            value = clamp(value);
            velocity = 0;
        }
    }

    public float value() {
        return value;
    }

    /** Degrees per second, negative while it swings toward its minimum. */
    public float velocity() {
        return velocity;
    }

    private float clamp(float angle) {
        return Math.max(min, Math.min(max, angle));
    }
}
