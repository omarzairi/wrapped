package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Seth. His art faces right; rotations are clockwise on screen when he faces right, so a
 * hanging arm swings forward with a negative angle and the torso leans forward with a positive one.
 * Every arm bone is a {@link Joint} with the reach of a real shoulder, elbow or wrist, so poses blend through
 * believable arcs: the sweep lifts the sceptre over his head and chops it down through the space in front of him,
 * the forearm trailing the shoulder and whipping through at the end. The sceptre keeps its own tilt (the wrist
 * turns to hold it) within what a wrist can bend. Arms swing against his stride and drift with his breath, and he
 * turns around edge-on instead of mirroring in one frame.
 * Which attack runs is never asked: the stance and the telegraph drive the pose.
 */
public final class SethPoser implements BossAnimator {
    private static final float SINK_DEPTH = 1100, BREATH_HZ = 1.4f, RAISE_LEAD = 1.8f;
    private static final float REST_ARM_FRONT = -8, REST_FOREARM_FRONT = 0, REST_ARM_BACK = 6, REST_FOREARM_BACK = 45;
    private static final float WRIST_MIN = -30, WRIST_MAX = 130, ARM_SWING = 12;
    /** His cape is drawn this much longer than its art, so it falls from his shoulders to his calves. */
    private static final float CAPE_LENGTH = 1.55f;

    private final Skeleton skeleton;
    private Arm scepterArm, freeArm;
    private Spring scepterTilt, lean, headTilt;
    private Turn turn = new Turn(1);
    private float sink, walkPhase;

    public SethPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetJoints();
    }

    private void resetJoints() {
        scepterArm = new Arm(new Joint(REST_ARM_FRONT, -150, 45, 380, 30), new Joint(REST_FOREARM_FRONT, -45, 95, 300, 24));
        freeArm = new Arm(new Joint(REST_ARM_BACK, -70, 75, 320, 28), new Joint(REST_FOREARM_BACK, 0, 100, 260, 22));
        scepterTilt = new Spring(0, 380, 30);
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
        float walk = MathUtils.sin(walkPhase), sway = MathUtils.sin(1.3f * t);
        float torso = lean.value() + 1.2f * MathUtils.sin(1.1f * t);
        float wrist = scepterTilt.value() - torso - scepterArm.shoulder() - scepterArm.elbow();

        set("root", BoneProperty.OFFSET_Y, sink);
        set("legFront", BoneProperty.ROTATION, 18 * walk);
        set("legBack", BoneProperty.ROTATION, -18 * walk);
        set("skirt", BoneProperty.ROTATION, 2 * sway - 4 * walk);
        set("torso", BoneProperty.ROTATION, torso);
        set("torso", BoneProperty.OFFSET_Y, -8 * Math.abs(walk));
        set("torso", BoneProperty.SCALE_Y, 1 + 0.012f * MathUtils.sin(BREATH_HZ * t));
        set("cape", BoneProperty.ROTATION, 4 * sway - 0.5f * torso + 6 * Math.abs(walk));
        set("cape", BoneProperty.SCALE_Y, CAPE_LENGTH);
        set("head", BoneProperty.ROTATION, headTilt.value() + 2 * MathUtils.sin(1.6f * t));
        set("armFront", BoneProperty.ROTATION, scepterArm.shoulder());
        set("forearmFront", BoneProperty.ROTATION, scepterArm.elbow());
        set("scepter", BoneProperty.ROTATION, MathUtils.clamp(wrist, WRIST_MIN, WRIST_MAX));
        set("armBack", BoneProperty.ROTATION, freeArm.shoulder());
        set("forearmBack", BoneProperty.ROTATION, freeArm.elbow());
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float aF = REST_ARM_FRONT, fF = REST_FOREARM_FRONT, aB = REST_ARM_BACK, fB = REST_FOREARM_BACK;
        float tilt = 0, tLean = 0, tHead = 0;
        if (stance == Stance.WIND_UP) {
            aF = MathUtils.lerp(REST_ARM_FRONT, -120, tele);
            fF = MathUtils.lerp(REST_FOREARM_FRONT, 30, tele);
            tilt = -60 * tele;
            aB = MathUtils.lerp(REST_ARM_BACK, 35, tele);
            fB = MathUtils.lerp(REST_FOREARM_BACK, 60, tele);
            tLean = -10 * tele;
            tHead = -6 * tele;
        } else if (stance == Stance.SWEEP) {
            aF = -30;
            fF = 85;
            tilt = 100;
            aB = -25;
            fB = 30;
            tLean = 14;
            tHead = 6;
        } else if (stance == Stance.CHANNEL) {
            aF = MathUtils.lerp(REST_ARM_FRONT, -95, tele);
            fF = 0;
            tilt = -5;
            aB = MathUtils.lerp(REST_ARM_BACK, -34, tele);
            fB = 20;
            tLean = -6 * tele;
            tHead = -10 * tele;
        } else if (stance == Stance.CAST) {
            aF = -85;
            fF = 45;
            tilt = -10;
            aB = 35;
            fB = 25;
            tLean = 8;
            tHead = -4;
        } else if (stance == Stance.SUMMON) {
            aF = MathUtils.lerp(REST_ARM_FRONT, -125, tele);
            fF = MathUtils.lerp(REST_FOREARM_FRONT, 55, tele);
            tilt = -45 * tele;
            aB = MathUtils.lerp(REST_ARM_BACK, 50, tele);
            fB = MathUtils.lerp(REST_FOREARM_BACK, 70, tele);
            tLean = -10 * tele;
            tHead = -12 * tele;
        }
        if (!boss.isAlive()) {
            tLean = -15;
            tHead = 20;
        }
        float sinkTarget = boss.isAlive() ? 0 : SINK_DEPTH;
        sink += (sinkTarget - sink) * Math.min(1, (boss.isAlive() ? 10 : 1.2f) * dt);
        boolean walking = Math.abs(boss.body().vx) > 1;
        if (walking) walkPhase += dt * 6;
        float t = boss.time(), swing = (walking ? ARM_SWING * MathUtils.sin(walkPhase) : 0) * (stance == null ? 1 : 0.25f);
        turn.follow(boss.body().facing, dt);

        scepterArm.drive(aF - swing + 2 * MathUtils.sin(BREATH_HZ * t + 0.9f), fF, dt);
        freeArm.drive(aB + swing + 3 * MathUtils.sin(1.3f * t), fB + 2 * MathUtils.sin(1.3f * t - 0.7f), dt);
        scepterTilt.setTarget(tilt);
        lean.setTarget(tLean);
        headTilt.setTarget(tHead);
        for (Spring s : new Spring[]{scepterTilt, lean, headTilt}) s.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
