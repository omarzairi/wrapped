package com.wrapped.world;

/** Something lying in a room to be picked up once per run (an "ankh_shard"), standing at (x, y). */
public record PickupDef(String id, String type, float x, float y) {
}
