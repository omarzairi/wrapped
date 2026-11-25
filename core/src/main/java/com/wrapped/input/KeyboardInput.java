package com.wrapped.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.wrapped.hero.HeroInput;

public final class KeyboardInput {
    public void read(HeroInput out) {
        out.left = held(Input.Keys.A) || held(Input.Keys.LEFT);
        out.right = held(Input.Keys.D) || held(Input.Keys.RIGHT);
        out.down = held(Input.Keys.S) || held(Input.Keys.DOWN);
        out.jumpHeld = held(Input.Keys.SPACE) || held(Input.Keys.W) || held(Input.Keys.UP) || held(Input.Keys.Z);
        out.jumpPressed = pressed(Input.Keys.SPACE) || pressed(Input.Keys.W) || pressed(Input.Keys.UP) || pressed(Input.Keys.Z);
        out.slashPressed = pressed(Input.Keys.J) || pressed(Input.Keys.X) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        out.dashPressed = pressed(Input.Keys.K) || pressed(Input.Keys.SHIFT_LEFT) || pressed(Input.Keys.C)
                || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        out.spellPressed = pressed(Input.Keys.L);
        out.ultPressed = pressed(Input.Keys.I);
        out.interactPressed = pressed(Input.Keys.E);
    }

    private static boolean held(int key) {
        return Gdx.input.isKeyPressed(key);
    }

    private static boolean pressed(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }
}
