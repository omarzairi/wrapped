package com.wrapped.debug;

import com.wrapped.hero.HeroInput;

import java.util.ArrayList;
import java.util.List;

/** Plays back a timeline of inputs so the game can drive itself for screenshot checks. */
public final class ScriptedInput {
    private final List<ScriptStep> steps;

    public ScriptedInput(List<ScriptStep> steps) {
        this.steps = List.copyOf(steps);
    }

    public void sample(float prevT, float t, HeroInput out) {
        out.left = out.right = out.down = out.jumpHeld = false;
        out.clearPresses();
        for (ScriptStep s : steps) {
            boolean held = t >= s.from() && t < s.to();
            boolean pressed = prevT < s.from() && s.from() <= t;
            switch (s.action()) {
                case LEFT -> out.left |= held;
                case RIGHT -> out.right |= held;
                case DOWN -> out.down |= held;
                case JUMP -> {
                    out.jumpHeld |= held;
                    out.jumpPressed |= pressed;
                }
                case SLASH -> out.slashPressed |= pressed;
                case DASH -> out.dashPressed |= pressed;
                case SPELL -> out.spellPressed |= pressed;
                case ULT -> out.ultPressed |= pressed;
                case INTERACT -> out.interactPressed |= pressed;
                default -> {
                }
            }
        }
    }

    public List<ScriptAction> windowActionsDue(float prevT, float t) {
        List<ScriptAction> due = new ArrayList<>();
        for (ScriptStep s : steps) {
            boolean windowAction = s.action() == ScriptAction.RESIZE_SMALL || s.action() == ScriptAction.RESIZE_RESTORE;
            if (windowAction && prevT < s.from() && s.from() <= t) due.add(s.action());
        }
        return due;
    }
}
