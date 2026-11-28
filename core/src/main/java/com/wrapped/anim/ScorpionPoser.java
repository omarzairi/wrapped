package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Serket's corrupted scorpion. Its art faces right; rotations are clockwise on screen when it
 * faces right. Four legs step in pairs while it scuttles, the body rocking over them; the tail is a chain of four
 * limited joints and the stinger, curled high over its back at rest, cocked further back while a sting is marked and
 * whipped forward to plunge it, arched forward to spit venom; the pincer arm reaches out and the claw snaps on the rush.
 * It turns around edge-on, and when it falls its legs give way.
 */
public final class ScorpionPoser implements BossAnimator {
    private static final float STRIDE = 14, STEP_RATE = 9, RAISE_LEAD = 1.6f, COLLAPSE = 70;
    private static final float[] REST_TAIL = {-118, 42, 42, 36, 30};
    private static final float[] COCKED_TAIL = {-140, 30, 30, 26, 40};
    private static final float[] STRUCK_TAIL = {-62, 28, 28, 30, 40};
    private static final float[] SPITTING_TAIL = {-100, 50, 48, 30, 10};
    private static final String[] TAIL_BONES = {"tail1", "tail2", "tail3", "tail4", "stinger"};

    private final Skeleton skeleton;
    private final Joint[] tail = new Joint[TAIL_BONES.length];
    private Joint arm, claw;
    private Spring crouch;
    private Turn turn = new Turn(1);
    private float stepPhase;

    public ScorpionPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetJoints();
    }

    private void resetJoints() {
        tail[0] = new Joint(REST_TAIL[0], -150, -55, 260, 22);
        for (int i = 1; i < tail.length; i++) tail[i] = new Joint(REST_TAIL[i], 0, 70, 300 - 20 * i, 22);
        arm = new Joint(0, -35, 25, 380, 26);
        claw = new Joint(0, -25, 30, 520, 26);
        crouch = new Spring(0, 260, 22);
    }

    @Override
    public void reset(Boss boss) {
        resetJoints();
        turn = new Turn(boss.body().facing);
        stepPhase = 0;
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
        float step = MathUtils.sin(stepPhase), lift = Math.abs(MathUtils.cos(stepPhase));
        float sway = MathUtils.sin(1.3f * t), down = crouch.value();
        float drop = down + 4 * lift;
        set("body", BoneProperty.OFFSET_Y, drop);
        set("body", BoneProperty.ROTATION, 1.5f * sway);
        for (String leg : new String[]{"legNearFront", "legFarBack", "legFarFront", "legNearBack"}) set(leg, BoneProperty.OFFSET_Y, -drop);
        set("legNearFront", BoneProperty.ROTATION, STRIDE * step);
        set("legFarBack", BoneProperty.ROTATION, STRIDE * step - 8);
        set("legFarFront", BoneProperty.ROTATION, -STRIDE * step);
        set("legNearBack", BoneProperty.ROTATION, -STRIDE * step - 8);
        for (int i = 0; i < TAIL_BONES.length; i++) {
            set(TAIL_BONES[i], BoneProperty.ROTATION, tail[i].value() + 2.5f * MathUtils.sin(1.6f * t - 0.5f * i));
        }
        set("head", BoneProperty.ROTATION, 2 * MathUtils.sin(1.1f * t));
        set("arm", BoneProperty.ROTATION, arm.value());
        set("claw", BoneProperty.ROTATION, claw.value());
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        String name = attack == null ? "" : attack.name();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float[] pose = REST_TAIL;
        float armTarget = 3 * MathUtils.sin(boss.time() * 2), clawTarget = 0, crouchTarget = 0;
        if (name.equals("tail_strike")) {
            pose = stance == Stance.SWEEP ? STRUCK_TAIL : stance == Stance.WIND_UP ? blend(REST_TAIL, COCKED_TAIL, tele) : REST_TAIL;
            crouchTarget = stance == Stance.SWEEP ? 18 : 0;
        } else if (name.equals("venom_spit")) {
            pose = stance == Stance.CAST ? SPITTING_TAIL : stance == Stance.WIND_UP ? blend(REST_TAIL, COCKED_TAIL, tele) : REST_TAIL;
        } else if (stance == Stance.WIND_UP) {
            armTarget = 22 * tele;
            clawTarget = 25 * tele;
            crouchTarget = 20 * tele;
        } else if (stance == Stance.LUNGE) {
            armTarget = -30;
            clawTarget = -20 * Math.abs(MathUtils.sin(boss.time() * 22));
        }
        if (!boss.isAlive()) {
            crouchTarget = COLLAPSE;
            pose = COCKED_TAIL;
        }
        boolean walking = Math.abs(boss.body().vx) > 1;
        if (walking) stepPhase += dt * STEP_RATE * Math.min(2, Math.abs(boss.body().vx) / 120f);
        turn.follow(boss.body().facing, dt);
        for (int i = 0; i < tail.length; i++) {
            tail[i].aim(pose[i]);
            tail[i].update(dt);
        }
        arm.aim(armTarget);
        arm.update(dt);
        claw.aim(clawTarget);
        claw.update(dt);
        crouch.setTarget(crouchTarget);
        crouch.update(dt);
    }

    private static float[] blend(float[] from, float[] to, float k) {
        float[] out = new float[from.length];
        for (int i = 0; i < from.length; i++) out[i] = MathUtils.lerp(from[i], to[i], k);
        return out;
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
