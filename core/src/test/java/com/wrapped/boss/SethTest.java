package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Seth, lord of the red storm: a third boss from the same State (phases) and Strategy (attacks) parts. */
class SethTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena storm = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final EventBus bus = new EventBus();
    private final Hazards hazards = new Hazards();
    private final Rectangle box = new Rectangle();

    private Boss seth() {
        return new SethArenaFactory().createRoomBoss("seth", bus, new RandomXS128(9), storm, 1600, FLOOR);
    }

    private static List<String> names(BossPhase phase) {
        List<String> out = new ArrayList<>();
        for (AttackPattern a : phase.attacks()) out.add(a.name());
        return out;
    }

    private BossBody body(float x) {
        BossBody body = new BossBody();
        body.x = x;
        body.y = FLOOR;
        body.setBounds(storm.minX(), storm.maxX());
        return body;
    }

    private List<Hazard> live(Predicate<Hazard> which) {
        List<Hazard> out = new ArrayList<>();
        hazards.forEach(h -> {
            if (which.test(h)) out.add(h);
        });
        return out;
    }

    /** Steps a started pattern (and its hazards, homing on heroX) until the condition holds; returns the seconds taken. */
    private float runUntil(AttackPattern pattern, BossBody body, float heroX, float limit, java.util.function.BooleanSupplier done) {
        float t = 0;
        while (t < limit && !done.getAsBoolean()) {
            pattern.update(body, heroX, DT, hazards);
            hazards.update(DT, storm, heroX);
            t += DT;
        }
        return t;
    }

    @Test
    void sethsFactoryMakesHimStandingOnTheRoomFloor() {
        Boss seth = seth();
        assertEquals("SETH", seth.name());
        assertEquals("LORD OF THE RED STORM", seth.epithet());
        assertEquals(70, seth.maxHp());
        assertEquals(1600, seth.x(), 1e-3);
        assertEquals(FLOOR, seth.y(), 1e-3);
    }

    @Test
    void sethTurnsToChaosAtHalfHealth() {
        Boss seth = seth();
        assertEquals("STORM", seth.phase().id());
        assertEquals(List.of("scepter_sweep", "lightning_columns"), names(seth.phase()));
        seth.takeHit(34, 1);
        assertEquals("STORM", seth.phase().id(), "36 of 70 left");
        seth.takeHit(1, 1);
        assertEquals("CHAOS", seth.phase().id(), "35 of 70: half");
        assertTrue(names(seth.phase()).containsAll(List.of("sand_tornado", "chaos_clones")), names(seth.phase()).toString());
        BossPhase one = new SethPhaseOne(), two = seth.phase();
        assertTrue(two.speedMultiplier() > one.speedMultiplier(), "chaos is faster");
        assertEquals(two, two.next(1, 70), "the last phase");
    }

    @Test
    void scepterSweepHitsInFrontOnly() {
        AttackPattern sweep = new ScepterSweep();
        BossBody body = body(1600);
        sweep.start(body, 1300);
        assertFalse(sweep.hitbox(body, box), "nothing during the wind-up");
        runUntil(sweep, body, 1300, 2, () -> sweep.hitbox(body, box));
        assertTrue(sweep.hitbox(body, box));
        assertTrue(box.x + box.width <= body.x + 40 && box.x < 1400, "a wide swing on the prince's side: " + box);
    }

    @Test
    void lightningMarksTheGroundThenStrikesThere() {
        AttackPattern lightning = new LightningColumns();
        BossBody body = body(1600);
        lightning.start(body, 900);
        lightning.update(body, 900, DT, hazards);
        List<Hazard> marks = live(Hazard::harmless);
        assertEquals(3, marks.size(), "three sigils light up on the ground");
        assertTrue(marks.stream().anyMatch(m -> Math.abs(m.x() - 900) < 1), "one right under the prince");
        assertTrue(live(h -> !h.harmless()).isEmpty(), "nothing strikes yet");

        float struck = runUntil(lightning, body, 900, 3, () -> !live(h -> !h.harmless()).isEmpty());
        assertTrue(struck > 0.6f, "a readable telegraph: " + struck);
        List<Hazard> bolts = live(h -> !h.harmless());
        assertEquals(3, bolts.size());
        for (Hazard bolt : bolts) {
            assertEquals("lightning", bolt.kind());
            assertTrue(marks.stream().anyMatch(m -> Math.abs(m.x() - bolt.x()) < 1), "each bolt falls on its sigil");
            assertTrue(bolt.height() > 400, "a column from the sky to the ground");
        }
        runUntil(lightning, body, 900, 2, () -> hazards.count() == 0);
        assertEquals(0, hazards.count(), "the columns pass");
    }

    @Test
    void sandTornadoDriftsTowardThePrince() {
        AttackPattern tornado = new SandTornado();
        BossBody body = body(1600);
        tornado.start(body, 900);
        runUntil(tornado, body, 900, 3, () -> !live(h -> "tornado".equals(h.kind())).isEmpty());
        Hazard twister = live(h -> "tornado".equals(h.kind())).get(0);
        float from = twister.x();
        assertFalse(twister.harmless());
        for (int i = 0; i < 120; i++) hazards.update(DT, storm, 900);
        assertTrue(twister.x() < from - 150, "two seconds later it has drifted toward him: " + from + " -> " + twister.x());
    }

    @Test
    void chaosClonesRushInFromBothSidesOfThePrince() {
        AttackPattern clones = new ChaosClones();
        BossBody body = body(1600);
        clones.start(body, 1000);
        clones.update(body, 1000, DT, hazards);
        List<Hazard> shades = live(Hazard::harmless);
        assertEquals(2, shades.size(), "two shades of Seth gather either side of him");
        assertTrue(shades.stream().anyMatch(s -> s.x() < 1000) && shades.stream().anyMatch(s -> s.x() > 1000));
        float rushed = runUntil(clones, body, 1000, 3, () -> !live(h -> !h.harmless()).isEmpty());
        assertTrue(rushed > 0.6f, "a readable telegraph: " + rushed);
        List<Hazard> rushing = live(h -> !h.harmless());
        assertEquals(2, rushing.size());
        for (Hazard clone : rushing) {
            assertEquals("clone", clone.kind());
            assertEquals(Math.signum(1000 - clone.x()), Math.signum(clone.vx()), "each rushes at where he stands");
        }
    }
}
