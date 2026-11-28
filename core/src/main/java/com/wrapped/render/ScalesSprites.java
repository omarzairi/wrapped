package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.world.Arena;
import com.wrapped.world.Scales;

import java.util.List;
import java.util.function.Function;

/**
 * The Scales of Ma'at in their painted parts, laid out by {@link ScalesLayout}: the jackal pillar on the floor, two
 * chains from each end ring of the beam fanning down to the rim rings of its winged gold pan, and the jewelled beam
 * turned about its ankh hub. The beam keeps its drawn thickness however far apart the pans stand: its end caps and
 * hub are drawn as painted and the hieroglyph shaft between them repeats to fill the span. When any part's art is
 * missing, {@link ScalesRenderer}'s shapes stand in. The textures belong to the caller.
 */
public final class ScalesSprites {
    /** Beam art: its axis and the source spans of its end caps, shafts, hub, and end rings. */
    private static final float BEAM_H = 284, BEAM_AXIS = 185, BEAM_THICK = 70;
    private static final int CAP_L = 230, SHAFT_L = 470, HUB_R = 730, SHAFT_R = 970, RING_L = 110, RING_R = 1095;
    private static final float CHAIN_WIDTH = 9, PILLAR_AXIS = 167;

    private final Texture beam, chain, pillar, pan;
    private final TextureRegion capLeft, shaftLeft, hub, shaftRight, capRight, link = new TextureRegion();

    public ScalesSprites(Function<String, Texture> art) {
        beam = art.apply("scales_beam.png");
        chain = art.apply("scales_chain.png");
        pillar = art.apply("scales_pillar.png");
        pan = art.apply("scales_pan.png");
        if (beam == null) {
            capLeft = shaftLeft = hub = shaftRight = capRight = null;
            return;
        }
        int h = beam.getHeight();
        capLeft = new TextureRegion(beam, 0, 0, CAP_L, h);
        shaftLeft = new TextureRegion(beam, CAP_L, 0, SHAFT_L - CAP_L, h);
        hub = new TextureRegion(beam, SHAFT_L, 0, HUB_R - SHAFT_L, h);
        shaftRight = new TextureRegion(beam, HUB_R, 0, SHAFT_R - HUB_R, h);
        capRight = new TextureRegion(beam, SHAFT_R, 0, beam.getWidth() - SHAFT_R, h);
    }

    /** False when some part's art is missing, so the shapes stand in. */
    public boolean ready() {
        return beam != null && chain != null && pillar != null && pan != null;
    }

    public void draw(SpriteBatch batch, List<Scales> all, Arena room) {
        if (!ready()) return;
        batch.setColor(1, 1, 1, 1);
        for (Scales scales : all) draw(batch, ScalesLayout.of(scales, room));
    }

    private void draw(SpriteBatch batch, ScalesLayout l) {
        float height = l.pillarTop() - l.pillarBottom(), width = height * pillar.getWidth() / pillar.getHeight();
        batch.draw(pillar, l.hubX() - PILLAR_AXIS / pillar.getWidth() * width, l.pillarBottom(), width, height);
        for (ScalesLayout.Pan p : new ScalesLayout.Pan[]{l.left(), l.right()}) {
            drawChain(batch, p.ringLeftX(), p.ringY(), p.hangX(), p.hangY());
            drawChain(batch, p.ringRightX(), p.ringY(), p.hangX(), p.hangY());
        }
        drawBeam(batch, l);
        for (ScalesLayout.Pan p : new ScalesLayout.Pan[]{l.left(), l.right()}) batch.draw(pan, p.x(), p.y(), p.width(), p.height());
    }

    /** A chain from (x0, y0) up to (x1, y1): links repeated along the line at their drawn size, the last one cut short. */
    private void drawChain(SpriteBatch batch, float x0, float y0, float x1, float y1) {
        float dx = x1 - x0, dy = y1 - y0, length = (float) Math.sqrt(dx * dx + dy * dy);
        float scale = CHAIN_WIDTH / chain.getWidth(), segment = chain.getHeight() * scale;
        float angle = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees - 90;
        float ux = dx / length, uy = dy / length;
        for (float along = 0; along < length; along += segment) {
            float piece = Math.min(segment, length - along);
            int source = Math.max(1, Math.round(piece / scale));
            link.setTexture(chain);
            link.setRegion(0, chain.getHeight() - source, chain.getWidth(), source);
            batch.draw(link, x0 + ux * along - CHAIN_WIDTH / 2, y0 + uy * along, CHAIN_WIDTH / 2, 0, CHAIN_WIDTH, piece, 1, 1, angle);
        }
    }

    /** The beam turned about its hub: caps and hub as painted, each shaft repeated to reach the pans' rings. */
    private void drawBeam(SpriteBatch batch, ScalesLayout l) {
        float s = BEAM_THICK / BEAM_H, below = (BEAM_H - BEAM_AXIS) * s;
        float dx = l.right().hangX() - l.left().hangX(), dy = l.right().hangY() - l.left().hangY();
        float span = (float) Math.sqrt(dx * dx + dy * dy), hubHalf = (HUB_R - SHAFT_L) / 2f * s;
        float leftShaft = Math.max(0, span / 2 - hubHalf - (CAP_L - RING_L) * s);
        float rightShaft = Math.max(0, span / 2 - hubHalf - (RING_R - SHAFT_R) * s);
        slice(batch, l, hub, -hubHalf, 2 * hubHalf, below, s);
        repeat(batch, l, shaftLeft, -hubHalf - leftShaft, leftShaft, below, s);
        repeat(batch, l, shaftRight, hubHalf, rightShaft, below, s);
        slice(batch, l, capLeft, -hubHalf - leftShaft - CAP_L * s, CAP_L * s, below, s);
        slice(batch, l, capRight, hubHalf + rightShaft, capRight.getRegionWidth() * s, below, s);
    }

    /** Fills [from, from + length] along the beam with whole copies of a shaft, stretched a little to fit. */
    private void repeat(SpriteBatch batch, ScalesLayout l, TextureRegion shaft, float from, float length, float below, float s) {
        if (length <= 0) return;
        int copies = Math.max(1, Math.round(length / (shaft.getRegionWidth() * s)));
        float each = length / copies;
        for (int i = 0; i < copies; i++) slice(batch, l, shaft, from + i * each, each, below, s);
    }

    /** One slice of the beam whose left edge is u along the beam from the hub, turned with the beam about the hub. */
    private static void slice(SpriteBatch batch, ScalesLayout l, TextureRegion region, float u, float width, float below, float s) {
        float height = BEAM_H * s;
        batch.draw(region, l.hubX() + u, l.hubY() - below, -u, below, width, height, 1, 1, l.beamAngle());
    }
}
