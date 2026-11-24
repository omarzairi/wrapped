package com.wrapped.fx;

import com.badlogic.gdx.utils.Array;

/** The lights alive this frame. Rebuilt every frame, then rendered into the light map. */
public final class LightField implements LightProbe {
    public static final class Light {
        public float x, y, radius, r, g, b, intensity;
    }

    private final Array<Light> lights = new Array<>();

    public void clear() {
        lights.clear();
    }

    public void add(float x, float y, float radius, float r, float g, float b, float intensity) {
        Light l = new Light();
        l.x = x;
        l.y = y;
        l.radius = radius;
        l.r = r;
        l.g = g;
        l.b = b;
        l.intensity = intensity;
        lights.add(l);
    }

    public Array<Light> lights() {
        return lights;
    }

    @Override
    public float intensityAt(float x, float y) {
        float sum = 0;
        for (Light l : lights) {
            float d = (float) Math.sqrt((x - l.x) * (x - l.x) + (y - l.y) * (y - l.y)) / l.radius;
            if (d < 1) sum += (1 - d) * (1 - d) * l.intensity;
        }
        return Math.min(1, sum);
    }
}
