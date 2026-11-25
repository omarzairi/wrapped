package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** One boss attack (Strategy pattern): the boss phase picks which pattern runs; each runs on simulation time. */
public interface AttackPattern {
    String name();

    void start(BossBody boss, float heroX);

    /** Advances the attack; returns true when it has finished. */
    boolean update(BossBody boss, float heroX, float dt, Hazards hazards);

    /** Fills out with the area that hurts the hero right now; false when nothing does. */
    boolean hitbox(BossBody boss, Rectangle out);

    int damage();

    /** Wind-up progress 0..1 while the attack is being telegraphed, 0 otherwise. */
    float telegraph();

    /** The body language of the current moment, for animation and effects. */
    Stance stance();
}
