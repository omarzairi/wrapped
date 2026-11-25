package com.wrapped.debug;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossPhaseChanged;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.Events.WaveStarted;

import java.util.List;

import static com.wrapped.debug.ScriptAction.DASH;
import static com.wrapped.debug.ScriptAction.DOWN;
import static com.wrapped.debug.ScriptAction.JUMP;
import static com.wrapped.debug.ScriptAction.LEFT;
import static com.wrapped.debug.ScriptAction.RESIZE_RESTORE;
import static com.wrapped.debug.ScriptAction.RESIZE_SMALL;
import static com.wrapped.debug.ScriptAction.RIGHT;
import static com.wrapped.debug.ScriptAction.SLASH;

public final class AutoplayScripts {
    private static final float TAP = 0.05f;

    private AutoplayScripts() {
    }

    public static AutoplayScript byName(String name) {
        if ("m1".equals(name)) return m1();
        if ("m2".equals(name)) return m2();
        throw new IllegalArgumentException("unknown autoplay script '" + name + "'");
    }

    /** Milestone 1 showcase: run, jump, a 3-hit combo kill, a dash, a pogo, a contact hit, and a window resize. */
    public static AutoplayScript m1() {
        List<ScriptStep> steps = List.of(
                new ScriptStep(1.0f, 3.33f, RIGHT),
                new ScriptStep(2.0f, 2.35f, JUMP),
                tap(3.40f, SLASH), tap(3.62f, SLASH), tap(3.95f, SLASH),
                tap(4.40f, DASH),
                new ScriptStep(6.30f, 6.60f, JUMP),
                new ScriptStep(6.30f, 6.70f, LEFT),
                new ScriptStep(6.60f, 6.80f, DOWN),
                tap(6.66f, SLASH),
                new ScriptStep(6.80f, 7.10f, RIGHT),
                new ScriptStep(7.5f, 9.0f, RIGHT),
                tap(9.3f, RESIZE_SMALL),
                tap(9.9f, RESIZE_RESTORE));
        ScreenshotPlan shots = new ScreenshotPlan()
                .atTime(0.9f, "idle")
                .atTime(2.2f, "run")
                .atTime(2.3f, "jump")
                .afterFirst(SlashStruck.class, e -> true, 0.03f, "slash-arc")
                .afterFirst(EnemyHit.class, EnemyHit::killed, 0.05f, "kill")
                .afterFirst(HeroDashed.class, e -> true, 0.06f, "dash")
                .afterFirst(SlashStruck.class, e -> e.kind() == SlashKind.DOWNWARD, 0.03f, "down-slash")
                .afterFirst(HeroHurt.class, e -> true, 0.05f, "hurt")
                .atTime(9.6f, "resized");
        return new AutoplayScript("m1", "training", null, steps, shots, 10.5f, false, false, false);
    }

    /**
     * Milestone 2 showcase: the autopilot clears Sobek's gate (waves, three boss phases, relic) without dying,
     * casting the Scarab Bolt and unleashing the Akh ultimate on the way.
     */
    public static AutoplayScript m2() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(WaveStarted.class, e -> e.index() == 1, 0.5f, "wave1")
                .afterFirst(SpellCast.class, e -> "scarab_bolt".equals(e.spell()), 0.15f, "scarab-bolt")
                .afterFirst(SpellBurst.class, e -> true, 0.03f, "bolt-burst")
                .afterFirst(AkhAwakened.class, e -> true, 0.5f, "akh-awaken")
                .afterFirst(AkhAwakened.class, e -> true, 2.6f, "radiant")
                .afterFirst(SpellCast.class, e -> "sun_lance".equals(e.spell()), 0.12f, "sun-lance")
                .afterFirst(EyeOfRaUnleashed.class, e -> true, 0.25f, "eye-of-ra")
                .afterFirst(WaveStarted.class, e -> e.index() == 2, 1.2f, "wave2")
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "boss-appears")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.3f, "telegraph")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.7f, "lunge")
                .afterFirst(BossPhaseChanged.class, e -> "DROWNING".equals(e.phase()), 0.8f, "phase-2")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 0.95f, "lurking")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 1.2f, "erupt")
                .afterFirst(BossAttackStarted.class, e -> "water_wave".equals(e.attack()), 0.8f, "water-wave")
                .afterFirst(BossPhaseChanged.class, e -> "ENRAGED".equals(e.phase()), 0.8f, "enraged")
                .afterFirst(RelicGained.class, e -> true, 0.6f, "relic");
        return new AutoplayScript("m2", "sobek", null, List.of(), shots, 90f, true, true, false);
    }

    private static ScriptStep tap(float at, ScriptAction action) {
        return new ScriptStep(at, at + TAP, action);
    }
}
