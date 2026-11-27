package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards;

public interface Enemy {
    float x();

    float y();

    boolean isAlive();

    /** True for enemies that come back after dying (training dummies): they stay on the field and never count as cleared. */
    default boolean respawns() {
        return false;
    }

    /** True when the enemy can be slashed and can touch the hero; false while dead or out of reach (a submerged boss). */
    default boolean isTangible() {
        return isAlive();
    }

    Rectangle hurtbox(Rectangle out);

    int contactDamage();

    /**
     * True when a blow from an attacker facing fromFacing (from above for a pogo) is turned aside by a shield and
     * does no harm. Enemies without a shield keep the default.
     */
    default boolean blocks(int fromFacing, boolean fromAbove) {
        return false;
    }

    /** Applies a hit coming from the given facing direction; returns true if it killed the enemy. */
    boolean takeHit(int damage, int fromFacing);

    /** Tells the enemy where the hero is; called each frame before {@link #update}. Enemies that ignore the hero keep the default. */
    default void track(float heroX, float heroY) {
    }

    void update(float dt);

    /** What this enemy has thrown that still flies (a boss's waves, a lurker's bolts); null for enemies that throw nothing. */
    default Hazards hazards() {
        return null;
    }

    /** Seconds of white hit-flash left, for rendering. */
    float flash();
}
