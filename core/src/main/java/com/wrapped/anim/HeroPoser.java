package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroTuning;

/**
 * Procedural animation: turns the hero's movement into a pose every frame (breathing, run cycle, lean,
 * airborne poses, squash and stretch). Rig space is y-down, so "up" offsets are negative.
 */
public final class HeroPoser {
    private final Skeleton skeleton;
    private final Spring squashX = new Spring(1, 320, 13), squashY = new Spring(1, 320, 13), lean = new Spring(0, 170, 15);
    private float runPhase, legBack, legFront, liftBack, liftFront, bob, headBob, arm;

    public HeroPoser(Skeleton skeleton) {
        this.skeleton = skeleton;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(HeroJumped.class, e -> kickSquash(0.78f, 1.30f));
        bus.subscribe(HeroLanded.class, e -> kickSquash(1.08f + 0.3f * e.impact(), 0.94f - 0.28f * e.impact()));
    }

    private void kickSquash(float x, float y) {
        squashX.kick(x);
        squashY.kick(y);
    }

    public float squashX() {
        return squashX.value();
    }

    public float squashY() {
        return squashY.value();
    }

    public void pose(Hero hero, float dt) {
        if (dt > 0) updateTargets(hero, dt);
        float t = hero.time();
        float bodyRot = lean.value();
        boolean hurt = hero.state().form() == HeroForm.BA;
        set("legBack", BoneProperty.ROTATION, legBack);
        set("legBack", BoneProperty.OFFSET_Y, -liftBack);
        set("legFront", BoneProperty.ROTATION, legFront);
        set("legFront", BoneProperty.OFFSET_Y, -liftFront);
        set("body", BoneProperty.ROTATION, bodyRot);
        set("body", BoneProperty.OFFSET_Y, -bob);
        set("body", BoneProperty.SCALE_Y, 1 + 0.012f * MathUtils.sin(t * 2.4f));
        set("head", BoneProperty.ROTATION, -0.45f * bodyRot + 1.2f * MathUtils.sin(t * 1.3f) + (hurt ? 10 : 0));
        set("head", BoneProperty.OFFSET_Y, -headBob);
        set("arm", BoneProperty.ROTATION, arm);
    }

    private void updateTargets(Hero hero, float dt) {
        float t = hero.time(), vx = hero.body().vx, vy = hero.body().vy;
        float speed = Math.min(1, Math.abs(vx) / HeroTuning.RUN_SPEED);
        HeroForm form = hero.state().form();
        float tLegB, tLegF, tLiftB = 0, tLiftF = 0, tBob, tHead, tArm, tLean;
        float tSquashX = 1, tSquashY = 1;

        if (form == HeroForm.SHEUT) {
            tLegB = 34; tLegF = 18; tBob = 10; tHead = 0; tArm = 40; tLean = 24;
            tSquashX = 1.22f;
            tSquashY = 0.86f;
        } else if (form == HeroForm.AKH) {
            float drift = MathUtils.sin(2.2f * t);
            tLegB = 14 + 6 * drift; tLegF = -8 - 6 * drift; tLiftB = 6; tLiftF = 14; tBob = 0; tHead = -4;
            tArm = -115 + 8 * MathUtils.sin(3.1f * t);
            tLean = -8 + MathUtils.clamp(vx * hero.facing() / HeroTuning.RUN_SPEED * 10, -6, 10);
        } else if (hero.grounded()) {
            runPhase += dt * 15f * speed;
            float s = MathUtils.sin(runPhase), c = MathUtils.cos(runPhase), idle = 1 - speed;
            tLegB = 34 * s * speed;
            tLegF = -34 * s * speed;
            tLiftB = Math.max(0, c) * 46 * speed;
            tLiftF = Math.max(0, -c) * 46 * speed;
            tBob = 30 * Math.abs(s) * speed + 6 * MathUtils.sin(2.4f * t) * idle;
            tHead = 9 * MathUtils.sin(2 * runPhase - 0.9f) * speed + 7 * MathUtils.sin(2.4f * t - 0.8f) * idle;
            tArm = 14 * s * speed + 3 * MathUtils.sin(1.8f * t) * idle;
            tLean = 10 * speed;
        } else if (vy > 0) {
            tLegB = -30; tLegF = 24; tLiftB = 30; tLiftF = 40; tBob = 0; tHead = -6; tArm = -22;
            tLean = MathUtils.clamp(vx * hero.facing() / HeroTuning.RUN_SPEED * 8, -8, 8);
        } else {
            float flutter = MathUtils.sin(16 * t);
            tLegB = 14 + 5 * flutter; tLegF = -10 - 5 * flutter; tBob = 0; tHead = 8; tArm = 14;
            tLean = MathUtils.clamp(vx * hero.facing() / HeroTuning.RUN_SPEED * 8, -8, 8);
        }
        if (form == HeroForm.BA) {
            tLean = -18;
            tArm = -30;
        } else if (form == HeroForm.DEAD) {
            tLegB = 20; tLegF = -15; tLiftB = tLiftF = 0; tBob = -25; tHead = -10; tArm = -45; tLean = -32;
        }

        float k = 1 - (float) Math.exp(-22 * dt);
        legBack += (tLegB - legBack) * k;
        legFront += (tLegF - legFront) * k;
        liftBack += (tLiftB - liftBack) * k;
        liftFront += (tLiftF - liftFront) * k;
        bob += (tBob - bob) * k;
        headBob += (tHead - headBob) * k;
        arm += (tArm - arm) * k;
        lean.setTarget(tLean);
        squashX.setTarget(tSquashX);
        squashY.setTarget(tSquashY);
        lean.update(dt);
        squashX.update(dt);
        squashY.update(dt);
    }

    private void set(String bone, BoneProperty property, float value) {
        skeleton.bone(bone).set(property, value);
    }
}
