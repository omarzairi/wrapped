package com.wrapped.world;

import java.util.List;

/**
 * A region's index: its rooms, where a new visit (or a death before the first shrine) starts, the ambient light its
 * rooms sit in before torches and spells add their own, and the glow its creatures and what they throw give off
 * (both red, green, blue).
 */
public record RegionDef(String id, String startRoom, String startEntry, List<String> rooms, float[] ambient, float[] glow) {
    /** The dark of a torch-lit tomb, for a region that names no ambient of its own. */
    public static final float[] TOMB_DARK = {0.12f, 0.10f, 0.16f};
    /** The Nile's teal, for a region that names no creature glow of its own. */
    public static final float[] NILE_TEAL = {0.4f, 1f, 0.92f};
}
