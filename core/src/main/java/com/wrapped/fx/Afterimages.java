package com.wrapped.fx;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.utils.Array;
import com.wrapped.anim.PieceSprite;
import com.wrapped.anim.Skeleton;

/** Frozen copies of the puppet left behind during a dash. Draw with additive blending. */
public final class Afterimages {
    private static final float LIFE = 0.22f;

    private record Piece(TextureRegion region, float width, float height, Affine2 world) {
    }

    private static final class Ghost {
        final Array<Piece> pieces = new Array<>();
        float life = LIFE;
    }

    private final Array<Ghost> ghosts = new Array<>();

    public void capture(Skeleton skeleton) {
        Ghost ghost = new Ghost();
        for (PieceSprite p : skeleton.piecesInDrawOrder()) {
            ghost.pieces.add(new Piece(p.region(), p.width(), p.height(), new Affine2(p.world())));
        }
        ghosts.add(ghost);
    }

    public void update(float dt) {
        for (int i = ghosts.size - 1; i >= 0; i--) {
            Ghost g = ghosts.get(i);
            g.life -= dt;
            if (g.life <= 0) ghosts.removeIndex(i);
        }
    }

    public void clear() {
        ghosts.clear();
    }

    public int count() {
        return ghosts.size;
    }

    public void draw(Batch batch) {
        for (Ghost g : ghosts) {
            batch.setColor(1f, 0.7f, 0.32f, 0.55f * g.life / LIFE);
            for (Piece p : g.pieces) {
                if (p.region() != null) batch.draw(p.region(), p.width(), p.height(), p.world());
            }
        }
    }
}
