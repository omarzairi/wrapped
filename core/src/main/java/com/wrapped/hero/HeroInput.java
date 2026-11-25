package com.wrapped.hero;

/** One frame of player intent. "Held" flags are continuous; "Pressed" flags are true only on the frame the button went down. */
public final class HeroInput {
    public boolean left, right, down, jumpHeld, jumpPressed, slashPressed, dashPressed, spellPressed, ultPressed, interactPressed;

    public int horizontal() {
        return (right ? 1 : 0) - (left ? 1 : 0);
    }

    public HeroInput copy() {
        HeroInput c = new HeroInput();
        c.left = left;
        c.right = right;
        c.down = down;
        c.jumpHeld = jumpHeld;
        c.jumpPressed = jumpPressed;
        c.slashPressed = slashPressed;
        c.dashPressed = dashPressed;
        c.spellPressed = spellPressed;
        c.ultPressed = ultPressed;
        c.interactPressed = interactPressed;
        return c;
    }

    public void clearPresses() {
        jumpPressed = slashPressed = dashPressed = spellPressed = ultPressed = interactPressed = false;
    }
}
