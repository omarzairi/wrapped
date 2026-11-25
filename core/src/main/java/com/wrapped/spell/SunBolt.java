package com.wrapped.spell;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.HitKind;
import com.wrapped.world.Arena;

import java.util.List;

/** Akh form's slash: a small sun that steers toward the nearest enemy it can hurt. */
public final class SunBolt extends HeroProjectile {
    public static final float SPEED = 1100, TURN_RATE = 9, LIFE = 1.4f, SIZE = 40;
    private final Rectangle scratch = new Rectangle();
    private float angle;

    /** angle is the launch direction in radians (0 = right, PI = left). */
    public SunBolt(float x, float y, float angle) {
        super(x, y, MathUtils.cos(angle) < 0 ? -1 : 1);
        this.angle = angle;
    }

    @Override
    public ProjectileKind kind() {
        return ProjectileKind.SUN_BOLT;
    }

    @Override
    public void update(float dt, List<Enemy> enemies, Arena arena) {
        age += dt;
        if (age >= LIFE) {
            alive = false;
            return;
        }
        Enemy target = nearest(enemies);
        if (target != null) {
            target.hurtbox(scratch);
            float wanted = MathUtils.atan2(scratch.y + scratch.height / 2 - y, scratch.x + scratch.width / 2 - x);
            float diff = wrap(wanted - angle);
            float maxTurn = TURN_RATE * dt;
            angle += MathUtils.clamp(diff, -maxTurn, maxTurn);
        }
        x += MathUtils.cos(angle) * SPEED * dt;
        y += MathUtils.sin(angle) * SPEED * dt;
    }

    private Enemy nearest(List<Enemy> enemies) {
        Enemy best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Enemy e : enemies) {
            if (!e.isTangible()) continue;
            float dx = e.x() - x, dy = e.y() - y, d = dx * dx + dy * dy;
            if (d < bestDistance) {
                bestDistance = d;
                best = e;
            }
        }
        return best;
    }

    private static float wrap(float radians) {
        while (radians > MathUtils.PI) radians -= MathUtils.PI2;
        while (radians < -MathUtils.PI) radians += MathUtils.PI2;
        return radians;
    }

    @Override
    public void onHit(Enemy enemy) {
        super.onHit(enemy);
        alive = false;
    }

    @Override
    public boolean hitbox(Rectangle out) {
        out.set(x - SIZE / 2, y - SIZE / 2, SIZE, SIZE);
        return alive;
    }

    @Override
    public int damage() {
        return 1;
    }

    @Override
    public HitKind hitKind() {
        return HitKind.SUN;
    }

    /** Current flight direction in radians, for drawing the trail. */
    public float angle() {
        return angle;
    }
}
