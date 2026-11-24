package com.wrapped.input;

import com.wrapped.hero.HeroInput;

/** Keeps button presses made during a hit-stop freeze until a frame that actually simulates, so mashed inputs are not lost. */
public final class InputLatch {
    private final HeroInput pending = new HeroInput();
    private final HeroInput out = new HeroInput();

    public HeroInput next(HeroInput raw, boolean simulating) {
        pending.jumpPressed |= raw.jumpPressed;
        pending.slashPressed |= raw.slashPressed;
        pending.dashPressed |= raw.dashPressed;
        out.left = raw.left;
        out.right = raw.right;
        out.down = raw.down;
        out.jumpHeld = raw.jumpHeld;
        out.jumpPressed = pending.jumpPressed;
        out.slashPressed = pending.slashPressed;
        out.dashPressed = pending.dashPressed;
        if (simulating) pending.clearPresses();
        return out;
    }
}
