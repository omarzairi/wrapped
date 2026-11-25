package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Moving damage zones a boss leaves behind (water waves). Positions are center-x, bottom-y. */
public final class Hazards {
    /** One hazard; read-only outside this class. */
    public static final class Hazard {
        private float x;
        private final float y, vx, width, height;
        private final int damage;
        private float age;

        private Hazard(float x, float y, float vx, float width, float height, int damage) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.width = width;
            this.height = height;
            this.damage = damage;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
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

        public int damage() {
            return damage;
        }
    }

    private final List<Hazard> hazards = new ArrayList<>();
    private final Rectangle scratch = new Rectangle();

    public void spawn(float x, float y, float vx, float width, float height, int damage) {
        hazards.add(new Hazard(x, y, vx, width, height, damage));
    }

    /** Moves every hazard and drops those whose center left the arena or ran into a wall. */
    public void update(float dt, Arena arena) {
        for (int i = hazards.size() - 1; i >= 0; i--) {
            Hazard h = hazards.get(i);
            h.x += h.vx * dt;
            h.age += dt;
            boolean gone = h.x < arena.minX() || h.x > arena.maxX() || arena.solidAt(h.x, h.y + h.height / 2);
            if (gone) hazards.remove(i);
        }
    }

    /** Calls onHit with the damage of each hazard overlapping the area. */
    public void forEachOverlap(Rectangle area, IntConsumer onHit) {
        for (Hazard h : hazards) {
            scratch.set(h.x - h.width / 2, h.y, h.width, h.height);
            if (scratch.overlaps(area)) onHit.accept(h.damage);
        }
    }

    /** The first hazard overlapping the area, or null. */
    public Hazard firstOverlap(Rectangle area) {
        for (Hazard h : hazards) {
            scratch.set(h.x - h.width / 2, h.y, h.width, h.height);
            if (scratch.overlaps(area)) return h;
        }
        return null;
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
