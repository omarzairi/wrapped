package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;
import com.wrapped.boss.Stance;

/**
 * Animation for a one-piece stand-in puppet (a boss whose parts sheet has not arrived): it breathes and bobs, leans
 * back through a wind-up and into a strike, and drops out of sight while the boss has vanished (submerged). Its art
 * faces right.
 */
public final class StandInPoser implements BossAnimator {
    private static final float HIDDEN = -4000;
    private final Skeleton skeleton;
    private final Spring lean = new Spring(0, 200, 16);

    public StandInPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
    }

    @Override
    public void reset(Boss boss) {
        lean.setTarget(0);
    }

    @Override
    public void pose(Boss boss, float dt) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        float tele = attack == null ? 0 : attack.telegraph();
        float target = stance == Stance.WIND_UP || stance == Stance.CHANNEL || stance == Stance.SUMMON ? -7 * tele
                : stance == Stance.SWEEP || stance == Stance.CAST ? 9 : 0;
        if (!boss.isAlive()) target = -12;
        lean.setTarget(target);
        if (dt > 0) lean.update(dt);
        float t = boss.time();
        skeleton.bone("body").set(BoneProperty.ROTATION, lean.value());
        skeleton.bone("body").set(BoneProperty.SCALE_Y, 1 + 0.015f * MathUtils.sin(1.5f * t));
        skeleton.bone("root").set(BoneProperty.OFFSET_Y, boss.isAlive() && boss.body().submerged ? HIDDEN : 6 * MathUtils.sin(1.2f * t));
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
}
