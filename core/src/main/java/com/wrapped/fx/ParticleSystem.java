package com.wrapped.fx;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;

/** Pooled particles: dust, fire, floating motes, impact flashes, sparks and pottery shards. */
public final class ParticleSystem {
    private enum Kind {DUST, FIRE, MOTE, FLASH, SPARK, SHARD}

    private static final class Particle {
        Kind kind;
        float x, y, vx, vy, life, max, size, grow, drag, gravity, rot, spin, r, g, b;
        final float[] tri = new float[3];
    }

    private final RandomXS128 rng;
    private final Array<Particle> live = new Array<>(false, 512);
    private final Pool<Particle> pool = new Pool<>() {
        @Override
        protected Particle newObject() {
            return new Particle();
        }
    };
    private float moteMinX, moteMaxX, moteMinY, moteMaxY;

    public ParticleSystem(RandomXS128 rng) {
        this.rng = rng;
    }

    private float random(float min, float max) {
        return min + rng.nextFloat() * (max - min);
    }

    private Particle spawn(Kind kind, float x, float y, float vx, float vy, float life, float size) {
        Particle p = pool.obtain();
        p.kind = kind;
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.life = p.max = life;
        p.size = size;
        p.grow = p.drag = p.gravity = p.rot = p.spin = 0;
        p.r = p.g = p.b = 1;
        live.add(p);
        return p;
    }

    public void dust(float x, float y, int n, float dirX, float speed) {
        for (int i = 0; i < n; i++) {
            float angle = dirX == 0 ? random(0, 180) : dirX > 0 ? random(0, 50) : random(130, 180);
            float s = speed * random(0.4f, 1f);
            Particle p = spawn(Kind.DUST, x + random(-14, 14), y + random(0, 8), MathUtils.cosDeg(angle) * s,
                    MathUtils.sinDeg(angle) * s * 0.45f, random(0.35f, 0.7f), random(14, 26));
            p.grow = 40;
            p.drag = 4;
            p.gravity = -30;
            p.r = 0.6f;
            p.g = 0.5f;
            p.b = 0.4f;
        }
    }

    public void fire(float x, float y) {
        Particle p = spawn(Kind.FIRE, x + random(-18, 18), y + random(-3, 5), random(-25, 25), random(90, 190),
                random(0.4f, 0.75f), random(18, 32));
        p.grow = -22;
        p.drag = 1.5f;
        p.gravity = -60;
    }

    public void sparks(float x, float y, int n, int dirX) {
        for (int i = 0; i < n; i++) {
            float angle = dirX > 0 ? random(-70, 80) : random(100, 250);
            float s = random(320, 900);
            Particle p = spawn(Kind.SPARK, x, y, MathUtils.cosDeg(angle) * s, MathUtils.sinDeg(angle) * s + 150,
                    random(0.2f, 0.45f), random(2f, 3.5f));
            p.gravity = 1500;
            p.drag = 2.5f;
        }
    }

    public void flash(float x, float y, float size) {
        spawn(Kind.FLASH, x, y, 0, 0, 0.1f, size);
    }

    public void shards(float x, float y, int dirX) {
        for (int i = 0; i < 14; i++) {
            Particle p = spawn(Kind.SHARD, x + random(-22, 22), y + random(-28, 30),
                    dirX * random(120, 520) + random(-120, 120), random(250, 720), random(1.4f, 1.9f), random(6, 13));
            p.gravity = 1900;
            p.spin = random(-900, 900);
            p.rot = random(0, 360);
            for (int k = 0; k < 3; k++) p.tri[k] = random(0.6f, 1.25f);
            boolean gold = rng.nextFloat() < 0.2f;
            p.r = gold ? 0.86f : 0.5f;
            p.g = gold ? 0.64f : 0.32f;
            p.b = gold ? 0.26f : 0.19f;
        }
    }

    /** Removes every particle, as when the prince moves to another room. */
    public void clear() {
        pool.freeAll(live);
        live.clear();
    }

    public void seedMotes(int n, float minX, float maxX, float minY, float maxY) {
        moteMinX = minX;
        moteMaxX = maxX;
        moteMinY = minY;
        moteMaxY = maxY;
        for (int i = 0; i < n; i++) {
            spawn(Kind.MOTE, random(minX, maxX), random(minY, maxY), random(-8, 8), random(6, 20), 1, random(2.5f, 5.5f));
        }
    }

