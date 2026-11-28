package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.events.EventBus;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ScorpionPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena lair = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Boss scorpion = new ApepArenaFactory().createRoomBoss("scorpion", new EventBus(), new RandomXS128(6), lair, 1500, FLOOR);
    private final Skeleton skeleton;
    private final BossAnimator poser;

    ScorpionPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/scorpion.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new ScorpionPoser(skeleton);
        poser.reset(scorpion);
    }

    private void frame(float heroX) {
        scorpion.track(heroX, FLOOR);
        scorpion.update(DT);
        skeleton.resetPose();
        poser.pose(scorpion, DT);
        skeleton.setPlacement(scorpion.x(), scorpion.y(), poser.facing(scorpion.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    private boolean until(String attack, Stance stance, float heroX, int settle) {
        for (int i = 0; i < 60 * 30; i++) {
            frame(heroX);
            if (scorpion.currentAttack() != null && attack.equals(scorpion.currentAttack().name()) && scorpion.currentAttack().stance() == stance) {
                for (int k = 0; k < settle; k++) frame(heroX);
                return true;
            }
        }
        return false;
    }

    private Vector2 at(String anchor) {
        return skeleton.anchor(anchor, new Vector2());
    }

    @Test
    void itStandsOnItsFeetWithItsStingerCurledHighOverItsBack() {
        for (int i = 0; i < 40; i++) frame(1700);
        for (String foot : new String[]{"footNearFront", "footNearBack"}) {
            assertTrue(Math.abs(at(foot).y - FLOOR) < 30, foot + " planted on the floor: " + (at(foot).y - FLOOR));
        }
        assertTrue(at("sting").y > at("eye").y + 40, "the stinger rides above its head: " + at("sting").y + " vs " + at("eye").y);
        assertTrue(at("eye").x > scorpion.x(), "it faces the prince on its right");
    }

    @Test
    void itsFeetStayPlantedWhileItCrouchesToRush() {
        assertTrue(until("lunge_bite", Stance.WIND_UP, 1700, 15), "it wound up its rush");
        assertTrue(Math.abs(at("footNearFront").y - FLOOR) < 30, "feet on the floor: " + (at("footNearFront").y - FLOOR));
    }

    @Test
    void itWhipsTheStingerForwardAndDownToStrike() {
        for (int i = 0; i < 40; i++) frame(1700);
        float restY = at("sting").y;
        assertTrue(until("tail_strike", Stance.SWEEP, 1700, 8), "it struck");
        int facing = scorpion.body().facing;
        assertTrue((at("sting").x - scorpion.x()) * facing > scorpion.body().halfWidth * 0.5f, "the stinger comes down in front of it: "
                + (at("sting").x - scorpion.x()) * facing);
        assertTrue(at("sting").y < restY - 30, "and low: " + at("sting").y + " from " + restY);
    }

    @Test
    void itTurnsAroundEdgeOnInsteadOfFlippingInOneFrame() {
        float last = poser.facing(scorpion.body()) * poser.squashX(), biggest = 0;
        for (int i = 0; i < 60 * 20; i++) {
            frame((i / 150) % 2 == 0 ? 2300 : 700);
            float drawn = poser.facing(scorpion.body()) * poser.squashX();
            biggest = Math.max(biggest, Math.abs(drawn - last));
            last = drawn;
        }
        assertTrue(biggest < 0.4f, "its drawn width jumped by " + biggest + " in one frame");
    }
}
