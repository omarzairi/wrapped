package com.wrapped.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Water thrown up where a swimmer breaks the surface: one burst the moment it rises, fading over a fixed time. */
public final class SurfaceBursts {
    /** One burst; progress runs 0..1 over its life. */
    public static final class Burst {
        private final float x, y;
        private float age;
        private final float life;

        private Burst(float x, float y, float life) {
            this.x = x;
            this.y = y;
            this.life = life;
        }

        public float x() {
            return x;
        }

        public float y() {
            return y;
        }

        public float progress() {
            return age / life;
        }
    }

    private final float life;
    private final List<Burst> bursts = new ArrayList<>();
    private boolean wasUnder;

    public SurfaceBursts(float life) {
        this.life = life;
    }

    /** Called every frame with whether the swimmer is under water; a change from under to above starts a burst at (x, y). */
    public void track(boolean underwater, float x, float y) {
        if (wasUnder && !underwater) bursts.add(new Burst(x, y, life));
        wasUnder = underwater;
    }

    public void update(float dt) {
        for (int i = bursts.size() - 1; i >= 0; i--) {
            Burst b = bursts.get(i);
            b.age += dt;
            if (b.age >= b.life) bursts.remove(i);
        }
    }

    public void forEach(Consumer<Burst> action) {
        bursts.forEach(action);
    }
}
