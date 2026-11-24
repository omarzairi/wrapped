package com.wrapped.anim;

/** Damped spring: values overshoot a little and settle, which makes squash and lean feel alive. */
public final class Spring {
    private final float stiffness, damping;
    private float value, velocity, target;

    public Spring(float initial, float stiffness, float damping) {
        this.value = this.target = initial;
        this.stiffness = stiffness;
        this.damping = damping;
    }

    public void update(float dt) {
        if (dt <= 0) return;
        velocity += ((target - value) * stiffness - velocity * damping) * dt;
        value += velocity * dt;
    }

    public float value() {
        return value;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    /** Snaps the value (not the target), so the spring springs back from it. */
    public void kick(float value) {
        this.value = value;
    }
}
