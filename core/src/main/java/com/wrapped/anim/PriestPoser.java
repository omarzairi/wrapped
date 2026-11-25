package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for the Drowned Priest. His art faces right. Rotations are clockwise on screen when he
 * faces right, so a hanging arm swings forward with a negative angle and the upright torso leans forward with a
 * positive one. The staff bone cancels the arm's turn so the staff stays upright unless a pose tilts it.
 * Which attack runs is never asked: the stance and the telegraph drive the pose.
 */
public final class PriestPoser implements BossAnimator {
    private static final float SINK_DEPTH = 900, BREATH_HZ = 1.6f;
    private static final float REST_ARM_FRONT = -5, REST_FOREARM_FRONT = -35, REST_ARM_BACK = 10, REST_FOREARM_BACK = -25;
    /** Telegraphs are short, so the arms reach their raised pose early in the wind-up instead of at its very end. */
    private static final float RAISE_LEAD = 1.8f;
    /**
     * Where the staff arm ends its blow: pointing forward, a little low. It is written as a turn of more than 180
     * degrees so the arm swings on over the top from its raised-back wind-up, a chop rather than an underhand scoop.
     */
    private static final float OVERHEAD_FORWARD = 255;

    private final Skeleton skeleton;
    private Spring armFront, forearmFront, armBack, forearmBack, staffTilt, lean, headTilt;
    private float sink, walkPhase;

    public PriestPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetSprings();
    }

    private void resetSprings() {
        armFront = new Spring(REST_ARM_FRONT, 420, 28);
        forearmFront = new Spring(REST_FOREARM_FRONT, 420, 28);
        armBack = new Spring(REST_ARM_BACK, 380, 27);
        forearmBack = new Spring(REST_FOREARM_BACK, 380, 27);
        staffTilt = new Spring(0, 420, 28);
        lean = new Spring(0, 170, 15);
        headTilt = new Spring(0, 200, 16);
    }

    @Override
    public void reset(Boss boss) {
        resetSprings();
        sink = 0;
        walkPhase = 0;
    }

    @Override
    public int facing(BossBody body) {
        return body.facing;
    }

    @Override
    public float squashX() {
        return 1;
    }

    @Override
    public float squashY() {
        return 1;
    }

    @Override
    public void pose(Boss boss, float dt) {
        float t = boss.time();
        if (dt > 0) updateTargets(boss, dt);
        float walk = MathUtils.sin(walkPhase), sway = MathUtils.sin(1.7f * t);
        float torso = lean.value() + 1.2f * MathUtils.sin(1.1f * t);

        set("root", BoneProperty.OFFSET_Y, sink);
        set("legFront", BoneProperty.ROTATION, 16 * walk);
        set("legBack", BoneProperty.ROTATION, -16 * walk);
        set("robe", BoneProperty.ROTATION, 2.5f * sway - 4 * walk);
        set("torso", BoneProperty.ROTATION, torso);
        set("torso", BoneProperty.OFFSET_Y, -10 * Math.abs(walk));
        set("torso", BoneProperty.SCALE_Y, 1 + 0.012f * MathUtils.sin(BREATH_HZ * t));
        set("head", BoneProperty.ROTATION, headTilt.value() + 2 * MathUtils.sin(1.3f * t));
        set("armFront", BoneProperty.ROTATION, armFront.value());
        set("forearmFront", BoneProperty.ROTATION, forearmFront.value());
        set("staff", BoneProperty.ROTATION, staffTilt.value() - torso - armFront.value() - forearmFront.value());
        set("armBack", BoneProperty.ROTATION, armBack.value() + 3 * sway);
        set("forearmBack", BoneProperty.ROTATION, forearmBack.value());
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * RAISE_LEAD);
        float aF = REST_ARM_FRONT, fF = REST_FOREARM_FRONT, aB = REST_ARM_BACK, fB = REST_FOREARM_BACK;
        float tilt = 0, tLean = 0, tHead = 0;
        if (stance == Stance.WIND_UP) {
            aF = REST_ARM_FRONT + 165 * tele;
            fF = -30;
            tilt = -60 * tele;
            tLean = -8 * tele;
            tHead = -6 * tele;
        } else if (stance == Stance.SWEEP) {
            aF = OVERHEAD_FORWARD;
            fF = -5;
            tilt = 100;
            tLean = 12;
            tHead = 6;
        } else if (stance == Stance.CHANNEL) {
            aB = REST_ARM_BACK + 35 * tele;
            fB = -70 * tele;
            tLean = -5 * tele;
            tHead = -8 * tele;
        } else if (stance == Stance.CAST) {
            aB = -125;
            fB = 5;
            tLean = 10;
            tHead = 4;
        } else if (stance == Stance.SUMMON) {
            aF = -140 * tele;
            fF = -10;
            aB = -150 * tele;
            fB = -10;
            tHead = -10 * tele;
        }
        if (!boss.isAlive()) {
            tLean = -15;
            tHead = 20;
        }
        float sinkTarget = boss.isAlive() ? 0 : SINK_DEPTH;
        sink += (sinkTarget - sink) * Math.min(1, (boss.isAlive() ? 10 : 1.5f) * dt);
        if (Math.abs(boss.body().vx) > 1) walkPhase += dt * 6;

        armFront.setTarget(aF);
        forearmFront.setTarget(fF);
        armBack.setTarget(aB);
        forearmBack.setTarget(fB);
        staffTilt.setTarget(tilt);
        lean.setTarget(tLean);
        headTilt.setTarget(tHead);
        for (Spring s : new Spring[]{armFront, forearmFront, armBack, forearmBack, staffTilt, lean, headTilt}) s.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
