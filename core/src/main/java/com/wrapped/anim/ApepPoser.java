package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Apep, the serpent rising out of the void. His body is no stiff chain of pieces but one smooth
 * curve ({@link SerpentSpine}) from below the void line up to his head, which springs carry about: he rears back to
 * spit and lunges low with his jaws wide and tongue out, lifts his head high to call tendrils and the eclipse, sinks out
 * of sight to move and bursts up again, while his whole body sways like a snake's. A second curve is a coil of his
 * endless body arching out of the void behind him. His painted head, jaw and tongue are rig bones placed at the tip of
 * the curve, turned along it. Positions are local: world pixels from where he rises, facing right; he turns edge-on.
 */
public final class ApepPoser implements BossAnimator {
    /** The rig's imageScale: canvas units per world pixel are 1 / SCALE. */
    private static final float SCALE = 0.25f, HEAD_PIVOT_X = 1810;
    private static final int NECK_POINTS = 32, COIL_POINTS = 40;
    private static final float SWAY_HZ = 1.1f, RAISE_LEAD = 1.5f, SINK_DEPTH = 650, DEATH_DEPTH = 600, BELOW = 70;
    private static final float REST_X = 150, REST_Y = 400, REST_DEG = -5, PULL = 0.45f;
    /** The body's curve arrives at the head no steeper than this; the head tilts the rest of the way at the neck. */
    private static final float BODY_MIN_DEG = -10, BODY_MAX_DEG = 40;

    private final Skeleton skeleton;
    private final SerpentSpine neck = new SerpentSpine(NECK_POINTS), coil = new SerpentSpine(COIL_POINTS);
    private Spring headX, headY, headDeg, tongue;
    private Joint jaw;
    private Turn turn = new Turn(1);
    private float sink;

    public ApepPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetSprings();
    }

    private void resetSprings() {
        headX = new Spring(REST_X, 90, 13);
        headY = new Spring(REST_Y, 90, 13);
        headDeg = new Spring(REST_DEG, 120, 14);
        tongue = new Spring(0, 300, 20);
        jaw = new Joint(0, 0, 38, 520, 26);
    }

    @Override
    public void reset(Boss boss) {
        resetSprings();
        turn = new Turn(boss.body().facing);
        sink = boss.body().submerged ? SINK_DEPTH : 0;
    }

    @Override
    public int facing(BossBody body) {
        return turn.facing();
    }

    @Override
    public float squashX() {
        return turn.widthScale();
    }

    @Override
    public float squashY() {
        return 1;
    }

    /** His body from below the void line to the base of his head, in local world pixels (facing right). */
    public SerpentSpine neck() {
        return neck;
    }

    /** The coil of his body arching out of the void behind him, in the same local pixels. */
    public SerpentSpine coil() {
        return coil;
    }

    @Override
    public void pose(Boss boss, float dt) {
        float t = boss.time();
        if (dt > 0) updateTargets(boss, dt);
        float hx = headX.value() + 14 * MathUtils.sin(SWAY_HZ * t), hy = headY.value() + 10 * MathUtils.sin(SWAY_HZ * t - 0.7f) - sink;
        float deg = headDeg.value() + 4 * MathUtils.sin(SWAY_HZ * t - 1.4f);
        float bodyDeg = MathUtils.clamp(deg, BODY_MIN_DEG, BODY_MAX_DEG);
        neck.shape(0, -BELOW - sink, 92 + 5 * MathUtils.sin(SWAY_HZ * t + 0.6f), hx, hy, bodyDeg, PULL);
        float arch = 0.85f + 0.12f * MathUtils.sin(0.8f * t);
        coil.shape(-150, -BELOW - sink * 0.6f, 98, -430, -BELOW - sink * 0.6f, -98, arch);
        set("head", BoneProperty.OFFSET_X, hx / SCALE - HEAD_PIVOT_X);
        set("head", BoneProperty.OFFSET_Y, -hy / SCALE);
        set("head", BoneProperty.ROTATION, -deg);
        set("jaw", BoneProperty.ROTATION, jaw.value());
        set("tongue", BoneProperty.SCALE_X, Math.max(0, tongue.value()));
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        String name = attack == null ? "" : attack.name();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float x = REST_X, y = REST_Y, deg = REST_DEG, j = 3 * Math.max(0, MathUtils.sin(boss.time() * 0.9f)), tg = 0, sinkTarget = 0;
        boolean spitting = name.equals("venom_spit");
        if (stance == Stance.WIND_UP && spitting) {
            x = MathUtils.lerp(REST_X, 60, tele);
            y = MathUtils.lerp(REST_Y, 450, tele);
            deg = MathUtils.lerp(REST_DEG, 25, tele);
            j = 10 * tele;
        } else if (stance == Stance.CAST && spitting) {
            x = 260;
            y = 330;
            deg = -25;
            j = 36;
            tg = 1;
        } else if (stance == Stance.CHANNEL) {
            x = MathUtils.lerp(REST_X, 80, tele);
            y = MathUtils.lerp(REST_Y, 460, tele);
            deg = MathUtils.lerp(REST_DEG, 35, tele);
            j = 22 * tele;
        } else if (stance == Stance.CAST) {
            x = 200;
            y = 380;
            deg = -10;
            j = 38;
            tg = 1;
        } else if (stance == Stance.WIND_UP) {
            y = MathUtils.lerp(REST_Y, 440, tele);
            deg = MathUtils.lerp(REST_DEG, -40, tele);
        } else if (stance == Stance.DIVE) {
            sinkTarget = SINK_DEPTH;
            deg = -50;
        } else if (stance == Stance.ERUPT) {
            x = 90;
            y = 460;
            deg = 20;
            j = 30;
        }
        if (!boss.isAlive()) {
            sinkTarget = DEATH_DEPTH;
            deg = -40;
            j = 30;
        }
        float rate = !boss.isAlive() ? 0.8f : 7;
        sink += (sinkTarget - sink) * Math.min(1, rate * dt);
        turn.follow(boss.body().facing, dt);
        headX.setTarget(x);
        headY.setTarget(y);
        headDeg.setTarget(deg);
        tongue.setTarget(tg);
        for (Spring s : new Spring[]{headX, headY, headDeg, tongue}) s.update(dt);
        jaw.aim(j);
        jaw.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
