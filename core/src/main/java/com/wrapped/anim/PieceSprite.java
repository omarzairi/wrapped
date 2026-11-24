package com.wrapped.anim;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;
import com.wrapped.anim.rig.PieceDef;

import java.util.List;

/** Composite leaf: one image piece riding on its bone. The region must be flipped vertically (rig space is y-down). */
public final class PieceSprite implements RigNode {
    private final PieceDef def;
    private final TextureRegion region;
    private final Affine2 world = new Affine2();

    public PieceSprite(PieceDef def, TextureRegion region) {
        this.def = def;
        this.region = region;
    }

    public String name() {
        return def.name();
    }

    public int z() {
        return def.z();
    }

    public float width() {
        return def.width();
    }

    public float height() {
        return def.height();
    }

    public TextureRegion region() {
        return region;
    }

    /** Transform of the piece's top-left corner in source space; the quad spans (0,0)-(width,height). */
    public Affine2 world() {
        return world;
    }

    @Override
    public void updateWorld(Affine2 parentWorld) {
        world.set(parentWorld).translate(def.x(), def.y());
    }

    @Override
    public void collectPieces(List<PieceSprite> out) {
        out.add(this);
    }

    public void draw(Batch batch) {
        if (region != null) batch.draw(region, def.width(), def.height(), world);
    }
}
