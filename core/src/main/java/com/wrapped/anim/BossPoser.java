package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.LungeBite;
import com.wrapped.boss.SubmergeErupt;
import com.wrapped.boss.TailSweep;

/**
 * Procedural animation for Sobek. The art faces left, so "forward" (toward the hero) is a negative
 * (counter-clockwise) rotation and raising the jaws is positive; rig space is y-down, so sinking is +offsetY.
 */
public final class BossPoser {
    private static final float SINK_DEPTH = 540, BREATH_HZ = 1.8f;

    private final Skeleton skeleton;
    private final Rectangle scratch = new Rectangle();
    private Spring squashX, squashY, lean, headTilt;
    private float sink, walkPhase;
    private boolean wasDashing, wasErupting;

    public BossPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
        resetSprings();
    }

    /** Forgets the previous boss: springs at rest and the sink matching the new boss, so a fresh boss never pops in. */
    public void reset(Boss boss) {
        resetSprings();
        sink = boss.body().submerged ? SINK_DEPTH : 0;
        walkPhase = 0;
        wasDashing = wasErupting = false;
    }

    private void resetSprings() {
        squashX = new Spring(1, 320, 13);
        squashY = new Spring(1, 320, 13);
        lean = new Spring(0, 170, 15);
        headTilt = new Spring(0, 200, 16);
    }

    /** The source art faces left, so it is mirrored whenever the boss faces right. */
    public static int artFacing(BossBody body) {
        return -body.facing;
    }

    public float squashX() {
        return squashX.value();
    }

    public float squashY() {
        return squashY.value();
    }

    public void pose(Boss boss, float dt) {
        float t = boss.time();
        AttackPattern attack = boss.currentAttack();
        BossBody body = boss.body();
        boolean dashing = attack instanceof LungeBite && attack.hitbox(body, scratch);
        boolean sweeping = attack instanceof TailSweep && attack.hitbox(body, scratch);
        boolean erupting = attack instanceof SubmergeErupt && attack.hitbox(body, scratch);
        if (dt > 0) updateTargets(boss, attack, dashing, erupting, dt);

        float walkBob = Math.abs(MathUtils.sin(walkPhase));
        float sweepWhip = sweeping ? 12 * MathUtils.sin(MathUtils.PI2 * 14 * t) : 0;
        float rage = "ENRAGED".equals(boss.phase().id()) ? 2 * MathUtils.sin(MathUtils.PI2 * 20 * t) : 0;

        set("root", BoneProperty.OFFSET_Y, sink);
        set("legs", BoneProperty.ROTATION, 4 * MathUtils.sin(walkPhase));
        set("body", BoneProperty.ROTATION, lean.value() + sweepWhip);
        set("body", BoneProperty.OFFSET_Y, 10 * walkBob);
        set("body", BoneProperty.SCALE_Y, 1 + 0.015f * MathUtils.sin(BREATH_HZ * t));
        set("head", BoneProperty.ROTATION, headTilt.value() + rage + 1.5f * MathUtils.sin(1.1f * t));
    }

    private void updateTargets(Boss boss, AttackPattern attack, boolean dashing, boolean erupting, float dt) {
        BossBody body = boss.body();
        float tele = attack == null ? 0 : attack.telegraph();
        float tLean = 6 * tele, tHead = 14 * tele, tSquashX = 1, tSquashY = 1;
        if (dashing) {
            tLean = -18;
            tHead = -4;
            tSquashX = 1.15f;
            tSquashY = 0.93f;
            if (!wasDashing) kick(1.22f, 0.86f);
        }
        if (erupting) {
            tHead = 10;
            tSquashY = 1.12f;
            if (!wasErupting) kick(0.82f, 1.3f);
        }
        if (!boss.isAlive()) {
            tLean = 22;
            tHead = 18;
        }
        wasDashing = dashing;
        wasErupting = erupting;

        boolean under = body.submerged || !boss.isAlive();
        float sinkRate = body.submerged ? 10 : boss.isAlive() ? 18 : 1.2f;
        sink += ((under ? SINK_DEPTH : 0) - sink) * Math.min(1, sinkRate * dt);

        if (Math.abs(body.vx) > 1 && !dashing) walkPhase += dt * 7;

        lean.setTarget(tLean);
        headTilt.setTarget(tHead);
        squashX.setTarget(tSquashX);
        squashY.setTarget(tSquashY);
        lean.update(dt);
        headTilt.update(dt);
        squashX.update(dt);
        squashY.update(dt);
    }

    private void kick(float x, float y) {
        squashX.kick(x);
        squashY.kick(y);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
