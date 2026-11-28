package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SethPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena storm = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Boss seth = new SethArenaFactory().createRoomBoss("seth", new EventBus(), new RandomXS128(2), storm, 1600, FLOOR);
    private final Skeleton skeleton;
    private final BossAnimator poser;

    SethPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/seth.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new SethPoser(skeleton);
        poser.reset(seth);
    }

    private void frame(float heroX) {
        seth.track(heroX, FLOOR);
        seth.update(DT);
        skeleton.resetPose();
        poser.pose(seth, DT);
        skeleton.setPlacement(seth.x(), seth.y(), poser.facing(seth.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    /** Runs until the named attack shows the stance at a full telegraph, plus a few frames for the springs. */
    private boolean until(String attack, Stance stance, float heroX) {
        for (int i = 0; i < 60 * 20; i++) {
            frame(heroX);
            if (seth.currentAttack() != null && attack.equals(seth.currentAttack().name()) && seth.currentAttack().stance() == stance) {
                boolean windingUp = stance == Stance.WIND_UP || stance == Stance.CHANNEL || stance == Stance.SUMMON;
                if (windingUp && seth.currentAttack().telegraph() < 0.85f) continue;
                for (int k = 0; k < 4; k++) frame(heroX);
                return true;
            }
        }
        return false;
    }

    private Vector2 at(String anchor) {
        return skeleton.anchor(anchor, new Vector2());
    }

    @Test
    void artFacesRightSoItIsMirroredOnlyFacingLeft() {
        for (int i = 0; i < 30; i++) frame(2200);
        assertEquals(1, poser.facing(seth.body()));
        assertTrue(at("eye").x > seth.x(), "his snout points at the prince on the right");
        for (int i = 0; i < 30; i++) frame(1000);
        assertTrue(at("eye").x < seth.x(), "and at the prince on the left, once he has turned");
    }

    /** A long fight with the prince crossing from side to side, into the second phase, so every attack and turn is seen. */
    private void fight(Runnable eachFrame) {
        for (int i = 0; i < 60 * 45; i++) {
            if (i == 60 * 15) seth.takeHit(seth.maxHp() / 2, 1);
            frame((i / 150) % 2 == 0 ? 2300 : 900);
            eachFrame.run();
        }
    }

    private float rotation(String bone) {
        return skeleton.bone(bone).get(BoneProperty.ROTATION);
    }

    @Test
    void hisArmsOnlyBendTheWayShouldersElbowsAndWristsCan() {
        float[][] range = {{-150, 45}, {-45, 95}, {-70, 75}, {0, 100}};
        String[] bones = {"armFront", "forearmFront", "armBack", "forearmBack"};
        float[][] seen = new float[4][];
        for (int k = 0; k < 4; k++) seen[k] = new float[]{Float.MAX_VALUE, -Float.MAX_VALUE};
        float[] wrist = {Float.MAX_VALUE, -Float.MAX_VALUE};
        fight(() -> {
            for (int k = 0; k < 4; k++) {
                seen[k][0] = Math.min(seen[k][0], rotation(bones[k]));
                seen[k][1] = Math.max(seen[k][1], rotation(bones[k]));
            }
            wrist[0] = Math.min(wrist[0], rotation("scepter"));
            wrist[1] = Math.max(wrist[1], rotation("scepter"));
        });
        for (int k = 0; k < 4; k++) {
            assertTrue(seen[k][0] >= range[k][0] && seen[k][1] <= range[k][1],
                    bones[k] + " swung through " + seen[k][0] + ".." + seen[k][1] + ", outside " + range[k][0] + ".." + range[k][1]);
        }
        assertTrue(wrist[0] >= -30 && wrist[1] <= 130, "his wrist bent through " + wrist[0] + ".." + wrist[1]);
    }

    @Test
    void hisCapeFallsFromHisShouldersPastHisKnees() {
        for (int i = 0; i < 30; i++) frame(2200);
        float hem = at("capeHem").y - seth.y();
        assertTrue(hem < 0.25f * seth.body().height, "a cape, not a waist cloth: its hem hangs " + hem + " above his feet");
    }

    @Test
    void heTurnsAroundEdgeOnInsteadOfFlippingInOneFrame() {
        float[] last = {poser.facing(seth.body()) * poser.squashX()}, biggestStep = {0};
        fight(() -> {
            float drawn = poser.facing(seth.body()) * poser.squashX();
            biggestStep[0] = Math.max(biggestStep[0], Math.abs(drawn - last[0]));
            last[0] = drawn;
        });
        assertTrue(biggestStep[0] < 0.4f, "his drawn width jumped by " + biggestStep[0] + " in one frame");
    }

    @Test
    void sceptreStandsBesideHimAtRest() {
        for (int i = 0; i < 30; i++) frame(1650);
        Vector2 head = at("scepterHead");
        assertTrue(head.y - seth.y() > 150, "the sceptre's Set-animal head stands high, at " + (head.y - seth.y()));
        assertTrue(Math.abs(head.x - seth.x()) < 1.6f * seth.body().halfWidth, "held beside him, dx " + (head.x - seth.x()));
    }

    @Test
    void heRaisesTheSceptreInFrontOfHisFaceToCallTheStorm() {
        assertTrue(until("lightning_columns", Stance.CHANNEL, 1000), "he called lightning");
        int facing = seth.body().facing;
        Vector2 head = at("scepterHead"), eye = at("eye");
        assertTrue(head.y > eye.y + 40, "the sceptre is raised above his eyes: " + head.y + " vs eye " + eye.y);
        assertTrue((head.x - eye.x) * facing > 20, "and held out in front of his face, never across it: dx " + (head.x - eye.x) * facing);
    }
}
