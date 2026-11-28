package com.wrapped.input;

import com.badlogic.gdx.Gdx;
import com.wrapped.hero.HeroInput;
import com.wrapped.input.Controls.Action;

/** Reads the keyboard and mouse into the hero's input each frame, through the bindings in {@link Controls}. */
public final class KeyboardInput {
    public void read(HeroInput out) {
        out.left = held(Action.LEFT);
        out.right = held(Action.RIGHT);
        out.down = held(Action.DOWN);
        out.jumpHeld = held(Action.JUMP);
        out.jumpPressed = pressed(Action.JUMP);
        out.slashPressed = pressed(Action.SLASH);
        out.dashPressed = pressed(Action.DASH);
        out.spellPressed = pressed(Action.SPELL);
        out.ultPressed = pressed(Action.ULT);
        out.interactPressed = pressed(Action.INTERACT);
    }

    private static boolean held(Action action) {
        for (int key : Controls.keys(action)) if (Gdx.input.isKeyPressed(key)) return true;
        for (int button : Controls.buttons(action)) if (Gdx.input.isButtonPressed(button)) return true;
        return false;
    }

    private static boolean pressed(Action action) {
        for (int key : Controls.keys(action)) if (Gdx.input.isKeyJustPressed(key)) return true;
        for (int button : Controls.buttons(action)) if (Gdx.input.isButtonJustPressed(button)) return true;
        return false;
    }
}
