package com.wrapped.anim.rig;

/** An image piece attached to a bone; x/y/width/height is where the piece sat in the source image. */
public record PieceDef(String name, String bone, String image, float x, float y, float width, float height, int z) {
}
