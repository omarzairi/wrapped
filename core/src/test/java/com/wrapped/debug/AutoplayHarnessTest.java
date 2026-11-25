package com.wrapped.debug;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.HitKind;
import com.wrapped.hero.HeroInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutoplayHarnessTest {
    private final ScriptedInput script = new ScriptedInput(List.of(
            new ScriptStep(1.0f, 2.0f, ScriptAction.RIGHT),
            new ScriptStep(1.5f, 1.55f, ScriptAction.SLASH),
            new ScriptStep(3.0f, 3.05f, ScriptAction.RESIZE_SMALL)));

    @Test
    void holdsInsideWindow() {
        HeroInput in = new HeroInput();
        script.sample(0.98f, 1.0f, in);
        assertTrue(in.right);
        script.sample(1.98f, 2.0f, in);
        assertFalse(in.right);
    }

    @Test
    void pressesOnlyOnEntryFrame() {
        HeroInput in = new HeroInput();
        script.sample(1.49f, 1.51f, in);
        assertTrue(in.slashPressed);
        script.sample(1.51f, 1.53f, in);
        assertFalse(in.slashPressed);
    }

    @Test
    void scriptedSpellAndUltArePresses() {
        ScriptedInput spells = new ScriptedInput(List.of(
                new ScriptStep(1.0f, 1.05f, ScriptAction.SPELL),
                new ScriptStep(2.0f, 2.05f, ScriptAction.ULT)));
        HeroInput in = new HeroInput();
        spells.sample(0.99f, 1.01f, in);
        assertTrue(in.spellPressed);
        assertFalse(in.ultPressed);
        spells.sample(1.01f, 1.03f, in);
        assertFalse(in.spellPressed);
        spells.sample(1.99f, 2.01f, in);
        assertTrue(in.ultPressed);
        spells.sample(2.01f, 2.03f, in);
        assertFalse(in.ultPressed);
    }

    @Test
    void resizeActionsFireOnce() {
        assertEquals(List.of(ScriptAction.RESIZE_SMALL), script.windowActionsDue(2.99f, 3.01f));
        assertEquals(List.of(), script.windowActionsDue(3.01f, 3.03f));
    }

    @Test
    void timedShotsDueOnce() {
        ScreenshotPlan plan = new ScreenshotPlan().atTime(0.9f, "idle");
        assertEquals(List.of(), plan.due(0.5f, 0.88f));
        assertEquals(List.of("01-idle"), plan.due(0.88f, 0.91f));
        assertEquals(List.of(), plan.due(0.91f, 0.95f));
    }

    @Test
    void eventShotWaitsForMatchingEventPlusDelay() {
        EventBus bus = new EventBus();
        ScreenshotPlan plan = new ScreenshotPlan().afterFirst(EnemyHit.class, e -> e.killed(), 0.05f, "kill");
        plan.listenTo(bus);
        plan.due(0, 1.0f);
        bus.publish(new EnemyHit(0, 0, 1, true));
        assertEquals(List.of(), plan.due(1.0f, 1.02f));
        assertEquals(List.of("01-kill"), plan.due(1.02f, 1.06f));
        bus.publish(new EnemyHit(0, 0, 1, true));
        assertEquals(List.of(), plan.due(1.06f, 2f));
    }

    @Test
    void nonMatchingPredicateIgnored() {
        EventBus bus = new EventBus();
        ScreenshotPlan plan = new ScreenshotPlan().afterFirst(EnemyHit.class, e -> e.killed(), 0f, "kill");
        plan.listenTo(bus);
        bus.publish(new EnemyHit(0, 0, 1, false));
        assertEquals(List.of(), plan.due(0, 5f));
    }

    @Test
    void countsBoltsAndUltsButNotSpellHitsAsPogos() {
        EventBus bus = new EventBus();
        AutoplayStats stats = new AutoplayStats();
        stats.listenTo(bus);
        bus.publish(new SlashStarted(SlashKind.DOWNWARD));
        bus.publish(new EnemyHit(0, 0, 1, false, HitKind.SPELL));
        bus.publish(new SpellCast("scarab_bolt", 0, 0, 1));
        bus.publish(new SpellCast("sun_bolt", 0, 0, 1));
        bus.publish(new AkhAwakened(0, 0));
        String summary = stats.summary();
        assertTrue(summary.contains("pogos=0"), summary);
        assertTrue(summary.endsWith("bolts=1 ults=1"), summary);
    }

    @Test
    void countsPogoOnlyForDownwardSlashHits() {
        EventBus bus = new EventBus();
        AutoplayStats stats = new AutoplayStats();
        stats.listenTo(bus);
        bus.publish(new SlashStarted(SlashKind.OVERHEAD));
        bus.publish(new EnemyHit(0, 0, 1, false));
        bus.publish(new SlashStarted(SlashKind.DOWNWARD));
        bus.publish(new EnemyHit(0, 0, 1, true));
        String summary = stats.summary();
        assertTrue(summary.startsWith("enemyHits=2 kills=1 pogos=1 heroHurts=0 deaths=0 bossHits=0 gateCleared=0 relics="), summary);
    }

    @Test
    void m1ScriptIsRegistered() {
        assertEquals("m1", AutoplayScripts.byName("m1").name());
        assertThrows(IllegalArgumentException.class, () -> AutoplayScripts.byName("nope"));
    }
}
