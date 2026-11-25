package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.gate.TrainingArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Drowned Priest: a second boss made from the same State (phases) and Strategy (attacks) parts as Sobek. */
class PriestTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena sanctum = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final EventBus bus = new EventBus();
    private final Hazards hazards = new Hazards();
    private final Rectangle box = new Rectangle();

    private Boss priest() {
        return new SobekArenaFactory().createMiniBoss(bus, new RandomXS128(9), sanctum, 1600, FLOOR);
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
        body.setBounds(sanctum.minX(), sanctum.maxX());
        return body;
    }

    /** Runs a pattern from its start until it finishes (or a time limit). */
    private void runToEnd(AttackPattern pattern, BossBody body, float heroX) {
        pattern.start(body, heroX);
        for (int i = 0; i < 600 && !pattern.update(body, heroX, DT, hazards); i++) {
            hazards.update(DT, sanctum);
        }
    }

    @Test
    void sobeksFactoryMakesThePriestStandingOnTheRoomFloor() {
        Boss priest = priest();
        assertEquals("DROWNED PRIEST", priest.name());
        assertEquals(20, priest.maxHp());
        assertEquals(1600, priest.x(), 1e-3);
        assertEquals(FLOOR, priest.y(), 1e-3);
        assertTrue(priest.body().height < 230, "a priest, smaller than Sobek");
        assertNull(new TrainingArenaFactory().createMiniBoss(bus, new RandomXS128(1), sanctum, 600, FLOOR));
    }

    @Test
    void priestEntersPhaseTwoAtHalf() {
        Boss priest = priest();
        assertEquals("RITE", priest.phase().id());
        priest.takeHit(9, 1);
        assertEquals("RITE", priest.phase().id(), "11 of 20 left");
        priest.takeHit(1, 1);
        assertEquals("FLOOD RITE", priest.phase().id(), "10 of 20: half");
    }

    @Test
    void priestAttacksAreStrategiesReused() {
        Boss priest = priest();
        assertTrue(priest.phase() instanceof PriestPhaseOne);
        assertEquals(List.of("staff_sweep", "water_volley"), names(priest.phase()));
        BossPhase two = priest.phase().next(10, 20);
        assertTrue(two instanceof PriestPhaseTwo);
        assertEquals(List.of("staff_sweep", "summon_hatchlings", "water_volley"), names(two));
        assertEquals(two, two.next(1, 20), "the last phase");
        assertTrue(two.speedMultiplier() > priest.phase().speedMultiplier(), "the second rite is faster");
    }

    @Test
    void summonAddsHatchlings() {
        BossBody body = body(1600);
        runToEnd(new SummonHatchlings(), body, 1200);
        List<Summon> called = body.takeSummons();
        assertEquals(2, called.size());
        for (Summon s : called) {
            assertEquals("hatchling", s.type());
            assertEquals(FLOOR, s.y(), 1e-3);
        }
        assertTrue(called.get(0).x() < 1600 && called.get(1).x() > 1600, "one on each side of him");
        assertTrue(body.takeSummons().isEmpty(), "taking the summons empties the queue");
    }

    @Test
    void priestSummonsThroughTheBossInHisSecondRite() {
        Boss priest = priest();
        priest.takeHit(10, 1);
        List<Summon> seen = new ArrayList<>();
        for (int i = 0; i < 60 * 12 && seen.isEmpty(); i++) {
            priest.track(1300, FLOOR);
            priest.update(DT);
            seen.addAll(priest.takeSummons());
        }
        assertEquals(2, seen.size(), "within his second rite he calls hatchlings");
    }

    @Test
    void waterVolleyThrowsThreeBoltsAtTheHero() {
        BossBody body = body(1600);
        WaterVolley volley = new WaterVolley();
        volley.start(body, 1000);
        List<Hazard> thrown = new ArrayList<>();
        for (int i = 0; i < 600; i++) {
            boolean done = volley.update(body, 1000, DT, hazards);
            hazards.forEach(h -> {
                if (!thrown.contains(h)) thrown.add(h);
            });
            if (done) break;
        }
        assertEquals(3, thrown.size());
        for (Hazard h : thrown) assertTrue(h.vx() < 0, "toward the hero on his left");
        assertTrue(thrown.stream().map(Hazard::y).distinct().count() > 1, "not all at one height: jump some, duck others");
    }

    @Test
    void staffSweepHitsInFrontOnly() {
        BossBody body = body(1600);
        StaffSweep sweep = new StaffSweep();
        sweep.start(body, 1200);
        assertFalse(sweep.hitbox(body, box), "nothing while he raises the staff");
        boolean hit = false;
        for (int i = 0; i < 120 && !hit; i++) {
            sweep.update(body, 1200, DT, hazards);
            hit = sweep.hitbox(body, box);
        }
        assertTrue(hit);
        assertTrue(box.x + box.width <= body.x + 20, "the staff sweeps the side he faces");
        assertEquals(1, sweep.damage());
    }
}
