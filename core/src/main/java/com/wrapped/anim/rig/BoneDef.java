package com.wrapped.anim.rig;

/** A bone in source-image pixels (y down). parent is null for the root. */
public record BoneDef(String name, String parent, float pivotX, float pivotY) {
}
