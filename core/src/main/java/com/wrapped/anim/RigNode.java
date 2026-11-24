package com.wrapped.anim;

import com.badlogic.gdx.math.Affine2;

import java.util.List;

/**
 * Composite pattern component. A puppet is a tree of {@link Bone}s (composites) whose leaves are
 * {@link PieceSprite}s, so one call on the root poses and gathers the whole character.
 */
public interface RigNode {
    void updateWorld(Affine2 parentWorld);

    void collectPieces(List<PieceSprite> out);
}
