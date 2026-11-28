package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Anubis. His art faces right; rotations are clockwise on screen when he faces right, so a
 * hanging arm swings forward with a negative angle and the torso leans forward with a positive one. His near arm
 * wields the khopesh (gripped across the fist, its wrist turning to hold the blade's own tilt), his far arm is the
 * clawed hand that casts. Both arms are {@link Arm}s of limited joints, so every pose blends through believable arcs.
 * He raises the khopesh and sinks into the floor's shadow to vanish, rises out of it behind the prince and chops
 * through the space in front of him; draws his claw back and flings it forward to hurl a soul lance; lifts his claw
 * high (the khopesh held low on guard, clear of his face) to call the soul rain; spreads both arms low to raise his
 * ushabti. His cape hangs from his shoulders to his calves and trails his lean, his kilt sways with his
 * stride, and he turns around edge-on instead of mirroring in one frame.
 */
public final class AnubisPoser implements BossAnimator {
    private static final float BREATH_HZ = 1.3f, RAISE_LEAD = 1.6f, SINK_DEPTH = 1300, SHADOW_DEPTH = 4200;
    private static final float REST_ARM_FRONT = -6, REST_FOREARM_FRONT = 0, REST_ARM_BACK = 4, REST_FOREARM_BACK = 40;
    private static final float WRIST_MIN = -40, WRIST_MAX = 130, REST_BLADE = 35, LEG_SWING = 16, ARM_SWING = 10;
    /** His cape is drawn this much longer than its art, so it falls from his shoulders to his calves. */
    private static final float CAPE_LENGTH = 1.6f;

    private final Skeleton skeleton;
    private Arm sword, claw;
    private Spring bladeTilt, lean, headTilt;
    private Turn turn = new Turn(1);
    private float sink, walkPhase;

    public AnubisPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetJoints();
    }

    private void resetJoints() {
        sword = new Arm(new Joint(REST_ARM_FRONT, -150, 45, 400, 30), new Joint(REST_FOREARM_FRONT, -45, 95, 320, 24));
        claw = new Arm(new Joint(REST_ARM_BACK, -130, 45, 340, 28), new Joint(REST_FOREARM_BACK, -60, 80, 280, 22));
        bladeTilt = new Spring(REST_BLADE, 400, 30);
        lean = new Spring(0, 170, 15);
        headTilt = new Spring(0, 200, 16);
    }

    @Override
    public void reset(Boss boss) {
        resetJoints();
        turn = new Turn(boss.body().facing);
        sink = 0;
        walkPhase = 0;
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
        float walk = MathUtils.sin(walkPhase), sway = MathUtils.sin(1.2f * t);
        float torso = lean.value() + 1.0f * MathUtils.sin(BREATH_HZ * 0.8f * t);
        float wrist = bladeTilt.value() - torso - sword.shoulder() - sword.elbow();

        set("root", BoneProperty.OFFSET_Y, sink);
        set("legFront", BoneProperty.ROTATION, LEG_SWING * walk);
        set("legBack", BoneProperty.ROTATION, -LEG_SWING * walk);
        set("kilt", BoneProperty.ROTATION, 1.5f * sway - 3 * walk);
        set("torso", BoneProperty.ROTATION, torso);
        set("torso", BoneProperty.OFFSET_Y, -6 * Math.abs(walk));
        set("torso", BoneProperty.SCALE_Y, 1 + 0.012f * MathUtils.sin(BREATH_HZ * t));
        set("cape", BoneProperty.ROTATION, 3 * sway - 0.6f * torso + 5 * Math.abs(walk));
        set("cape", BoneProperty.SCALE_Y, CAPE_LENGTH);
        set("head", BoneProperty.ROTATION, headTilt.value() + 1.6f * MathUtils.sin(1.5f * t));
        set("armFront", BoneProperty.ROTATION, sword.shoulder());
        set("forearmFront", BoneProperty.ROTATION, sword.elbow());
        set("khopesh", BoneProperty.ROTATION, MathUtils.clamp(wrist, WRIST_MIN, WRIST_MAX));
        set("armBack", BoneProperty.ROTATION, claw.shoulder());
        set("forearmBack", BoneProperty.ROTATION, claw.elbow());
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        String name = attack == null ? "" : attack.name();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float aF = REST_ARM_FRONT, fF = REST_FOREARM_FRONT, aB = REST_ARM_BACK, fB = REST_FOREARM_BACK;
        float blade = REST_BLADE, tLean = 0, tHead = 0;
        boolean raining = name.equals("soul_rain"), summoning = name.equals("summon_ushabti");
        if (stance == Stance.WIND_UP || stance == Stance.DIVE || stance == Stance.ERUPT) {
            float k = stance == Stance.WIND_UP ? tele : 1;
            aF = MathUtils.lerp(REST_ARM_FRONT, -115, k);
            fF = MathUtils.lerp(REST_FOREARM_FRONT, 25, k);
            blade = MathUtils.lerp(REST_BLADE, -50, k);
            aB = MathUtils.lerp(REST_ARM_BACK, -30, k);
            fB = MathUtils.lerp(REST_FOREARM_BACK, 20, k);
            tLean = -8 * k;
            tHead = -5 * k;
        } else if (stance == Stance.SWEEP) {
            aF = -30;
            fF = 85;
            blade = 100;
            aB = 25;
            fB = 30;
            tLean = 14;
            tHead = 6;
        } else if (stance == Stance.CHANNEL && raining) {
            aB = MathUtils.lerp(REST_ARM_BACK, -125, tele);
            fB = MathUtils.lerp(REST_FOREARM_BACK, 30, tele);
            aF = MathUtils.lerp(REST_ARM_FRONT, -25, tele);
            fF = MathUtils.lerp(REST_FOREARM_FRONT, 10, tele);
            blade = MathUtils.lerp(REST_BLADE, 5, tele);
            tLean = -10 * tele;
            tHead = -14 * tele;
        } else if (stance == Stance.CHANNEL) {
            aB = MathUtils.lerp(REST_ARM_BACK, 30, tele);
            fB = MathUtils.lerp(REST_FOREARM_BACK, -40, tele);
            aF = MathUtils.lerp(REST_ARM_FRONT, 4, tele);
            blade = MathUtils.lerp(REST_BLADE, 20, tele);
            tLean = -6 * tele;
            tHead = -4 * tele;
        } else if (stance == Stance.SUMMON) {
            aB = MathUtils.lerp(REST_ARM_BACK, -50, tele);
            fB = MathUtils.lerp(REST_FOREARM_BACK, 60, tele);
            aF = MathUtils.lerp(REST_ARM_FRONT, 30, tele);
            fF = MathUtils.lerp(REST_FOREARM_FRONT, 20, tele);
            blade = MathUtils.lerp(REST_BLADE, 40, tele);
            tLean = -6 * tele;
            tHead = -8 * tele;
        } else if (stance == Stance.CAST && raining) {
            aB = -60;
            fB = 50;
            aF = -40;
            fF = 40;
            blade = 60;
            tLean = 6;
            tHead = 6;
        } else if (stance == Stance.CAST && summoning) {
            aB = -30;
            fB = 70;
            tLean = 10;
            tHead = 8;
        } else if (stance == Stance.CAST) {
            aB = -85;
            fB = 75;
            aF = 15;
            blade = 50;
            tLean = 8;
            tHead = -2;
        }
        if (!boss.isAlive()) {
            tLean = -15;
            tHead = 20;
        }
        float sinkTarget = !boss.isAlive() ? SINK_DEPTH : boss.body().submerged ? SHADOW_DEPTH : 0;
        float rate = !boss.isAlive() ? 1.2f : 30;
        sink += (sinkTarget - sink) * Math.min(1, rate * dt);
        boolean walking = Math.abs(boss.body().vx) > 1;
        if (walking) walkPhase += dt * 5.5f;
        float t = boss.time(), swing = (walking ? ARM_SWING * MathUtils.sin(walkPhase) : 0) * (stance == null ? 1 : 0.25f);
        turn.follow(boss.body().facing, dt);

        sword.drive(aF - swing + 2 * MathUtils.sin(BREATH_HZ * t + 0.9f), fF, dt);
        claw.drive(aB + swing + 2.5f * MathUtils.sin(1.2f * t), fB + 2 * MathUtils.sin(1.2f * t - 0.7f), dt);
        bladeTilt.setTarget(blade);
        lean.setTarget(tLean);
        headTilt.setTarget(tHead);
        for (Spring s : new Spring[]{bladeTilt, lean, headTilt}) s.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
