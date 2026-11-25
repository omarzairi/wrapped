package com.wrapped.fx;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

/** A loose bandage strip simulated with Verlet physics and pinned at its first point. */
public final class BandageRope {
    private static final float STEP = 1 / 120f;
    /** Per-step damping equal to the approved 0.965 per 1/60 s frame. */
    private static final float DAMPING = (float) Math.sqrt(0.965);
    private static final int CONSTRAINT_PASSES = 6;

    private final int n;
    private final float segment, widthStart, widthEnd;
    private final float[] px, py, ox, oy;
    private boolean initialised;
    private float accumulator, lastAnchorX, lastAnchorY, buoyancy;
    private final Vector2 l1 = new Vector2(), r1 = new Vector2(), l2 = new Vector2(), r2 = new Vector2();

    public BandageRope(int segments, float segmentLength, float widthStart, float widthEnd) {
        this.n = segments;
        this.segment = segmentLength;
        this.widthStart = widthStart;
        this.widthEnd = widthEnd;
        px = new float[n];
        py = new float[n];
        ox = new float[n];
        oy = new float[n];
    }

    public int size() {
        return n;
    }

    /** Forgets the simulation so the next update lays the strip out fresh at its anchor (e.g. after a respawn). */
    public void reset() {
        initialised = false;
    }

    /** 0 hangs under gravity; 1 floats upward, as the bandages do in the Akh form. */
    public void setBuoyancy(float buoyancy) {
        this.buoyancy = MathUtils.clamp(buoyancy, 0, 1);
    }

    public float pointX(int i) {
        return px[i];
    }

    public float pointY(int i) {
        return py[i];
    }

    public void update(float anchorX, float anchorY, float dt, float time, int facing, float floorY) {
        if (!initialised) {
            for (int i = 0; i < n; i++) {
                px[i] = ox[i] = anchorX - facing * i * segment * 0.6f;
                py[i] = oy[i] = anchorY - i * segment * 0.8f;
            }
            lastAnchorX = anchorX;
            lastAnchorY = anchorY;
            accumulator = 0;
            initialised = true;
        }
        if (dt > 0) {
            accumulator += dt;
            int steps = (int) (accumulator / STEP);
            accumulator -= steps * STEP;
            for (int s = 1; s <= steps; s++) {
                float k = s / (float) steps;
                simulate(lastAnchorX + (anchorX - lastAnchorX) * k, lastAnchorY + (anchorY - lastAnchorY) * k,
                        time - (steps - s) * STEP, facing, floorY);
            }
            if (steps > 0) {
                lastAnchorX = anchorX;
                lastAnchorY = anchorY;
            }
        }
        px[0] = ox[0] = anchorX;
        py[0] = oy[0] = anchorY;
    }

    /** One fixed physics step; stepping at a fixed rate keeps the swing identical at every frame rate. */
    private void simulate(float anchorX, float anchorY, float time, int facing, float floorY) {
        px[0] = ox[0] = anchorX;
        py[0] = oy[0] = anchorY;
        float dt2 = STEP * STEP;
        for (int i = 1; i < n; i++) {
            float vx = (px[i] - ox[i]) * DAMPING, vy = (py[i] - oy[i]) * DAMPING;
            ox[i] = px[i];
            oy[i] = py[i];
            float wind = 70 * MathUtils.sin(time * 2.1f + i * 0.8f + anchorX * 0.01f) - 45 * facing;
            float lift = MathUtils.lerp(-480, 420, buoyancy) + 60 * MathUtils.sin(time * 1.7f + i);
            px[i] += vx + wind * dt2;
            py[i] += vy + lift * dt2;
        }
        for (int pass = 0; pass < CONSTRAINT_PASSES; pass++) {
            for (int i = 1; i < n; i++) {
                float dx = px[i] - px[i - 1], dy = py[i] - py[i - 1];
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 1e-4f) continue;
                float diff = (d - segment) / d;
                if (i == 1) {
                    px[i] -= dx * diff;
                    py[i] -= dy * diff;
                } else {
                    px[i - 1] += dx * diff * 0.5f;
                    py[i - 1] += dy * diff * 0.5f;
                    px[i] -= dx * diff * 0.5f;
                    py[i] -= dy * diff * 0.5f;
                }
            }
        }
        for (int i = 1; i < n; i++) py[i] = Math.max(py[i], floorY + 3);
    }

    /** Draws an ink outline, the linen fill, wrap lines and a frayed tip. Call inside a filled ShapeRenderer batch. */
    public void draw(ShapeRenderer s) {
        for (int pass = 0; pass < 2; pass++) {
            float extra = pass == 0 ? 3.5f : 0;
            if (pass == 0) s.setColor(0.07f, 0.055f, 0.04f, 1);
            else s.setColor(0.64f, 0.58f, 0.50f, 1);
            for (int i = 0; i < n - 1; i++) {
                edge(i, extra, l1, r1);
                edge(i + 1, extra, l2, r2);
                s.triangle(l1.x, l1.y, l2.x, l2.y, r1.x, r1.y);
                s.triangle(r1.x, r1.y, l2.x, l2.y, r2.x, r2.y);
            }
            float tx = px[n - 1] - px[n - 2], ty = py[n - 1] - py[n - 2];
            float len = Math.max(0.001f, (float) Math.sqrt(tx * tx + ty * ty));
            tx /= len;
            ty /= len;
            float nx = -ty, ny = tx, w = widthEnd / 2 + extra * 0.5f, ex = px[n - 1], ey = py[n - 1];
            s.triangle(ex + nx * w, ey + ny * w, ex + nx * w * 0.2f, ey + ny * w * 0.2f,
                    ex + tx * (10 + extra) + nx * w * 0.8f, ey + ty * (10 + extra) + ny * w * 0.8f);
            s.triangle(ex - nx * w, ey - ny * w, ex - nx * w * 0.1f, ey - ny * w * 0.1f,
                    ex + tx * (14 + extra) - nx * w * 0.5f, ey + ty * (14 + extra) - ny * w * 0.5f);
        }
        s.setColor(0.40f, 0.35f, 0.29f, 1);
        for (int i = 1; i < n - 1; i++) {
            edge(i, -1.5f, l1, r1);
            float tx = px[i + 1] - px[i - 1], ty = py[i + 1] - py[i - 1];
            float len = Math.max(0.001f, (float) Math.sqrt(tx * tx + ty * ty));
            s.rectLine(l1.x + tx / len * 3, l1.y + ty / len * 3, r1.x - tx / len * 3, r1.y - ty / len * 3, 1.6f);
        }
    }

    private void edge(int i, float extra, Vector2 left, Vector2 right) {
        int i0 = Math.max(0, i - 1), i1 = Math.min(n - 1, i + 1);
        float tx = px[i1] - px[i0], ty = py[i1] - py[i0];
        float len = Math.max(0.001f, (float) Math.sqrt(tx * tx + ty * ty));
        float nx = -ty / len, ny = tx / len;
        float w = MathUtils.lerp(widthStart, widthEnd, i / (float) (n - 1)) / 2 + extra;
        left.set(px[i] + nx * w, py[i] + ny * w);
        right.set(px[i] - nx * w, py[i] - ny * w);
    }
}
