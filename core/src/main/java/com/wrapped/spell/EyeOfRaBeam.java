package com.wrapped.spell;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/** The Akh finisher: a beam that sweeps out from the prince across the whole screen and hits every enemy once. */
public final class EyeOfRaBeam extends HeroProjectile {
    public static final float MAX_HALF_WIDTH = 720, GROW_TIME = 0.3f, LIFE = 0.9f, HEIGHT = 300, BELOW = 40;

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
        out.set(x - half, y - BELOW, half * 2, HEIGHT);
        return alive;
    }

    @Override
    public int damage() {
        return 8;
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SUN;
    }
}
