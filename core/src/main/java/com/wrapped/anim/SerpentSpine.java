package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;

/**
 * The centre line of a serpent's body: one smooth curve (a cubic Bezier) that leaves its base along one heading and
 * arrives where the head sits along another, resampled into evenly spaced points so a body painting laid along it is
 * never stretched in one place and squeezed in another, and bends without a kink. Headings are degrees counter-clockwise
 * from +x; pull (0..1 of the distance between the ends) is how far each end's heading carries into the curve.
 */
public final class SerpentSpine {
    private static final int DENSE = 160;

    private final float[] x, y;
    private final float[] denseX = new float[DENSE + 1], denseY = new float[DENSE + 1], along = new float[DENSE + 1];

    public SerpentSpine(int points) {
        x = new float[points];
        y = new float[points];
    }

    public void shape(float baseX, float baseY, float baseDeg, float headX, float headY, float headDeg, float pull) {
        float reach = (float) Math.hypot(headX - baseX, headY - baseY) * pull;
        float c1x = baseX + MathUtils.cosDeg(baseDeg) * reach, c1y = baseY + MathUtils.sinDeg(baseDeg) * reach;
        float c2x = headX - MathUtils.cosDeg(headDeg) * reach, c2y = headY - MathUtils.sinDeg(headDeg) * reach;
        for (int i = 0; i <= DENSE; i++) {
            float t = i / (float) DENSE, u = 1 - t;
            float a = u * u * u, b = 3 * u * u * t, c = 3 * u * t * t, d = t * t * t;
            denseX[i] = a * baseX + b * c1x + c * c2x + d * headX;
            denseY[i] = a * baseY + b * c1y + c * c2y + d * headY;
            along[i] = i == 0 ? 0 : along[i - 1] + (float) Math.hypot(denseX[i] - denseX[i - 1], denseY[i] - denseY[i - 1]);
        }
        int j = 0;
        for (int i = 0; i < x.length; i++) {
            float target = along[DENSE] * i / (x.length - 1);
            while (j < DENSE - 1 && along[j + 1] < target) j++;
            float span = along[j + 1] - along[j], k = span <= 0 ? 0 : MathUtils.clamp((target - along[j]) / span, 0, 1);
            x[i] = MathUtils.lerp(denseX[j], denseX[j + 1], k);
            y[i] = MathUtils.lerp(denseY[j], denseY[j + 1], k);
        }
    }

    public int size() {
        return x.length;
    }

    public float x(int i) {
        return x[i];
    }

    public float y(int i) {
        return y[i];
    }

    /** The body's heading at point i, degrees counter-clockwise from +x. */
    public float angle(int i) {
        int a = Math.max(0, i - 1), b = Math.min(x.length - 1, i + 1);
        return MathUtils.atan2(y[b] - y[a], x[b] - x[a]) * MathUtils.radiansToDegrees;
    }

    public float length() {
        float total = 0;
        for (int i = 0; i + 1 < x.length; i++) total += (float) Math.hypot(x[i + 1] - x[i], y[i + 1] - y[i]);
        return total;
    }
}
