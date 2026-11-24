package com.wrapped.debug;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.SlashStruck;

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
        return new AutoplayScript("m1", steps, shots, 10.5f);
    }

    private static ScriptStep tap(float at, ScriptAction action) {
        return new ScriptStep(at, at + TAP, action);
    }
}
