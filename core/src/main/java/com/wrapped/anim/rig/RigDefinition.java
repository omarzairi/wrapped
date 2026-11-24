package com.wrapped.anim.rig;

import java.util.List;

/** A whole puppet rig as loaded from JSON. origin is the source-image point placed at the character's feet. */
public record RigDefinition(float imageScale, float originX, float originY,
                            List<BoneDef> bones, List<PieceDef> pieces, List<AnchorDef> anchors) {
}
