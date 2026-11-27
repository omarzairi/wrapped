package com.wrapped.world;

import java.util.List;

/** A room's boss: its type in the region's family, where its feet stand, and the doors that shut while it lives. */
public record BossDef(String type, float x, float y, List<Solid> doors) {
}
