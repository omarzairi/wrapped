package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.events.EventBus;
import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Anubis and Ammit: two more bosses from the same State (phases) and Strategy (attacks) parts; Ammit reuses Sobek's. */
class AnubisTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena hall = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, FLOOR)), List.of());
    private final EventBus bus = new EventBus();
    private final Hazards hazards = new Hazards();
    private final Rectangle box = new Rectangle();

    private Boss boss(String type) {
        return new AnubisArenaFactory().createRoomBoss(type, bus, new RandomXS128(9), hall, 1600, FLOOR);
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
        body.halfWidth = 70;
        body.setBounds(0, 2560);
        return body;
    }

    private List<Hazard> live(Predicate<Hazard> which) {
        List<Hazard> out = new ArrayList<>();
        hazards.forEach(h -> {
            if (which.test(h)) out.add(h);
        });
        return out;
    }

    private float runUntil(AttackPattern pattern, BossBody body, float heroX, float limit, BooleanSupplier done) {
        float t = 0;
        while (t < limit && !done.getAsBoolean()) {
            pattern.update(body, heroX, DT, hazards);
            hazards.update(DT, hall, heroX);
            t += DT;
        }
        return t;
    }

    @Test
    void anubisAndAmmitStandInTheirHall() {
        Boss anubis = boss("anubis"), ammit = boss("ammit");
        assertEquals("ANUBIS", anubis.name());
        assertEquals("WEIGHER OF HEARTS", anubis.epithet());
        assertEquals(80, anubis.maxHp());
        assertEquals("AMMIT", ammit.name());
        assertEquals("DEVOURER OF THE DEAD", ammit.epithet());
        assertEquals(30, ammit.maxHp());
        assertEquals(FLOOR, anubis.y(), 1e-3);
    }

    @Test
    void anubisDescendsToTheUnderworldAtHalfHealth() {
        Boss anubis = boss("anubis");
        assertEquals("JUDGMENT", anubis.phase().id());
        assertEquals(List.of("shadow_step", "soul_lance"), names(anubis.phase()));
        anubis.takeHit(39, 1);
        assertEquals("JUDGMENT", anubis.phase().id(), "41 of 80 left");
        anubis.takeHit(1, 1);
        assertEquals("UNDERWORLD", anubis.phase().id());
        assertTrue(names(anubis.phase()).containsAll(List.of("soul_rain", "summon_ushabti")), names(anubis.phase()).toString());
    }

    @Test
    void ammitHuntsWithSobeksOwnStrikesAndRoarsWhenRavenous() {
        Boss ammit = boss("ammit");
        assertEquals("HUNGER", ammit.phase().id());
        assertEquals(List.of("lunge_bite", "tail_sweep"), names(ammit.phase()), "Strategy objects reused from Sobek's family");
        ammit.takeHit(15, 1);
        assertEquals("RAVENOUS", ammit.phase().id());
        assertTrue(names(ammit.phase()).contains("devour_roar"));
    }

    @Test
    void shadowStepReappearsBehindThePrinceAndSlashes() {
        AttackPattern step = new ShadowStep();
        BossBody body = body(1600);
        step.start(body, 1000);
        runUntil(step, body, 1000, 2, () -> body.submerged);
        assertTrue(body.submerged, "he vanishes first and cannot be struck");
        runUntil(step, body, 1000, 2, () -> step.hitbox(body, box));
        assertFalse(body.submerged);
        assertTrue(body.x < 1000, "he comes back on the far side of the prince from where he stood: " + body.x);
        assertEquals(1, body.facing, "facing the prince's back");
        assertTrue(box.x + box.width > 1000 && box.x < 1000, "the khopesh sweeps through where the prince stands: " + box);
    }

    @Test
    void shadowStepNeverLeavesTheRoom() {
        AttackPattern step = new ShadowStep();
        BossBody body = body(600);
        step.start(body, 100);
        runUntil(step, body, 100, 3, () -> step.hitbox(body, box));
        assertTrue(body.x - body.halfWidth >= 0, "against the west wall he reappears inside the room: " + body.x);
    }

    @Test
    void soulLanceFliesAtThePrince() {
        AttackPattern lance = new SoulLance();
        BossBody body = body(1600);
        lance.start(body, 900);
        runUntil(lance, body, 900, 2, () -> hazards.count() > 0);
        Hazard spear = live(h -> true).get(0);
        assertEquals("lance", spear.kind());
        assertTrue(spear.vx() < 0 && !spear.harmless(), "thrown at him, on his left");
    }

    @Test
    void soulRainMarksTheFloorThenFallsOnTheMarks() {
        AttackPattern rain = new SoulRain();
        BossBody body = body(1600);
        rain.start(body, 1000);
        rain.update(body, 1000, DT, hazards);
        List<Hazard> marks = live(Hazard::harmless);
        assertEquals(5, marks.size(), "five judgment marks across the floor");
        assertTrue(marks.stream().anyMatch(m -> Math.abs(m.x() - 1000) < 1), "one under the prince");
        runUntil(rain, body, 1000, 3, () -> !live(h -> !h.harmless()).isEmpty());
        List<Hazard> souls = live(h -> !h.harmless());
        assertEquals(5, souls.size());
        for (Hazard soul : souls) {
            assertEquals("soul_drop", soul.kind());
            assertTrue(soul.vy() < 0 && soul.y() > FLOOR + 300, "falling from high above");
            assertTrue(marks.stream().anyMatch(m -> Math.abs(m.x() - soul.x()) < 1), "onto a mark");
        }
        float y = souls.get(0).y();
        hazards.update(0.2f, hall, 1000);
        assertTrue(souls.get(0).y() < y, "it falls");
        for (int i = 0; i < 120; i++) hazards.update(DT, hall, 1000);
        assertTrue(live(h -> "soul_drop".equals(h.kind())).isEmpty(), "and is gone once it strikes the floor");
    }

    @Test
    void anubisCallsUshabtiThroughHisBody() {
        AttackPattern call = new SummonUshabti();
        BossBody body = body(1600);
        call.start(body, 1000);
        runUntil(call, body, 1000, 3, () -> false);
        List<Summon> called = body.takeSummons();
        assertEquals(2, called.size());
        assertTrue(called.stream().allMatch(s -> "ushabti".equals(s.type())));
    }

    @Test
    void ammitsRoarRunsAlongTheFloorBothWays() {
        AttackPattern roar = new DevourRoar();
        BossBody body = body(1600);
        roar.start(body, 1000);
        runUntil(roar, body, 1000, 3, () -> hazards.count() >= 2);
        List<Hazard> waves = live(h -> "roar".equals(h.kind()));
        assertEquals(2, waves.size());
        assertTrue(waves.stream().anyMatch(w -> w.vx() < 0) && waves.stream().anyMatch(w -> w.vx() > 0));
        assertTrue(waves.stream().allMatch(w -> w.y() == FLOOR && w.height() < 120), "low enough to jump");
    }
}
