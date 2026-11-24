package com.wrapped.anim.rig;

/** A named attachment point (eyes, shoulder, bandage roots...) on a bone, in source-image pixels. */
public record AnchorDef(String name, String bone, float x, float y) {
}
