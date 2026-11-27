package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriestPoserTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena sanctum = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final Boss priest = new SobekArenaFactory().createMiniBoss(new EventBus(), new RandomXS128(2), sanctum, 1600, FLOOR);
    private final Skeleton skeleton;
    private final BossAnimator poser;
    private final Vector2 v = new Vector2();

    PriestPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/priest.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new PriestPoser(skeleton);
        poser.reset(priest);
    }

    private void frame(float heroX) {
        priest.track(heroX, FLOOR);
        priest.update(DT);
        skeleton.resetPose();
        poser.pose(priest, DT);
        skeleton.setPlacement(priest.x(), priest.y(), poser.facing(priest.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    /** Runs until the named attack shows the stance, plus a few frames for the springs; false if it never did. */
    private boolean until(String attack, Stance stance, float heroX) {
        for (int i = 0; i < 60 * 15; i++) {
            frame(heroX);
            if (priest.currentAttack() != null && attack.equals(priest.currentAttack().name()) && priest.currentAttack().stance() == stance) {
                if (stance == Stance.WIND_UP && priest.currentAttack().telegraph() < 0.85f) continue;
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
        priest.body().facing = 1;
        assertEquals(1, poser.facing(priest.body()));
        frame(2200);
        assertTrue(at("eye").x > priest.x(), "his snout points at the hero on the right");
        for (int i = 0; i < 5; i++) frame(1000);
        assertTrue(at("eye").x < priest.x(), "and at the hero on the left");
    }

    @Test
    void staffStandsUprightBesideHimAtRest() {
        for (int i = 0; i < 30; i++) frame(1650);
        Vector2 head = at("staffHead");
        assertTrue(head.y - priest.y() > 100, "the staff's crocodile head stands high, at " + (head.y - priest.y()));
        float halfWidth = priest.body().halfWidth;
        assertTrue(Math.abs(head.x - priest.x()) < 1.4f * halfWidth, "beside him, not thrown out, dx " + (head.x - priest.x()));
    }

    @Test
    void staffSweepRaisesTheStaffThenSwingsItAtTheHero() {
        for (int i = 0; i < 30; i++) frame(1300);
        float rest = at("staffHead").y;
        assertTrue(until("staff_sweep", Stance.WIND_UP, 1300));
        assertTrue(at("staffHead").y > rest + 30, "raised for the blow");
        assertTrue(until("staff_sweep", Stance.SWEEP, 1300));
        float reach = priest.x() - at("staffHead").x;
        while (priest.currentAttack() != null && priest.currentAttack().stance() == Stance.SWEEP) {
            frame(1300);
            reach = Math.max(reach, priest.x() - at("staffHead").x);
        }
        assertTrue(reach > 60, "swung out toward the hero on his left, reach " + reach);
    }

    @Test
    void volleyThrustsTheOpenHandAtTheHero() {
        for (int i = 0; i < 30; i++) frame(1300);
        float restReach = priest.x() - at("palm").x;
        assertTrue(until("water_volley", Stance.CAST, 1300));
        float reach = priest.x() - at("palm").x;
        assertTrue(reach > restReach + 25 && reach > 30, "the open hand thrust toward the hero, reach " + reach);
    }

    @Test
    void aDeadPriestSinksIntoTheWater() {
        for (int i = 0; i < 10; i++) frame(1300);
        float standing = at("eye").y;
        priest.takeHit(priest.maxHp(), 1);
        for (int i = 0; i < 120; i++) frame(1300);
        assertTrue(at("eye").y < standing - 80, "he goes down, eye from " + standing + " to " + at("eye").y);
    }
}
