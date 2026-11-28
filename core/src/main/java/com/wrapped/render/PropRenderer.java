package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.Map;
import java.util.function.Function;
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

    /** Decor cut from the region's art (world/&lt;region&gt;/props/&lt;art&gt;.png), by drawn height; feet at the prop's point. */
    private static final Map<String, Float> DECOR = Map.ofEntries(Map.entry("obelisk", 170f), Map.entry("lantern", 150f),
            Map.entry("vase", 90f), Map.entry("reeds", 110f), Map.entry("lilies", 34f), Map.entry("statue_priest", 240f),
            Map.entry("banner", 200f), Map.entry("chest", 74f), Map.entry("arch", 300f), Map.entry("gate", 250f),
            Map.entry("column", 280f), Map.entry("torch_wall", 110f), Map.entry("brazier_blue", 130f), Map.entry("jar", 86f),
            Map.entry("gold", 56f), Map.entry("rubble", 84f), Map.entry("ruin_pillar", 104f), Map.entry("palm", 110f),
            Map.entry("bones", 46f), Map.entry("cactus", 120f), Map.entry("dune", 54f), Map.entry("obelisk_broken", 230f),
            Map.entry("pillar", 300f), Map.entry("pots", 96f), Map.entry("statue_seth", 250f), Map.entry("torch_stand", 170f),
            Map.entry("wheel", 92f), Map.entry("canopic_imsety", 82f), Map.entry("canopic_hapy", 82f), Map.entry("canopic_duamutef", 82f),
            Map.entry("canopic_qebeh", 82f), Map.entry("sarcophagus", 230f), Map.entry("coffin", 130f), Map.entry("feather_stand", 120f),
            Map.entry("embalming_table", 100f), Map.entry("jackal_lying", 110f), Map.entry("jackal_seated", 200f),
            Map.entry("offering_table", 100f), Map.entry("scrolls", 50f), Map.entry("obelisk_floating", 210f),
            Map.entry("serpent_statue", 170f), Map.entry("ra_statue", 200f), Map.entry("chains", 150f), Map.entry("void_crystals", 120f),
            Map.entry("pillar_cracked", 260f), Map.entry("bones_gold", 56f), Map.entry("sun_lantern", 120f), Map.entry("sphinx_head", 140f),
            Map.entry("rubble_void", 70f));

    /** True when the prop is drawn from art at a known height (rather than in shapes). */
    public static boolean isDecor(String art) {
        return DECOR.containsKey(art);
    }

    /** Draws a decor prop from its art, if it is one and the art exists (batch pass). */
    public static void drawDecor(SpriteBatch batch, Function<String, Texture> art, String folder, PropDef prop) {
        Float height = DECOR.get(prop.art());
        Texture t = height == null ? null : art.apply(folder + prop.art() + ".png");
        if (t == null) return;
        float w = height * t.getWidth() / t.getHeight();
        batch.draw(t, prop.x() - w / 2, prop.y(), w, height);
    }

    /** True for props with a real flame: they get fire particles and cast light. */
    public static boolean burns(PropDef prop) {
        return switch (prop.art()) {
            case "torch", "brazier", "brazier_blue", "torch_wall", "torch_stand" -> true;
            default -> false;
        };
    }

    /** Where flames rise from, for the fire particles. */
    public static float fireY(PropDef prop) {
        return switch (prop.art()) {
            case "brazier" -> prop.y() + 92;
            case "brazier_blue" -> prop.y() + 112;
            case "torch_wall" -> prop.y() + 96;
            case "torch_stand" -> prop.y() + 140;
            default -> prop.y() + 18;
        };
    }

    public static void addLight(LightField lights, PropDef prop, float time, int index) {
        float flicker = 1 + 0.06f * Noise.wave(time * 11 + index);
        float radius = "brazier".equals(prop.art()) ? 520 : 380;
        boolean blue = "brazier_blue".equals(prop.art());
        lights.add(prop.x(), fireY(prop) + 10, radius * flicker, blue ? 0.4f : 1f, blue ? 0.85f : 0.62f, blue ? 1f : 0.3f,
                0.95f + 0.1f * Noise.wave(time * 13 + index * 2));
    }
}
