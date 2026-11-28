package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Procedural animation for Ammit the Devourer: crocodile head, lion forequarters, hippo hindquarters. Her art faces
 * right; rotations are clockwise on screen when she faces right, so a leg swings its foot forward with a negative
 * angle, the head lifts its snout with a negative one and the jaw drops open with a positive one.
 * She walks on diagonal pairs (near front with far back), crouches and glares before a lunge, gapes as she flies
 * and snaps her jaws shut on landing; coils her tail high and lashes it down to sweep; rears her head and roars with
 * her jaws wide, shuddering. A crouch drops her body while her legs hold her paws planted. The jaw and legs are {@link Joint}s, so nothing bends past what a beast can, and she
 * turns around edge-on instead of mirroring in one frame.
 */
public final class AmmitPoser implements BossAnimator {
    private static final float SINK_DEPTH = 900, STRIDE = 22, STRIDE_HZ = 7, BREATH_HZ = 1.6f, TAIL_DROOP = -18;
    private static final String[] LEGS = {"legFrontNear", "legBackFar", "legBackNear", "legFrontFar"};

    private final Skeleton skeleton;
    private Joint jaw;
    private final Joint[] legs = new Joint[4];
    private Spring headPitch, lean, crouch, tail;
    private Turn turn = new Turn(1);
    private float sink, walkPhase, shudder;

    public AmmitPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetJoints();
    }

    private void resetJoints() {
        jaw = new Joint(3, 0, 42, 600, 30);
        for (int i = 0; i < legs.length; i++) legs[i] = new Joint(0, -35, 35, 500, 40);
        headPitch = new Spring(0, 260, 20);
        lean = new Spring(0, 200, 18);
        crouch = new Spring(0, 260, 22);
        tail = new Spring(0, 160, 12);
    }

    @Override
    public void reset(Boss boss) {
        resetJoints();
        turn = new Turn(boss.body().facing);
        sink = 0;
        walkPhase = 0;
        shudder = 0;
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
        float drop = crouch.value() + 3 * MathUtils.sin(2 * walkPhase);
        set("root", BoneProperty.OFFSET_Y, sink);
        set("body", BoneProperty.OFFSET_Y, drop);
        set("body", BoneProperty.ROTATION, lean.value());
        set("body", BoneProperty.SCALE_Y, 1 + 0.015f * MathUtils.sin(BREATH_HZ * t));
        set("body", BoneProperty.OFFSET_X, shudder * MathUtils.sin(60 * t));
        set("head", BoneProperty.ROTATION, headPitch.value() + 2 * MathUtils.sin(1.4f * t));
        set("jaw", BoneProperty.ROTATION, jaw.value());
        set("tail", BoneProperty.ROTATION, tail.value() + 6 * MathUtils.sin(1.1f * t));
        for (int i = 0; i < legs.length; i++) {
            set(LEGS[i], BoneProperty.ROTATION, legs[i].value());
            set(LEGS[i], BoneProperty.OFFSET_Y, -drop);
        }
    }

    private void updateTargets(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        String name = attack == null ? "" : attack.name();
        float tele = attack == null ? 0 : Math.min(1, attack.telegraph() * 1.6f);
        float tJaw = 2 + 1.5f * MathUtils.sin(0.9f * boss.time()), tHead = 0, tLean = 0, tCrouch = 0, tTail = 0, tShudder = 0;
        float front = 0, back = 0;
        tTail = TAIL_DROOP;
        boolean striding = Math.abs(boss.body().vx) > 1;
        if (stance == Stance.WIND_UP && name.equals("lunge_bite")) {
            tCrouch = 40 * tele;
            tHead = 8 * tele;
            tJaw = 6 * tele;
            tLean = -4 * tele;
            tTail = TAIL_DROOP + 33 * tele;
        } else if (stance == Stance.LUNGE) {
            tCrouch = -20;
            tLean = 6;
            tHead = -6;
            tJaw = 38;
            front = -28;
            back = 28;
            tTail = 5;
            striding = false;
        } else if (stance == Stance.WIND_UP && name.equals("tail_sweep")) {
            tTail = TAIL_DROOP + 58 * tele;
            tCrouch = 25 * tele;
            tLean = -5 * tele;
            tHead = 6;
            tJaw = 10;
        } else if (stance == Stance.SWEEP) {
            tTail = -30;
            tLean = 6;
            tJaw = 15;
            front = -10;
            back = 10;
        } else if (stance == Stance.WIND_UP) {
            tHead = -25 * tele;
            tJaw = 15 * tele;
            tCrouch = 30 * tele;
            tLean = -6 * tele;
        } else if (stance == Stance.CAST) {
            tHead = -12;
            tJaw = 40;
            tLean = 4;
            tShudder = 4;
        } else if (stance == Stance.RECOVER) {
            tJaw = 0;
            tHead = 4;
        }
        if (!boss.isAlive()) {
            tHead = 20;
            tJaw = 20;
            striding = false;
        }
        sink += ((boss.isAlive() ? 0 : SINK_DEPTH) - sink) * Math.min(1, (boss.isAlive() ? 10 : 1.2f) * dt);
        if (striding) walkPhase += dt * STRIDE_HZ;
        float gait = striding ? STRIDE * MathUtils.sin(walkPhase) : 0;
        turn.follow(boss.body().facing, dt);

        jaw.aim(tJaw);
        jaw.update(dt);
        legs[0].aim(front + gait);
        legs[1].aim(back + gait);
        legs[2].aim(back - gait);
        legs[3].aim(front - gait);
        for (Joint leg : legs) leg.update(dt);
        headPitch.setTarget(tHead);
        lean.setTarget(tLean);
        crouch.setTarget(tCrouch);
        tail.setTarget(tTail);
        for (Spring s : new Spring[]{headPitch, lean, crouch, tail}) s.update(dt);
        shudder += (tShudder - shudder) * Math.min(1, 12 * dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
