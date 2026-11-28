package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Apep, the serpent rising out of the void. His art faces right; rotations are clockwise
 * on screen when he faces right, so his neck stands up with a negative angle. The neck is two limited joints (the
 * thick base, then the bend) under the head, each swaying a little behind the one below so the body flows like a
 * snake's; a coil of his endless body arches out of the void behind him. He rears back to spit and lunges with his
 * jaws wide and tongue out, lifts his head high to call tendrils and the eclipse, sinks out of sight to move and
 * bursts up again, and turns around edge-on.
 */
public final class ApepPoser implements BossAnimator {
    private static final float SWAY_HZ = 1.1f, LAG = 0.7f, SINK_DEPTH = 2600, DEATH_DEPTH = 2400, RAISE_LEAD = 1.5f;
    private static final float REST_BASE = -78, REST_BEND = 32, REST_HEAD = 38;

    private final Skeleton skeleton;
    private Joint base, bend, head, jaw;
    private Spring tongue;
    private Turn turn = new Turn(1);
    private float sink;

    public ApepPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetJoints();
    }

    private void resetJoints() {
        base = new Joint(REST_BASE, -110, -50, 160, 16);
        bend = new Joint(REST_BEND, 0, 85, 180, 15);
        head = new Joint(REST_HEAD, -35, 70, 220, 18);
        jaw = new Joint(0, 0, 38, 520, 26);
        tongue = new Spring(0, 300, 20);
    }

    @Override
    public void reset(Boss boss) {
        resetJoints();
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

    @Override
    public void pose(Boss boss, float dt) {
        float t = boss.time();
        if (dt > 0) updateTargets(boss, dt);
        float sway = MathUtils.sin(SWAY_HZ * t), lag = MathUtils.sin(SWAY_HZ * t - LAG), late = MathUtils.sin(SWAY_HZ * t - 2 * LAG);
        set("root", BoneProperty.OFFSET_Y, sink);
        set("neck1", BoneProperty.ROTATION, base.value() + 3 * sway);
        set("neck2", BoneProperty.ROTATION, bend.value() + 6 * lag);
        set("head", BoneProperty.ROTATION, head.value() - 4 * late);
        set("jaw", BoneProperty.ROTATION, jaw.value());
        set("tongue", BoneProperty.SCALE_X, Math.max(0, tongue.value()));
        set("coilA", BoneProperty.ROTATION, -62 + 5 * MathUtils.sin(0.8f * t));
        set("coilB", BoneProperty.ROTATION, 118 + 7 * MathUtils.sin(0.8f * t - 0.9f));
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        String name = attack == null ? "" : attack.name();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float b = REST_BASE, n = REST_BEND, h = REST_HEAD, j = 3 * Math.max(0, MathUtils.sin(boss.time() * 0.9f)), tg = 0;
        float sinkTarget = 0;
        boolean spitting = name.equals("venom_spit");
        if (stance == Stance.WIND_UP && spitting) {
            b = MathUtils.lerp(REST_BASE, -100, tele);
            n = MathUtils.lerp(REST_BEND, 25, tele);
            h = MathUtils.lerp(REST_HEAD, 6, tele);
            j = 10 * tele;
        } else if (stance == Stance.CAST && spitting) {
            b = -66;
            n = 66;
            h = 22;
            j = 36;
            tg = 1;
        } else if (stance == Stance.CHANNEL) {
            b = MathUtils.lerp(REST_BASE, -100, tele);
            n = MathUtils.lerp(REST_BEND, 22, tele);
            h = MathUtils.lerp(REST_HEAD, -20, tele);
            j = 22 * tele;
        } else if (stance == Stance.CAST) {
            b = -72;
            n = 60;
            h = 14;
            j = 38;
            tg = 1;
        } else if (stance == Stance.WIND_UP) {
            b = MathUtils.lerp(REST_BASE, -96, tele);
            h = MathUtils.lerp(REST_HEAD, 40, tele);
        } else if (stance == Stance.DIVE) {
            sinkTarget = SINK_DEPTH;
            h = 45;
        } else if (stance == Stance.ERUPT) {
            b = -100;
            n = 30;
            j = 30;
        }
        if (!boss.isAlive()) {
            sinkTarget = DEATH_DEPTH;
            j = 30;
            h = 50;
        }
        float rate = !boss.isAlive() ? 0.8f : 7;
        sink += (sinkTarget - sink) * Math.min(1, rate * dt);
        turn.follow(boss.body().facing, dt);
        base.aim(b);
        bend.aim(n);
        head.aim(h);
        jaw.aim(j);
        tongue.setTarget(tg);
        for (Joint joint : new Joint[]{base, bend, head, jaw}) joint.update(dt);
        tongue.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
