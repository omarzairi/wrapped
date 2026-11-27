package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Seth. His art faces right; rotations are clockwise on screen when he faces right, so a
 * hanging arm swings forward with a negative angle and the torso leans forward with a positive one. The sceptre
 * bone cancels the arm's turn so the sceptre keeps its own tilt. He raises the sceptre overhead to call the storm,
 * flings his arms wide to split into shades, and his cape streams behind him.
 * Which attack runs is never asked: the stance and the telegraph drive the pose.
 */
public final class SethPoser implements BossAnimator {
    private static final float SINK_DEPTH = 1100, BREATH_HZ = 1.4f, RAISE_LEAD = 1.8f;
    private static final float REST_ARM_FRONT = -8, REST_FOREARM_FRONT = 0, REST_ARM_BACK = 6, REST_FOREARM_BACK = 45;
    /** The sweep's end, written past 180 degrees so the arm goes on over the top from the raised-back wind-up. */
    private static final float OVERHEAD_FORWARD = 250;

    private final Skeleton skeleton;
    private Spring armFront, forearmFront, armBack, forearmBack, scepterTilt, lean, headTilt;
    private float sink, walkPhase;

    public SethPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetSprings();
    }

    private void resetSprings() {
        armFront = new Spring(REST_ARM_FRONT, 420, 28);
        forearmFront = new Spring(REST_FOREARM_FRONT, 420, 28);
        armBack = new Spring(REST_ARM_BACK, 360, 26);
        forearmBack = new Spring(REST_FOREARM_BACK, 360, 26);
        scepterTilt = new Spring(0, 420, 28);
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
        float walk = MathUtils.sin(walkPhase), sway = MathUtils.sin(1.3f * t);
        float torso = lean.value() + 1.2f * MathUtils.sin(1.1f * t);

        set("root", BoneProperty.OFFSET_Y, sink);
        set("legFront", BoneProperty.ROTATION, 18 * walk);
        set("legBack", BoneProperty.ROTATION, -18 * walk);
        set("skirt", BoneProperty.ROTATION, 2 * sway - 4 * walk);
        set("torso", BoneProperty.ROTATION, torso);
        set("torso", BoneProperty.OFFSET_Y, -8 * Math.abs(walk));
        set("torso", BoneProperty.SCALE_Y, 1 + 0.012f * MathUtils.sin(BREATH_HZ * t));
        set("cape", BoneProperty.ROTATION, 4 * sway - 0.5f * torso + 6 * Math.abs(walk));
        set("head", BoneProperty.ROTATION, headTilt.value() + 2 * MathUtils.sin(1.6f * t));
        set("armFront", BoneProperty.ROTATION, armFront.value());
        set("forearmFront", BoneProperty.ROTATION, forearmFront.value());
        set("scepter", BoneProperty.ROTATION, scepterTilt.value() - torso - armFront.value() - forearmFront.value());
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
            fF = -20;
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
            aF = REST_ARM_FRONT - 87 * tele;
            fF = 0;
            tilt = -5;
            aB = REST_ARM_BACK - 40 * tele;
            fB = 20;
            tLean = -6 * tele;
            tHead = -10 * tele;
        } else if (stance == Stance.CAST) {
            aF = -105;
            fF = 15;
            tilt = 8;
            aB = 70;
            fB = 60;
            tLean = 8;
            tHead = -4;
        } else if (stance == Stance.SUMMON) {
            aF = REST_ARM_FRONT - 62 * tele;
            fF = 30 * tele;
            aB = REST_ARM_BACK + 100 * tele;
            fB = REST_FOREARM_BACK + 65 * tele;
            tLean = -10 * tele;
            tHead = -12 * tele;
        }
        if (!boss.isAlive()) {
            tLean = -15;
            tHead = 20;
        }
        float sinkTarget = boss.isAlive() ? 0 : SINK_DEPTH;
        sink += (sinkTarget - sink) * Math.min(1, (boss.isAlive() ? 10 : 1.2f) * dt);
        if (Math.abs(boss.body().vx) > 1) walkPhase += dt * 6;

        armFront.setTarget(aF);
        forearmFront.setTarget(fF);
        armBack.setTarget(aB);
        forearmBack.setTarget(fB);
        scepterTilt.setTarget(tilt);
        lean.setTarget(tLean);
        headTilt.setTarget(tHead);
        for (Spring s : new Spring[]{armFront, forearmFront, armBack, forearmBack, scepterTilt, lean, headTilt}) s.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
