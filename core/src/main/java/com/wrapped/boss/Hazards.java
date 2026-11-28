package com.wrapped.boss;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Damage zones a boss or minion leaves behind: water waves and bolts, lightning, tornados. Positions are center-x,
 * bottom-y. A hazard can be timed (it ends after its life), homing (it drifts toward a target at its homing speed)
 * and harmless (damage 0: a telegraph mark that only shows where a strike will land). Its kind names its look.
 * An arc falls under its own gravity and bursts where it lands (on the ground, a ledge or a wall), leaving a
 * harmless splash of its splash kind; nothing is kept once it has fallen below the room.
 */
public final class Hazards {
    /** How quickly a homing hazard turns toward its target, in px/s per second. */
    private static final float HOMING_TURN = 220;
    /** Hazards that fall this far below the room's floor line are gone (the void has no bottom). */
    private static final float BELOW_ROOM = -400, SPLASH_LIFE = 0.45f, SPLASH_WIDTH = 1.6f;

    /** One hazard; read-only outside this class. */
    public static final class Hazard {
        private float x, y, vx, vy, age, gravity;
        private String splash;
        private final float width, height, life, homing;
        private final int damage;
        private final String kind;

        private Hazard(String kind, float x, float y, float vx, float width, float height, int damage, float life, float homing) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.width = width;
            this.height = height;
            this.damage = damage;
            this.life = life;
            this.homing = homing;
        }

        public String kind() {
            return kind;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
        }

        /** Vertical speed: negative for something falling, 0 for everything that flies level. */
        public float vy() {
            return vy;
        }

        public float vx() {
            return vx;
        }

        public float width() {
            return width;
        }

        public float height() {
            return height;
        }

        public float age() {
            return age;
        }

        /** Seconds it lasts, or 0 for one that lasts until it leaves the room or hits a wall. */
        public float life() {
            return life;
        }

        public int damage() {
            return damage;
        }

        /** True for a telegraph mark: drawn, never hurts. */
        public boolean harmless() {
            return damage <= 0;
        }
    }

    private final List<Hazard> hazards = new ArrayList<>();
    private final Rectangle scratch = new Rectangle();

    /** An untimed water wave or bolt flying at vx. */
    public void spawn(float x, float y, float vx, float width, float height, int damage) {
        spawn("wave", x, y, vx, width, height, damage, 0, 0);
    }

    /** A hazard of the given kind; life 0 lasts until it leaves the room, homing 0 flies straight. */
    public Hazard spawn(String kind, float x, float y, float vx, float width, float height, int damage, float life, float homing) {
        Hazard h = new Hazard(kind, x, y, vx, width, height, damage, life, homing);
        hazards.add(h);
        return h;
    }

    /**
     * A thrown thing on an arc: launched at (vx, vy), pulled down by gravity (px/s²), bursting where it lands and
     * leaving a harmless splash of splashKind there (null for none).
     */
    public Hazard spawnArc(String kind, float x, float y, float vx, float vy, float gravity, float width, float height, int damage,
                           String splashKind) {
        Hazard h = spawn(kind, x, y, vx, width, height, damage, 0, 0);
        h.vy = vy;
        h.gravity = gravity;
        h.splash = splashKind;
        return h;
    }

    /** Something dropping from above at fallSpeed (px/s, positive) until it strikes the ground. */
    public Hazard spawnFalling(String kind, float x, float y, float fallSpeed, float width, float height, int damage) {
        Hazard h = spawn(kind, x, y, 0, width, height, damage, 0, 0);
        h.vy = -fallSpeed;
        return h;
    }

    /** Moves every hazard and drops those whose time is up, whose center left the arena or that ran into a wall or the ground. */
    public void update(float dt, Arena arena) {
        update(dt, arena, Float.NaN);
    }

    /** As {@link #update(float, Arena)}, with homing hazards turning toward targetX (NaN: no target). */
    public void update(float dt, Arena arena, float targetX) {
        for (int i = hazards.size() - 1; i >= 0; i--) {
            Hazard h = hazards.get(i);
            if (h.homing > 0 && !Float.isNaN(targetX)) {
                float want = Math.signum(targetX - h.x) * h.homing;
                h.vx += MathUtils.clamp(want - h.vx, -HOMING_TURN * dt, HOMING_TURN * dt);
            }
            float ground = h.gravity > 0 ? arena.groundBelow(h.x, h.y) : Float.NEGATIVE_INFINITY;
            h.vy -= h.gravity * dt;
            h.x += h.vx * dt;
            h.y += h.vy * dt;
            h.age += dt;
            boolean expired = h.life > 0 && h.age >= h.life;
            boolean outside = h.x < arena.minX() || h.x > arena.maxX() || h.y < BELOW_ROOM;
            boolean landed = h.gravity > 0 && h.vy < 0 && h.y <= ground;
            boolean walled = (h.vx != 0 && arena.solidAt(h.x, h.y + h.height / 2)) || (h.vy < 0 && arena.solidAt(h.x, h.y));
            if (expired || outside || walled || landed) {
                hazards.remove(i);
                if (h.splash != null && (landed || walled)) {
                    spawn(h.splash, h.x, landed ? ground : h.y, 0, h.width * SPLASH_WIDTH, h.height, 0, SPLASH_LIFE, 0);
                }
            }
        }
    }

    /** Calls onHit with the damage of each harmful hazard overlapping the area. */
    public void forEachOverlap(Rectangle area, IntConsumer onHit) {
        for (Hazard h : hazards) {
            if (!h.harmless() && box(h).overlaps(area)) onHit.accept(h.damage);
        }
    }

    /** The first harmful hazard overlapping the area, or null. */
    public Hazard firstOverlap(Rectangle area) {
        for (Hazard h : hazards) {
            if (!h.harmless() && box(h).overlaps(area)) return h;
        }
        return null;
    }

    private Rectangle box(Hazard h) {
        return scratch.set(h.x - h.width / 2, h.y, h.width, h.height);
    }

    public void forEach(Consumer<Hazard> action) {
        hazards.forEach(action);
    }

    public int count() {
        return hazards.size();
    }

    public void clear() {
        hazards.clear();
    }
}
