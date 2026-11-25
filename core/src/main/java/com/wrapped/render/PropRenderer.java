package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Noise;
import com.wrapped.world.PropDef;

/** Room decorations drawn procedurally until their art arrives: wall torches and standing braziers, with their fire and light. */
public final class PropRenderer {
    private PropRenderer() {
    }

    /** Filled ShapeRenderer, normal blending. */
    public static void draw(ShapeRenderer s, PropDef prop) {
        switch (prop.art()) {
            case "torch" -> drawTorch(s, prop.x(), prop.y());
            case "brazier" -> Backdrop.drawBrazier(s, prop.x(), prop.y());
            default -> {
            }
        }
    }

    /** A bronze wall sconce whose bowl rim is about 30 px above (x, y). */
    private static void drawTorch(ShapeRenderer s, float x, float y) {
        s.setColor(0.04f, 0.03f, 0.025f, 1);
        s.rect(x - 4, y - 26, 8, 34);
        s.triangle(x - 20, y + 14, x + 20, y + 14, x, y - 6);
        s.setColor(0.42f, 0.3f, 0.15f, 1);
        s.triangle(x - 16, y + 12, x + 16, y + 12, x, y - 2);
        s.setColor(0.62f, 0.46f, 0.2f, 1);
        s.ellipse(x - 18, y + 10, 36, 8);
    }

    /** Where flames rise from, for the fire particles. */
    public static float fireY(PropDef prop) {
        return "brazier".equals(prop.art()) ? prop.y() + 92 : prop.y() + 18;
    }

    public static void addLight(LightField lights, PropDef prop, float time, int index) {
        float flicker = 1 + 0.06f * Noise.wave(time * 11 + index);
        float radius = "brazier".equals(prop.art()) ? 520 : 380;
        lights.add(prop.x(), fireY(prop) + 10, radius * flicker, 1f, 0.62f, 0.3f, 0.95f + 0.1f * Noise.wave(time * 13 + index * 2));
    }
}
