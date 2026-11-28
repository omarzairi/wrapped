package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.events.EventBus;
import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnubisPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena hall = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Boss anubis = new AnubisArenaFactory().createRoomBoss("anubis", new EventBus(), new RandomXS128(4), hall, 1600, FLOOR);
    private final Skeleton skeleton;
    private final BossAnimator poser;

    AnubisPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/anubis.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new AnubisPoser(skeleton);
        poser.reset(anubis);
    }

    private void frame(float heroX) {
        anubis.track(heroX, FLOOR);
        anubis.update(DT);
        skeleton.resetPose();
        poser.pose(anubis, DT);
        skeleton.setPlacement(anubis.x(), anubis.y(), poser.facing(anubis.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    private boolean until(String attack, Stance stance, float heroX, int settle) {
        for (int i = 0; i < 60 * 30; i++) {
            frame(heroX);
            if (anubis.currentAttack() != null && attack.equals(anubis.currentAttack().name()) && anubis.currentAttack().stance() == stance) {
                for (int k = 0; k < settle; k++) frame(heroX);
                return true;
            }
        }
        return false;
    }

    private Vector2 at(String anchor) {
        return skeleton.anchor(anchor, new Vector2());
    }

    private float rotation(String bone) {
        return skeleton.bone(bone).get(BoneProperty.ROTATION);
    }

    @Test
    void hisArtFacesRightAndHeTurnsToFaceThePrince() {
        for (int i = 0; i < 30; i++) frame(2200);
        assertEquals(1, poser.facing(anubis.body()));
        assertTrue(at("eye").x > anubis.x(), "his snout points at the prince on the right");
        for (int i = 0; i < 30; i++) frame(1000);
        assertTrue(at("eye").x < anubis.x(), "and at the prince on the left, once he has turned");
    }

    @Test
    void hisHeadSitsOnHisShouldersAtHisFullHeight() {
        for (int i = 0; i < 30; i++) frame(1700);
        float eye = at("eye").y - anubis.y();
        assertTrue(eye > 0.8f * anubis.body().height && eye < 1.05f * anubis.body().height, "his eyes are at " + eye + " of " + anubis.body().height);
    }

    @Test
    void hisCapeFallsFromHisShouldersPastHisKnees() {
        for (int i = 0; i < 30; i++) frame(2200);
        float hem = at("capeHem").y - anubis.y();
        assertTrue(hem < 0.3f * anubis.body().height, "a cape, not a waist cloth: its hem hangs " + hem + " above his feet");
    }

    @Test
    void hisArmsOnlyBendTheWayShouldersElbowsAndWristsCan() {
        String[] bones = {"armFront", "forearmFront", "armBack", "forearmBack", "khopesh"};
        float[][] range = {{-150, 45}, {-45, 95}, {-130, 45}, {-60, 80}, {-40, 130}};
        float[][] seen = new float[bones.length][];
        for (int k = 0; k < bones.length; k++) seen[k] = new float[]{Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i < 60 * 45; i++) {
            if (i == 60 * 15) anubis.takeHit(anubis.maxHp() / 2, 1);
            frame((i / 150) % 2 == 0 ? 2300 : 900);
            for (int k = 0; k < bones.length; k++) {
                seen[k][0] = Math.min(seen[k][0], rotation(bones[k]));
                seen[k][1] = Math.max(seen[k][1], rotation(bones[k]));
            }
        }
        for (int k = 0; k < bones.length; k++) {
            assertTrue(seen[k][0] >= range[k][0] && seen[k][1] <= range[k][1],
                    bones[k] + " swung through " + seen[k][0] + ".." + seen[k][1] + ", outside " + range[k][0] + ".." + range[k][1]);
        }
    }

    @Test
    void heTurnsAroundEdgeOnInsteadOfFlippingInOneFrame() {
        float last = poser.facing(anubis.body()) * poser.squashX(), biggestStep = 0;
        for (int i = 0; i < 60 * 30; i++) {
            frame((i / 150) % 2 == 0 ? 2300 : 900);
            float drawn = poser.facing(anubis.body()) * poser.squashX();
            biggestStep = Math.max(biggestStep, Math.abs(drawn - last));
            last = drawn;
        }
        assertTrue(biggestStep < 0.4f, "his drawn width jumped by " + biggestStep + " in one frame");
    }

    @Test
    void theKhopeshSlashesThroughTheSpaceInFrontOfHim() {
        assertTrue(until("shadow_step", Stance.SWEEP, 1900, 8), "he stepped out of the shadows and slashed");
        int facing = anubis.body().facing;
        float reach = (at("blade").x - anubis.x()) * facing;
        assertTrue(reach > 1.5f * anubis.body().halfWidth, "the blade cuts in front of him: " + reach);
        assertTrue(at("blade").y < at("eye").y, "swung down, not held up by his face");
    }

    @Test
    void heReachesHisClawTowardThePrinceToHurlASoulLance() {
        assertTrue(until("soul_lance", Stance.CAST, 1000, 8), "he hurled a lance");
        int facing = anubis.body().facing;
        assertTrue((at("palm").x - at("eye").x) * facing > 20, "his claw reaches out past his snout: " + (at("palm").x - at("eye").x) * facing);
    }

    @Test
    void heSinksIntoTheShadowsWhileVanished() {
        assertTrue(until("shadow_step", Stance.DIVE, 1900, 10), "he stepped into the shadows");
        assertTrue(at("eye").y < anubis.y() - 500, "out of sight: eye at " + (at("eye").y - anubis.y()));
    }
}