    public void update(float dt, float floorY) {
        if (dt <= 0) return;
        for (int i = live.size - 1; i >= 0; i--) {
            Particle p = live.get(i);
            if (p.kind != Kind.MOTE) {
                p.life -= dt;
                if (p.life <= 0) {
                    live.removeIndex(i);
                    pool.free(p);
                    continue;
                }
            }
            float damp = 1 - Math.min(1, p.drag * dt);
            p.vx *= damp;
            p.vy *= damp;
            p.vy -= p.gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.size = Math.max(0.5f, p.size + p.grow * dt);
            p.rot += p.spin * dt;
            if (p.kind == Kind.MOTE) {
                p.vx += MathUtils.sin(p.y * 0.02f + p.x * 0.01f) * 4 * dt;
                if (p.y > moteMaxY + 20) {
                    p.y = moteMinY;
                    p.x = random(moteMinX, moteMaxX);
                }
            } else if (p.kind == Kind.SHARD && p.y < floorY + 4) {
                p.y = floorY + 4;
                p.vy = Math.abs(p.vy) * 0.32f;
                if (p.vy < 40) p.vy = 0;
                p.vx *= 0.55f;
                p.spin *= 0.5f;
            }
        }
    }

    public int count() {
        return live.size;
    }

    float lowestY() {
        float min = Float.MAX_VALUE;
        for (Particle p : live) min = Math.min(min, p.y);
        return min;
    }

    float highestY() {
        float max = -Float.MAX_VALUE;
        for (Particle p : live) max = Math.max(max, p.y);
        return max;
    }

    public void drawNormal(Batch batch, Texture soft) {
        for (Particle p : live) {
            if (p.kind != Kind.DUST) continue;
            batch.setColor(p.r, p.g, p.b, 0.4f * p.life / p.max);
            batch.draw(soft, p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
        }
    }

    public void drawShards(ShapeRenderer s) {
        for (Particle p : live) {
            if (p.kind != Kind.SHARD) continue;
            s.setColor(p.r, p.g, p.b, Math.min(1, p.life / 0.4f));
            s.triangle(
                    p.x + MathUtils.cosDeg(p.rot) * p.size * p.tri[0], p.y + MathUtils.sinDeg(p.rot) * p.size * p.tri[0],
                    p.x + MathUtils.cosDeg(p.rot + 130) * p.size * p.tri[1], p.y + MathUtils.sinDeg(p.rot + 130) * p.size * p.tri[1],
                    p.x + MathUtils.cosDeg(p.rot + 245) * p.size * p.tri[2], p.y + MathUtils.sinDeg(p.rot + 245) * p.size * p.tri[2]);
        }
    }

    /** Fire, light-catching motes and impact flashes; draw with additive blending. */
    public void drawAdditive(Batch batch, Texture soft, LightProbe light) {
        for (Particle p : live) {
            float u = p.life / p.max;
            switch (p.kind) {
                case FIRE -> {
                    float r, g, b;
                    if (u > 0.55f) {
                        float k = (u - 0.55f) / 0.45f;
                        r = 1;
                        g = 0.55f + 0.4f * k;
                        b = 0.15f + 0.45f * k;
                    } else {
                        float k = u / 0.55f;
                        r = 0.55f + 0.45f * k;
                        g = 0.1f + 0.45f * k;
                        b = 0.04f + 0.11f * k;
                    }
                    batch.setColor(r, g, b, 0.8f * u);
                    batch.draw(soft, p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
                }
                case MOTE -> {
                    float lit = light.intensityAt(p.x, p.y);
                    if (lit >= 0.03f) {
                        batch.setColor(1f, 0.8f, 0.5f, 0.55f * lit);
                        batch.draw(soft, p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
                    }
                }
                case FLASH -> {
                    float size = p.size * (1.4f - 0.4f * u);
                    batch.setColor(1f, 0.95f, 0.8f, u);
                    batch.draw(soft, p.x - size / 2, p.y - size / 2, size, size);
                }
                default -> {
                }
            }
        }
    }

    public void drawSparks(ShapeRenderer s) {
        for (Particle p : live) {
            if (p.kind != Kind.SPARK) continue;
            float u = p.life / p.max;
            s.setColor(1f, 0.75f + 0.2f * u, 0.35f * u, u);
            s.rectLine(p.x, p.y, p.x - p.vx * 0.022f, p.y - p.vy * 0.022f, p.size);
        }
    }
}
