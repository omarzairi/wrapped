package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.LungeBite;
import com.wrapped.boss.SobekPhaseOne;
import com.wrapped.events.EventBus;
import com.wrapped.world.Arena;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 110;
    private final Arena arena = new Arena(2400, FLOOR, 80, List.of());
    private final Boss boss = new Boss("SOBEK", 40, 1600, arena, new SobekPhaseOne(), new RandomXS128(4), new EventBus());
    private final Skeleton skeleton;
    private final BossPoser poser;
    private final Vector2 v = new Vector2();

    BossPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/sobek.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new BossPoser(skeleton);
    }

    private void frame(float heroX) {
        boss.track(heroX, FLOOR);
        boss.update(DT);
        skeleton.resetPose();
        poser.pose(boss, DT);
        skeleton.setPlacement(boss.x(), boss.y(), BossPoser.artFacing(boss.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    private float jawHeight() {
        return skeleton.anchor("jaw", v).y - boss.y();
    }

    @Test
    void artFacesLeftSoPlacementIsMirrored() {
        boss.body().facing = 1;
        assertEquals(-1, BossPoser.artFacing(boss.body()));
        frame(2000);
        assertTrue(skeleton.anchor("jaw", v).x > boss.x(), "jaws point at the hero on the right");
    }

    @Test
    void posesTelegraphJawUp() {
        frame(1400);
        float rest = jawHeight();
        for (int i = 0; i < 300; i++) {
            frame(1400);
            if (boss.currentAttack() != null && boss.currentAttack().telegraph() > 0.8f) break;
        }
        assertTrue(boss.currentAttack() != null && boss.currentAttack().telegraph() > 0.8f, "reached a wind-up");
        assertTrue(jawHeight() > rest + 8, "jaws raised: rest=" + rest + " now=" + jawHeight());
    }

    @Test
    void lungeLeansTowardTheHero() {
        for (int i = 0; i < 600; i++) {
            frame(1400);
            if (boss.currentAttack() instanceof LungeBite && boss.attackHitbox(new com.badlogic.gdx.math.Rectangle())) break;
        }
        for (int i = 0; i < 8; i++) frame(1400);
        float chestX = skeleton.anchor("chest", v).x;
        assertTrue(chestX < boss.x() - 10, "upper body pitched toward the hero on the left, chest=" + chestX + " x=" + boss.x());
        assertTrue(poser.squashX() > 1.05f);
    }

    @Test
    void resetSnapsToANewBossStillUnderwater() {
        for (int i = 0; i < 30; i++) frame(1400);
        Boss next = new Boss("SOBEK", 40, 1600, arena, new SobekPhaseOne(), new RandomXS128(5), new EventBus());
        next.beginEntrance(700);
        poser.reset(next);
        skeleton.resetPose();
        poser.pose(next, DT);
        skeleton.setPlacement(next.x(), next.y(), BossPoser.artFacing(next.body()), poser.squashX(), poser.squashY());
        skeleton.update();
        assertTrue(skeleton.anchor("eye", v).y < FLOOR, "starts hidden, no pop-in then sink; eye y=" + v.y);
    }

    @Test
    void submergedSinks() {
        frame(1400);
        boss.body().submerged = true;
        for (int i = 0; i < 60; i++) {
            skeleton.resetPose();
            poser.pose(boss, DT);
            skeleton.setPlacement(boss.x(), boss.y(), BossPoser.artFacing(boss.body()), 1, 1);
            skeleton.update();
        }
        assertTrue(skeleton.anchor("eye", v).y < FLOOR, "even the eyes are under the water, eye y=" + v.y);
    }
}
