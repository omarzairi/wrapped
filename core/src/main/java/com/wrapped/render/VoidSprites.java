package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.world.Arena;
import com.wrapped.world.Barque;
import com.wrapped.world.Platform;

import java.util.List;
import java.util.function.Function;

/**
 * Apep's floating ruins and Ra's barque, from the void platforms sheet: every fixed ledge of a region that has the
 * art hangs over the void as a broken slab (small, medium or wide by its width) with chains and crumbling rock
 * beneath; every barque is the golden solar boat, its flat deck spanning the platform it carries the prince on, its
 * falcon prow facing the way it sails out and bobbing gently. Regions without the art draw nothing here.
 */
public final class VoidSprites {
    private static final float MEDIUM_FROM = 260, WIDE_FROM = 520, SLAB_OVERHANG = 1.06f, SLAB_SINK = 0.06f;
    /** Where the barque's flat deck runs in its painting, as fractions of the painting's width and height. */
    private static final float DECK_LEFT = 0.107f, DECK_RIGHT = 0.867f, DECK_DOWN = 0.716f, BOB = 3;

    private final Texture small, medium, wide, barque;

    public VoidSprites(Function<String, Texture> art) {
        small = art.apply("float_small.png");
        medium = art.apply("float_medium.png");
        wide = art.apply("float_wide.png");
        barque = art.apply("barque.png");
    }

    /** True when the region has floating ruins to hang its ledges on. */
    public boolean ready() {
        return small != null && medium != null && wide != null;
    }

    public void drawLedges(SpriteBatch batch, Arena room) {
        if (!ready()) return;
        batch.setColor(1, 1, 1, 1);
        for (Platform p : room.fixedPlatforms()) {
            float span = p.right() - p.left();
            Texture slab = span >= WIDE_FROM ? wide : span >= MEDIUM_FROM ? medium : small;
            float w = span * SLAB_OVERHANG, h = w * slab.getHeight() / slab.getWidth();
            batch.draw(slab, (p.left() + p.right()) / 2 - w / 2, p.top() + SLAB_SINK * h - h, w, h);
        }
    }

    public void drawBarques(SpriteBatch batch, List<Barque> barques, float time) {
        if (barque == null) return;
        batch.setColor(1, 1, 1, 1);
        for (Barque b : barques) {
            Platform deck = b.platform();
            boolean prowRight = b.def().toX() > b.def().fromX();
            float w = (deck.right() - deck.left()) / (DECK_RIGHT - DECK_LEFT), h = w * barque.getHeight() / barque.getWidth();
            float lead = prowRight ? 1 - DECK_RIGHT : DECK_LEFT;
            float x = deck.left() - lead * w, y = deck.top() - (1 - DECK_DOWN) * h + BOB * MathUtils.sin(time * 1.5f + deck.left() * 0.01f);
            batch.draw(barque, x, y, w, h, 0, 0, barque.getWidth(), barque.getHeight(), prowRight, false);
        }
    }

    /** Shape pass for a region without the barque painting: a gold deck over a dark hull. Filled ShapeRenderer. */
    public void drawBarqueShapes(ShapeRenderer s, List<Barque> barques) {
        if (barque != null) return;
        for (Barque b : barques) {
            Platform deck = b.platform();
            float w = deck.right() - deck.left();
            s.setColor(0.25f, 0.18f, 0.3f, 1);
            s.rect(deck.left() + 10, deck.top() - 40, w - 20, 34);
            s.setColor(0.9f, 0.7f, 0.3f, 1);
            s.rect(deck.left(), deck.top() - 10, w, 10);
        }
    }
}
