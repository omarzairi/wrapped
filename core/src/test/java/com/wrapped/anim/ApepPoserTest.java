package com.wrapped.anim;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.events.EventBus;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ApepPoserTest {
    private static final float DT = 1 / 60f, BASE = 0, LEDGE = 240;
    private final Arena coils = Arena.room(2560, 720, List.of(),
            List.of(new Platform(500, 800, LEDGE), new Platform(1250, 1550, LEDGE), new Platform(1900, 2200, LEDGE)));
    private final Boss apep = new ApepArenaFactory().createRoomBoss("apep", new EventBus(), new RandomXS128(4), coils, 1030, BASE);
    private final Skeleton skeleton;
    private final BossAnimator poser;

    ApepPoserTest() throws IOException {
        String json = Files.readString(Path.of(System.getProperty("wrapped.assets")).resolve("boss/apep.rig.json"));
        skeleton = Skeleton.build(RigLoader.parse(json), image -> null);
        poser = new ApepPoser(skeleton);
        poser.reset(apep);
    }

    private void frame(float heroX) {
        apep.track(heroX, LEDGE);
        apep.update(DT);
        skeleton.resetPose();
        poser.pose(apep, DT);
        skeleton.setPlacement(apep.x(), apep.y(), poser.facing(apep.body()), poser.squashX(), poser.squashY());
        skeleton.update();
    }

    private boolean until(String attack, Stance stance, float heroX, int settle) {
        for (int i = 0; i < 60 * 40; i++) {
            frame(heroX);
            if (apep.currentAttack() != null && attack.equals(apep.currentAttack().name()) && apep.currentAttack().stance() == stance) {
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
    void hisHeadRearsHighOverTheLedgesFacingThePrince() {
        for (int i = 0; i < 40; i++) frame(1400);
        float eye = at("eye").y - apep.y();
        assertTrue(eye > LEDGE + 60 && eye < 640, "his eye looms over the ledges: " + eye);
        assertTrue(at("mouth").x > apep.x(), "his jaws point at the prince on his right");
        assertTrue(eye <= apep.body().height + 40, "within his hitbox's reach: " + eye + " vs " + apep.body().height);
    }

    @Test
    void heSinksOutOfSightToMoveBetweenRisings() {
        assertTrue(until("coil_shift", Stance.DIVE, 1700, 20), "he dived");
        assertTrue(at("eye").y < apep.y() - 20, "under the void line: eye at " + (at("eye").y - apep.y()));
    }

    @Test
    void heOpensHisJawsToSpitVenom() {
        assertTrue(until("venom_spit", Stance.CAST, 1400, 6), "he spat");
        assertTrue(rotation("jaw") > 20, "jaws gaping: " + rotation("jaw"));
    }

    @Test
    void heTurnsAroundEdgeOnInsteadOfFlippingInOneFrame() {
        float last = poser.facing(apep.body()) * poser.squashX(), biggest = 0;
        for (int i = 0; i < 60 * 20; i++) {
            frame((i / 150) % 2 == 0 ? 1800 : 400);
            float drawn = poser.facing(apep.body()) * poser.squashX();
            biggest = Math.max(biggest, Math.abs(drawn - last));
            last = drawn;
        }
        assertTrue(biggest < 0.4f, "his drawn width jumped by " + biggest + " in one frame");
    }

    @Test
    void hisBodyBendsLikeASnakeWithNoKinkThroughAWholeFight() {
        ApepPoser apep = (ApepPoser) poser;
        float worst = 0;
        for (int i = 0; i < 60 * 30; i++) {
            if (i == 60 * 12) this.apep.takeHit(this.apep.maxHp() * 3 / 4, 1);
            frame((i / 150) % 2 == 0 ? 1800 : 400);
            for (SerpentSpine spine : new SerpentSpine[]{apep.neck(), apep.coil()}) {
                for (int k = 0; k + 1 < spine.size(); k++) {
                    float d = Math.abs(spine.angle(k + 1) - spine.angle(k));
                    worst = Math.max(worst, Math.min(d, 360 - d));
                }
            }
        }
        assertTrue(worst <= 15, "his body kinked by " + worst + " degrees between two slices");
    }

    @Test
    void hisJawNeverOpensBackwards() {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 0; i < 60 * 30; i++) {
            if (i == 60 * 12) apep.takeHit(apep.maxHp() * 3 / 4, 1);
            frame((i / 150) % 2 == 0 ? 1800 : 400);
            min = Math.min(min, rotation("jaw"));
            max = Math.max(max, rotation("jaw"));
        }
        assertTrue(min >= 0 && max <= 40, "jaw swung through " + min + ".." + max);
    }
}
