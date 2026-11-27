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
        seth.body().facing = 1;
        assertEquals(1, poser.facing(seth.body()));
        frame(2200);
        assertTrue(at("eye").x > seth.x(), "his snout points at the prince on the right");
        for (int i = 0; i < 5; i++) frame(1000);
        assertTrue(at("eye").x < seth.x(), "and at the prince on the left");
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
