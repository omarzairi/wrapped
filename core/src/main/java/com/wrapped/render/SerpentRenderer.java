package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.anim.SerpentSpine;

/**
 * Lays a serpent's body painting along a {@link SerpentSpine} as one continuous strip: each slice between two spine
 * points is a quad whose edges follow the curve's normals, so the scales bend smoothly with no seams or kinks. The
 * painting's top edge (the dark back) runs on the outside of the body facing right and its bottom edge (the pale belly)
 * on the inside; the strip tapers from base to tip. Mirroring for facing left keeps the belly toward the prince.
 */
public final class SerpentRenderer implements Disposable {
    /** The rounded caps at the ends of the painting are left out, so the strip has no lumps along it. */
    private static final float CAP = 0.06f;
    private final Texture body;
    private final float[] quad = new float[20];

    public SerpentRenderer(String bodyPath) {
        FileHandle file = Gdx.files.internal(bodyPath);
        body = file.exists() ? new Texture(file, true) : null;
        if (body != null) body.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
    }

    /**
     * Draws the spine (local pixels, facing right) placed at (originX, originY) and stretched across by mirror (the
     * facing times the edge-on width, -1..1), from thickBase at its first point to thickTip at its last.
     */
    public void draw(SpriteBatch batch, SerpentSpine spine, float originX, float originY, float mirror, float thickBase, float thickTip) {
        if (body == null) return;
        int n = spine.size();
        float color = batch.getPackedColor(), span = 1 - 2 * CAP;
        for (int i = 0; i + 1 < n; i++) {
            float k0 = i / (float) (n - 1), k1 = (i + 1) / (float) (n - 1);
            float h0 = MathUtils.lerp(thickBase, thickTip, k0) / 2, h1 = MathUtils.lerp(thickBase, thickTip, k1) / 2;
            float a0 = spine.angle(i), a1 = spine.angle(i + 1);
            float nx0 = -MathUtils.sinDeg(a0), ny0 = MathUtils.cosDeg(a0), nx1 = -MathUtils.sinDeg(a1), ny1 = MathUtils.cosDeg(a1);
            float u0 = CAP + span * k0, u1 = CAP + span * k1;
            corner(0, spine.x(i) + nx0 * h0, spine.y(i) + ny0 * h0, originX, originY, mirror, color, u0, 0);
            corner(1, spine.x(i) - nx0 * h0, spine.y(i) - ny0 * h0, originX, originY, mirror, color, u0, 1);
            corner(2, spine.x(i + 1) - nx1 * h1, spine.y(i + 1) - ny1 * h1, originX, originY, mirror, color, u1, 1);
            corner(3, spine.x(i + 1) + nx1 * h1, spine.y(i + 1) + ny1 * h1, originX, originY, mirror, color, u1, 0);
            batch.draw(body, quad, 0, quad.length);
        }
    }

    private void corner(int index, float x, float y, float originX, float originY, float mirror, float color, float u, float v) {
        int at = index * 5;
        quad[at] = originX + x * mirror;
        quad[at + 1] = originY + y;
        quad[at + 2] = color;
        quad[at + 3] = u;
        quad[at + 4] = v;
    }

    @Override
    public void dispose() {
        if (body != null) body.dispose();
    }
}
