package com.wrapped.spell;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/** Akh form's spell: a spear of sunlight that crosses the screen and pierces everything in its path. */
public final class SunLance extends HeroProjectile {
    public static final float SPEED = 1700, LENGTH = 280, THICKNESS = 40, LIFE = 1.5f;

    public SunLance(float x, float y, int facing) {
        super(x, y, facing);
    }

    @Override
    public ProjectileKind kind() {
        return ProjectileKind.SUN_LANCE;
    }

    @Override
    public void update(float dt, List<Enemy> enemies, Arena arena) {
        age += dt;
        x += facing * SPEED * dt;
        if (age >= LIFE) alive = false;
    }

    @Override
    public boolean hitbox(Rectangle out) {
        out.set(x - LENGTH / 2, y - THICKNESS / 2, LENGTH, THICKNESS);
        return alive;
    }

    @Override
    public int damage() {
        return 3;
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SUN;
    }
}
