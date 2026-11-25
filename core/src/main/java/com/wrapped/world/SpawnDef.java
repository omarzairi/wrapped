package com.wrapped.world;

/** An enemy placed in a room, by type name; the region's factory turns the name into the right minion. */
public record SpawnDef(String type, float x, float y) {
}
