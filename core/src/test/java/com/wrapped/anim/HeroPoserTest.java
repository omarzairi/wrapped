package com.wrapped.anim;

import com.wrapped.anim.rig.RigLoader;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.hero.HeroInput;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeroPoserTest {
    private static final String RIG = """
            { "imageScale": 0.165, "origin": [665, 1215],
              "bones": [ {"name": "root", "pivot": [665, 1215]},
                         {"name": "legBack", "parent": "root", "pivot": [545, 1112]},
                         {"name": "legFront", "parent": "root", "pivot": [775, 1112]},
                         {"name": "body", "parent": "root", "pivot": [655, 1090]},
                         {"name": "head", "parent": "body", "pivot": [620, 690]},
                         {"name": "arm", "parent": "body", "pivot": [510, 805]} ],
              "pieces": [] }
            """;

    private final HeroHarness h = new HeroHarness();
    private final Skeleton skeleton = Skeleton.build(RigLoader.parse(RIG), image -> null);
    private final HeroPoser poser = new HeroPoser(skeleton);

    private void play(HeroInput in, float seconds, float dt) {
        for (int i = 0; i < Math.max(1, Math.round(seconds / dt)); i++) {
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            h.hero.update(frame, dt);
            skeleton.resetPose();
            poser.pose(h.hero, dt);
        }
    }

    private float rot(String bone) {
        return skeleton.bone(bone).get(BoneProperty.ROTATION);
    }

    @Test
    void idleKeepsLegsNeutral() {
        play(input(), 1f, HeroHarness.DT);
        assertTrue(Math.abs(rot("legBack")) < 1f);
        assertTrue(Math.abs(rot("legFront")) < 1f);
    }

    @Test
    void runningSwingsLegsInOpposition() {
        HeroInput right = input();
        right.right = true;
        play(right, 0.3f, HeroHarness.DT);
        int samples = 0;
        for (int i = 0; i < 60; i++) {
            play(right, HeroHarness.DT, HeroHarness.DT);
            if (Math.abs(rot("legBack")) > 5) {
                samples++;
                assertTrue(Math.signum(rot("legBack")) == -Math.signum(rot("legFront")), "frame " + i);
            }
        }
        assertTrue(samples > 20);
    }

    @Test
    void dashLeansForward() {
        HeroInput dash = input();
        dash.dashPressed = true;
        play(dash, HeroHarness.DT, HeroHarness.DT);
        play(input(), 0.15f, HeroHarness.DT);
        assertEquals("SHEUT", h.hero.state().id());
        assertTrue(rot("body") > 18, "lean " + rot("body"));
    }

    @Test
    void akhPoseRaisesArmAndLeansBack() {
        while (!h.hero.sun().isFull()) h.bus.publish(new EnemyHit(0, 0, 1, false));
        HeroInput ult = input();
        ult.ultPressed = true;
        play(ult, HeroHarness.DT, HeroHarness.DT);
        play(input(), 0.8f, HeroHarness.DT);
        assertEquals("AKH", h.hero.state().id());
        assertTrue(rot("arm") < -60, "arm " + rot("arm"));
        assertTrue(rot("body") < 0, "lean " + rot("body"));
    }

    @Test
    void landingSquashesThenRecovers() {
        poser.listenTo(h.bus);
        h.bus.publish(new HeroLanded(0, 0, 1f));
        assertTrue(poser.squashY() < 0.8f);
        play(input(), 1f, HeroHarness.DT);
        assertEquals(1f, poser.squashY(), 0.02f);
    }

    @Test
    void poserStableAtLowFrameRate() {
        HeroInput mix = input();
        for (int i = 0; i < 300; i++) {
            mix.right = (i / 40) % 2 == 0;
            mix.left = !mix.right;
            mix.jumpPressed = i % 37 == 0;
            mix.jumpHeld = i % 37 < 10;
            mix.dashPressed = i % 53 == 0;
            mix.slashPressed = i % 29 == 0;
            play(mix, 1 / 30f, 1 / 30f);
            for (String bone : new String[]{"legBack", "legFront", "body", "head", "arm"}) {
                for (BoneProperty p : BoneProperty.values()) assertTrue(Float.isFinite(skeleton.bone(bone).get(p)), bone + " " + p);
            }
        }
        assertTrue(Float.isFinite(poser.squashX()) && Float.isFinite(poser.squashY()));
    }
}
