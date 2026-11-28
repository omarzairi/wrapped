package com.wrapped.spell;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.GameConfig;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/**
 * The Akh finisher: a beam that sweeps out from the prince to both edges of the visible screen and hits every
 * enemy on it once. Its vertical reach covers the full screen height (720) around the prince.
 */
public final class EyeOfRaBeam extends HeroProjectile {
    public static final float GROW_TIME = 0.3f, LIFE = 0.9f, VERTICAL_REACH = 400;
    /** Extra reach past each screen edge, covering the camera's lookahead and lag. */
    public static final float SCREEN_MARGIN = 160;

    private static final int DAMAGE = 6;

    private final float left, right, power;

    /** A beam from the prince at x that reaches out to left and right, its height and damage scaled by power. */
    public EyeOfRaBeam(float x, float y, float left, float right, float power) {
        super(x, y, 1);
        this.left = Math.min(left, x);
        this.right = Math.max(right, x);
        this.power = power;
    }

    /**
     * A beam spanning the window the camera shows around the prince. The camera follows him but stops at the
     * arena's ends, so the window is centred on him clamped half a screen from each end, never on him alone.
     */
    public static EyeOfRaBeam across(Arena arena, float x, float y, float power) {
        float half = GameConfig.VIRTUAL_WIDTH / 2;
        float centre = arena.width() <= 2 * half ? arena.width() / 2 : MathUtils.clamp(x, half, arena.width() - half);
        return new EyeOfRaBeam(x, y, centre - half - SCREEN_MARGIN, centre + half + SCREEN_MARGIN, power);
    }

    /** How much bigger than the bare beam this one is (the Eye of Ra makes it 1.5). */
    public float power() {
        return power;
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

    private float growth() {
        return Math.min(1, age / GROW_TIME);
    }

    /** Where the beam currently ends on the left; it sweeps out from the prince. */
    public float leftEdge() {
        return x - (x - left) * growth();
    }

    /** Where the beam currently ends on the right. */
    public float rightEdge() {
        return x + (right - x) * growth();
    }

    @Override
    public boolean hitbox(Rectangle out) {
        float from = leftEdge();
        float reach = VERTICAL_REACH * power;
        out.set(from, y - reach, rightEdge() - from, reach * 2);
        return alive;
    }

    @Override
    public int damage() {
        return Math.round(DAMAGE * power);
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SUN;
    }
}
