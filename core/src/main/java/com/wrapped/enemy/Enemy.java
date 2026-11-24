package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;

public interface Enemy {
    float x();

    float y();

    boolean isAlive();

    Rectangle hurtbox(Rectangle out);

    int contactDamage();

    /** Applies a hit coming from the given facing direction; returns true if it killed the enemy. */
    boolean takeHit(int damage, int fromFacing);

    void update(float dt);

    /** Seconds of white hit-flash left, for rendering. */
    float flash();
}
