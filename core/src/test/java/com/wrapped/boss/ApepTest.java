package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.events.EventBus;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Apep and Serket's scorpion: the last boss and the last mini-boss, from the same State and Strategy parts. */
class ApepTest {
    private static final float DT = 1 / 60f, BASE = 40, APEP_AT = 1025, LEDGE = 260;
    /** Floating ruins over the void: three ledges with gaps between them where Apep rises. */
    private final Arena coils = Arena.room(2560, 720, List.of(),
            List.of(new Platform(600, 900, 200), new Platform(1150, 1400, LEDGE), new Platform(1650, 1950, 200)));
    private final Arena lair = Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, 60)), List.of());
    private final EventBus bus = new EventBus();
    private final Hazards hazards = new Hazards();
    private final Rectangle box = new Rectangle();

    private Boss apep() {
        return new ApepArenaFactory().createRoomBoss("apep", bus, new RandomXS128(9), coils, APEP_AT, BASE);
    }

    private Boss scorpion() {
        return new ApepArenaFactory().createRoomBoss("scorpion", bus, new RandomXS128(9), lair, 1600, 60);
    }

    private static List<String> names(BossPhase phase) {
        List<String> out = new ArrayList<>();
        for (AttackPattern a : phase.attacks()) out.add(a.name());
        return out;
    }

    private BossBody body(float x, float y, float heroY) {
        BossBody body = new BossBody();
        body.x = x;
        body.y = y;
        body.heroY = heroY;
        body.halfWidth = 90;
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

    private float runUntil(AttackPattern pattern, BossBody body, float heroX, Arena room, float limit, BooleanSupplier done) {
        float t = 0;
        while (t < limit && !done.getAsBoolean()) {
            pattern.update(body, heroX, DT, hazards);
            hazards.update(DT, room, heroX);
            t += DT;
        }
        return t;
    }

    @Test
    void apepAndTheScorpionComeOutOfTheVoidFamily() {
        Boss apep = apep(), scorpion = scorpion();
        assertEquals("APEP", apep.name());
        assertEquals("SWALLOWER OF THE SUN", apep.epithet());
        assertEquals(ApepArenaFactory.APEP_HP, apep.maxHp());
        assertEquals("SERKET'S SCORPION", scorpion.name());
        assertEquals(ApepArenaFactory.SCORPION_HP, scorpion.maxHp());
        assertTrue(apep.body().rooted, "he rises out of the void; he never walks across it");
        assertFalse(scorpion.body().rooted);
        assertTrue(apep.maxHp() > 80, "the last god outlasts Anubis");
    }

    @Test
    void apepBecomesTheEclipseAtHalfAndTheSunBreaksFreeAtAQuarter() {
        Boss apep = apep();
        assertEquals("CHAOS", apep.phase().id());
        assertNull(apep.phase().grantsRelic());
        apep.takeHit(apep.maxHp() / 2, 1);
        assertEquals("ECLIPSE", apep.phase().id());
        assertTrue(names(apep.phase()).contains("eclipse_orbs"));
        assertNull(apep.phase().grantsRelic());
        apep.takeHit(apep.maxHp() / 4, 1);
        assertEquals("SUNBREAK", apep.phase().id());
        assertEquals(EyeOfRa.ID, apep.phase().grantsRelic(), "the swallowed sun breaks free and its eye wraps onto the prince");
        assertTrue(apep.phase().speedMultiplier() > 1.2f);
        assertTrue(names(apep.phase()).containsAll(List.of("venom_spit", "void_tendrils", "eclipse_orbs", "coil_shift")));
    }

    @Test
    void apepNeverLeavesHisRisings() {
        Boss apep = apep();
        List<Float> risings = List.of(APEP_AT - ApepArenaFactory.RISING_GAP, APEP_AT, APEP_AT + ApepArenaFactory.RISING_GAP);
        for (float t = 0; t < 30; t += DT) {
            float heroX = (int) (t / 5) % 2 == 0 ? 700 : 1800;
            apep.track(heroX, 200);
            apep.update(DT);
            float x = apep.body().x;
            assertTrue(risings.stream().anyMatch(r -> Math.abs(r - x) < 0.5f), "he is always at a rising, not crawling over the void: " + x);
        }
    }

    @Test
    void coilShiftSinksAndRisesAtTheRisingNearestThePrince() {
        BossBody body = body(1025, BASE, 200);
        CoilShift shift = new CoilShift(new float[]{505, 1025, 1545});
        shift.start(body, 1700);
        boolean sank = false;
        while (!shift.update(body, 1700, DT, hazards)) sank |= body.submerged;
        assertTrue(sank, "he sinks out of reach to move");
        assertEquals(1545, body.x, 0.5f);
        assertFalse(body.submerged);
        assertEquals(1, body.facing, "and comes up facing the prince");
    }

    @Test
    void coilShiftNeverRisesInsideAWall() {
        BossBody body = body(1025, BASE, 200);
        body.setBounds(80, 1700);
        CoilShift shift = new CoilShift(new float[]{505, 1025, 1545, 2065});
        shift.start(body, 2300);
        while (!shift.update(body, 2300, DT, hazards)) {
            assertTrue(body.x + body.halfWidth <= 1700, "his body pokes into the wall: " + (body.x + body.halfWidth));
        }
    }

    @Test
    void voidTendrilsStrikeOnTheirMarksOnTheLedges() {
        BossBody body = body(1025, BASE, LEDGE);
        VoidTendrils tendrils = new VoidTendrils(coils);
        tendrils.start(body, 1300);
        tendrils.update(body, 1300, DT, hazards);
        List<Hazard> marks = live(Hazard::harmless);
        assertFalse(marks.isEmpty(), "marks glow under the prince first");
        for (Hazard m : marks) {
            assertEquals(coils.groundBelow(m.x(), LEDGE + VoidTendrils.LOOK_ABOVE), m.y(), 0.5f, "each mark lies on a ledge, never over the void");
        }
        List<Float> where = marks.stream().map(Hazard::x).toList();
        runUntil(tendrils, body, 1300, coils, 3, () -> !live(h -> !h.harmless()).isEmpty());
        List<Hazard> struck = live(h -> !h.harmless());
        assertEquals(where.size(), struck.size(), "a tendril bursts from every mark");
        for (Hazard h : struck) assertTrue(where.stream().anyMatch(x -> Math.abs(x - h.x()) < 1), "on its mark: " + h.x());
    }

    @Test
    void tendrilMarksNeverLieOnTheCeilingOverAPrinceHighInTheAir() {
        Arena roofed = Arena.room(2560, 720, List.of(new Solid(0, 680, 2560, 40)), List.of(new Platform(1150, 1400, LEDGE)));
        BossBody body = body(1025, BASE, 560);
        VoidTendrils tendrils = new VoidTendrils(roofed);
        tendrils.start(body, 1300);
        tendrils.update(body, 1300, DT, hazards);
        for (Hazard m : live(Hazard::harmless)) assertTrue(m.y() < 600, "a mark on the ceiling at " + m.y());
    }

    @Test
    void venomSpitThrowsThreeGlobsThatComeDownAroundThePrince() {
        BossBody body = body(1025, BASE, 200);
        VenomSpit spit = new VenomSpit(3, 70, 300);
        spit.start(body, 760);
        runUntil(spit, body, 760, coils, 3, () -> live(h -> h.kind().equals(Venom.KIND)).size() == 3);
        List<Hazard> globs = live(h -> h.kind().equals(Venom.KIND));
        assertEquals(3, globs.size());
        for (Hazard g : globs) assertTrue(g.vx() < 0, "spat toward the prince on his left");
        List<Float> landed = new ArrayList<>();
        for (int i = 0; i < 300 && landed.size() < 3; i++) {
            hazards.update(DT, coils);
            hazards.forEach(h -> {
                if (h.kind().equals(Venom.SPLASH) && h.age() == 0f) landed.add(h.x());
            });
        }
        assertEquals(3, landed.size(), "all three splash on the ledge around him");
        for (float x : landed) assertTrue(Math.abs(x - 760) < 200, "near him: " + x);
    }

    @Test
    void eclipseOrbsDriftTowardThePrinceAndBurnOut() {
        BossBody body = body(1545, BASE, 200);
        body.face(900);
        EclipseOrbs orbs = new EclipseOrbs();
        orbs.start(body, 900);
        runUntil(orbs, body, 900, coils, 3, () -> live(h -> h.kind().equals("chaos_orb")).size() == 2);
        List<Hazard> two = live(h -> h.kind().equals("chaos_orb"));
        assertEquals(2, two.size());
        float before = Math.abs(two.get(0).x() - 900);
        for (int i = 0; i < 60; i++) hazards.update(DT, coils, 900);
        assertTrue(Math.abs(two.get(0).x() - 900) < before, "they drift toward him");
        assertTrue(Math.abs(two.get(0).vx()) < 260, "slowly enough to dodge: " + two.get(0).vx());
        for (int i = 0; i < 600; i++) hazards.update(DT, coils, 900);
        assertTrue(live(h -> h.kind().equals("chaos_orb")).isEmpty(), "and burn out");
    }

    @Test
    void theScorpionStingsTheMarkItLaysAndGrowsFrenziedAtHalf() {
        Boss scorpion = scorpion();
        assertEquals("STING", scorpion.phase().id());
        assertTrue(scorpion.phase().attacks().stream().anyMatch(a -> a instanceof LungeBite), "the pincer rush is Sobek's lunge, reused");
        BossBody body = body(1600, 60, 60);
        body.halfWidth = 150;
        TailStrike sting = new TailStrike();
        sting.start(body, 1400);
        sting.update(body, 1400, DT, hazards);
        List<Hazard> marks = live(Hazard::harmless);
        assertEquals(1, marks.size());
        assertEquals(1400, marks.get(0).x(), 1, "the mark is where the prince stands");
        runUntil(sting, body, 1400, lair, 3, () -> sting.hitbox(body, box));
        assertTrue(sting.hitbox(body, box), "the stinger comes down");
        assertTrue(box.x <= 1400 && box.x + box.width >= 1400, "onto its mark: " + box);
        scorpion.takeHit(scorpion.maxHp() / 2, 1);
        assertEquals("FRENZY", scorpion.phase().id());
        assertTrue(names(scorpion.phase()).contains("venom_spit"));
    }

    @Test
    void theStingNeverReachesFartherThanItsTail() {
        BossBody body = body(1600, 60, 60);
        TailStrike sting = new TailStrike();
        sting.start(body, 400);
        sting.update(body, 400, DT, hazards);
        float mark = live(Hazard::harmless).get(0).x();
        assertTrue(Math.abs(mark - 1600) <= TailStrike.REACH + 1, "a prince far away is out of the tail's reach: " + mark);
    }
}
