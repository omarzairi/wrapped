package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.GlyphAndBitmap;
import com.badlogic.gdx.utils.Disposable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The game's lettering: carved temple capitals (Cinzel Decorative) for titles and banners, Cinzel for the lines
 * under them, all with a dark carved edge and a soft shadow so they read on any wall, and real hieroglyphs
 * (Noto Sans Egyptian Hieroglyphs) that frame the titles. Fonts are rendered at 1.5x and drawn scaled down,
 * so text stays sharp in full screen. When the font files are missing, LibGDX's built-in font stands in.
 */
public final class Typography implements Disposable {
    /** Hieroglyphs used as ornaments, by Unicode code point. */
    public enum Glyph {
        ANKH(0x132F9), EYE_OF_HORUS(0x13080), SCARAB(0x131A3), SUN(0x131F3);

        final int codePoint;

        Glyph(int codePoint) {
            this.codePoint = codePoint;
        }
    }

    private static final float SUPERSAMPLE = 1.5f;
    private static final String CHARACTERS = FreeTypeFontGenerator.DEFAULT_CHARS + "—·’";
    private static final Color EDGE = new Color(0.1f, 0.05f, 0.015f, 1), SHADOW = new Color(0, 0, 0, 0.6f);

    /** The boss's name on his title card. */
    public final BitmapFont display;
    /** Wave, relic and rest banners. */
    public final BitmapFont banner;
    /** The boss's name over his health bar. */
    public final BitmapFont heading;
    /** Lines under titles: epithets, what a relic does. */
    public final BitmapFont body;
    /** The screen title and the control hints. */
    public final BitmapFont small;

    private final Map<Glyph, Texture> glyphs = new EnumMap<>(Glyph.class);
    private final GlyphLayout layout = new GlyphLayout();
    private final Texture white;

    public Typography() {
        FileHandle carved = Gdx.files.internal("fonts/CinzelDecorative-Bold.ttf"), plain = Gdx.files.internal("fonts/Cinzel.ttf");
        boolean ready = carved.exists() && plain.exists();
        FreeTypeFontGenerator titles = ready ? new FreeTypeFontGenerator(carved) : null;
        FreeTypeFontGenerator text = ready ? new FreeTypeFontGenerator(plain) : null;
        display = font(titles, 64, 3.2f, 4);
        banner = font(titles, 40, 2.4f, 3);
        heading = font(titles, 24, 1.6f, 2);
        body = font(text, 22, 1.4f, 2);
        small = font(text, 16, 1.1f, 1.5f);
        if (titles != null) titles.dispose();
        if (text != null) text.dispose();
        loadGlyphs(Gdx.files.internal("fonts/NotoSansEgyptianHieroglyphs-Regular.ttf"));
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        white = new Texture(dot);
        dot.dispose();
    }

    private static BitmapFont font(FreeTypeFontGenerator generator, int size, float edge, float shadow) {
        if (generator == null) {
            BitmapFont stand = new BitmapFont();
            stand.getData().setScale(size / 15f);
            return stand;
        }
        FreeTypeFontParameter p = new FreeTypeFontParameter();
        p.size = Math.round(size * SUPERSAMPLE);
        p.characters = CHARACTERS;
        p.color = Color.WHITE;
        p.borderWidth = edge * SUPERSAMPLE;
        p.borderColor = EDGE;
        p.shadowOffsetY = Math.round(shadow * SUPERSAMPLE);
        p.shadowColor = SHADOW;
        p.spaceX = Math.round(size * 0.04f * SUPERSAMPLE);
        p.genMipMaps = true;
        p.minFilter = Texture.TextureFilter.MipMapLinearLinear;
        p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(p);
        font.getData().setScale(1 / SUPERSAMPLE);
        font.setUseIntegerPositions(false);
        return font;
    }

    private void loadGlyphs(FileHandle file) {
        if (!file.exists()) return;
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(file);
        for (Glyph g : Glyph.values()) {
            if (!generator.hasGlyph(g.codePoint)) continue;
            GlyphAndBitmap drawn = generator.generateGlyphAndBitmap(g.codePoint, Math.round(48 * SUPERSAMPLE), false);
            if (drawn == null || drawn.bitmap == null || drawn.bitmap.getWidth() == 0) continue;
            Pixmap pixels = drawn.bitmap.getPixmap(Pixmap.Format.RGBA8888, Color.WHITE, 1f);
            Texture t = new Texture(pixels, true);
            t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            glyphs.put(g, t);
            pixels.dispose();
        }
        generator.dispose();
    }

    /** Width of a line of text in this font. */
    public float width(BitmapFont font, String text) {
        layout.setText(font, text);
        return layout.width;
    }

    /** Draws text centred on cx with its top at y, in the given colour. */
    public void centered(SpriteBatch batch, BitmapFont font, String text, float cx, float y, float r, float g, float b, float a) {
        font.setColor(r, g, b, a);
        layout.setText(font, text);
        font.draw(batch, text, cx - layout.width / 2, y);
    }

    /**
     * Draws a title centred on cx with a hieroglyph on each side of it, mirrored on the right as on a temple
     * lintel; the glyphs are as tall as the font's capitals.
     */
    public void framed(SpriteBatch batch, BitmapFont font, String text, Glyph glyph, float cx, float y,
                       float r, float g, float b, float a) {
        centered(batch, font, text, cx, y, r, g, b, a);
        Texture t = glyphs.get(glyph);
        if (t == null) return;
        float h = font.getCapHeight() * 1.15f, w = h * t.getWidth() / t.getHeight(), gap = font.getCapHeight() * 0.8f;
        float half = layout.width / 2, bottom = y - font.getCapHeight() - (h - font.getCapHeight()) / 2;
        drawGlyph(batch, t, cx - half - gap - w, bottom, w, h, false, r, g, b, a);
        drawGlyph(batch, t, cx + half + gap, bottom, w, h, true, r, g, b, a);
    }

    private static void drawGlyph(SpriteBatch batch, Texture t, float x, float y, float w, float h, boolean mirror,
                                  float r, float g, float b, float a) {
        batch.setColor(EDGE.r, EDGE.g, EDGE.b, a * 0.85f);
        for (int k = 0; k < 4; k++) {
            float ox = k % 2 == 0 ? -1.2f : 1.2f, oy = k < 2 ? -1.2f : 1.2f;
            batch.draw(t, x + ox, y + oy - 1.5f, w, h, 0, 0, t.getWidth(), t.getHeight(), mirror, false);
        }
        batch.setColor(r, g, b, a);
        batch.draw(t, x, y, w, h, 0, 0, t.getWidth(), t.getHeight(), mirror, false);
        batch.setColor(1, 1, 1, 1);
    }

    /** A hairline rule in the given colour, for underlining titles. */
    public void rule(SpriteBatch batch, float x, float y, float width, float thickness, float r, float g, float b, float a) {
        batch.setColor(r, g, b, a);
        batch.draw(white, x, y, width, thickness);
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void dispose() {
        for (BitmapFont f : new BitmapFont[]{display, banner, heading, body, small}) f.dispose();
        glyphs.values().forEach(Texture::dispose);
        white.dispose();
    }
}
