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

class AmmitPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena den = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Boss ammit = new AnubisArenaFactory().createRoomBoss("ammit", new EventBus(), new RandomXS128(5), den, 1600, FLOOR);
    private final Skeleton skeleton;
    private final BossAnimator poser;

    AmmitPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/ammit.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new AmmitPoser(skeleton);
        poser.reset(ammit);
    }

    private void frame(float heroX) {
        ammit.track(heroX, FLOOR);
        ammit.update(DT);
        skeleton.resetPose();
        poser.pose(ammit, DT);
        skeleton.setPlacement(ammit.x(), ammit.y(), poser.facing(ammit.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    private boolean until(String attack, Stance stance, float heroX, int settle) {
        for (int i = 0; i < 60 * 30; i++) {
            frame(heroX);
            if (ammit.currentAttack() != null && attack.equals(ammit.currentAttack().name()) && ammit.currentAttack().stance() == stance) {
                for (int k = 0; k < settle; k++) frame(heroX);
                return true;
            }
        }
        return false;
    }

    private float rotation(String bone) {
        return skeleton.bone(bone).get(BoneProperty.ROTATION);
    }

    @Test
    void herArtFacesRightAndSheTurnsEdgeOnToFaceThePrince() {
        for (int i = 0; i < 30; i++) frame(2200);
        assertEquals(1, poser.facing(ammit.body()));
        assertTrue(skeleton.anchor("eye", new Vector2()).x > ammit.x(), "her snout points at the prince on the right");
        float last = poser.facing(ammit.body()) * poser.squashX(), biggestStep = 0;
        for (int i = 0; i < 40; i++) {
            frame(1000);
            float drawn = poser.facing(ammit.body()) * poser.squashX();
            biggestStep = Math.max(biggestStep, Math.abs(drawn - last));
            last = drawn;
        }
        assertTrue(skeleton.anchor("eye", new Vector2()).x < ammit.x(), "and at the prince on the left");
        assertTrue(biggestStep < 0.4f, "her drawn width jumped by " + biggestStep);
    }

    @Test
    void herJawsGapeOnTheLungeAndSnapShutAfter() {
        assertTrue(until("lunge_bite", Stance.LUNGE, 1100, 8), "she lunged");
        assertTrue(rotation("jaw") > 25, "jaws open wide: " + rotation("jaw"));
        assertTrue(until("lunge_bite", Stance.RECOVER, 1100, 12), "she recovered");
        assertTrue(rotation("jaw") < 8, "jaws snapped shut: " + rotation("jaw"));
    }

    @Test
    void herJawAndLegsOnlyMoveTheWayABeastsCan() {
        float[] jaw = {Float.MAX_VALUE, -Float.MAX_VALUE}, legs = {Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i < 60 * 40; i++) {
            if (i == 60 * 12) ammit.takeHit(ammit.maxHp() / 2, 1);
            frame((i / 140) % 2 == 0 ? 2300 : 900);
            jaw[0] = Math.min(jaw[0], rotation("jaw"));
            jaw[1] = Math.max(jaw[1], rotation("jaw"));
            for (String leg : new String[]{"legFrontNear", "legFrontFar", "legBackNear", "legBackFar"}) {
                legs[0] = Math.min(legs[0], rotation(leg));
                legs[1] = Math.max(legs[1], rotation(leg));
            }
        }
        assertTrue(jaw[0] >= -1 && jaw[1] <= 45, "her jaw swung through " + jaw[0] + ".." + jaw[1]);
        assertTrue(legs[0] >= -35 && legs[1] <= 35, "her legs swung through " + legs[0] + ".." + legs[1]);
        assertTrue(legs[1] - legs[0] > 15, "but they do stride");
    }

    @Test
    void herPawsStayPlantedWhileSheCrouchesToSpring() {
        assertTrue(until("lunge_bite", Stance.WIND_UP, 1100, 25), "she crouched");
        for (String paw : new String[]{"pawFront", "pawBack"}) {
            float above = skeleton.anchor(paw, new Vector2()).y - FLOOR;
            assertTrue(Math.abs(above) < 8, paw + " left the floor by " + above);
        }
    }

    @Test
    void sheRoarsWithHerHeadUpAndJawsWide() {
        ammit.takeHit(ammit.maxHp() / 2, 1);
        assertTrue(until("devour_roar", Stance.CAST, 1100, 8), "she roared");
        assertTrue(rotation("jaw") > 30, "jaws wide: " + rotation("jaw"));
    }
}
