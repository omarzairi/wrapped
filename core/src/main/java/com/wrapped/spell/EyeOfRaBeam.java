package com.wrapped.spell;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/**
 * The Akh finisher: a beam that sweeps out from the prince across the whole screen and hits every enemy once.
 * Its reach covers the full screen height (720) around the prince, so nothing on screen escapes it.
 */
public final class EyeOfRaBeam extends HeroProjectile {
    public static final float MAX_HALF_WIDTH = 720, GROW_TIME = 0.3f, LIFE = 0.9f, VERTICAL_REACH = 400;

    public EyeOfRaBeam(float x, float y) {
        super(x, y, 1);
    }

    @Override
    public ProjectileKind kind() {
        return ProjectileKind.EYE_OF_RA;
    }

    @Override
    public void update(float dt, List<Enemy> enemies, Arena arena) {
        age += dt;
        if (age >= LIFE) alive = false;
    }

    /** Current reach to each side of the prince. */
    public float halfWidth() {
        return MAX_HALF_WIDTH * Math.min(1, age / GROW_TIME);
    }

    @Override
    public boolean hitbox(Rectangle out) {
        float half = halfWidth();
        out.set(x - half, y - VERTICAL_REACH, half * 2, VERTICAL_REACH * 2);
        return alive;
    }

    @Override
    public int damage() {
        return 6;
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SUN;
    }
}
