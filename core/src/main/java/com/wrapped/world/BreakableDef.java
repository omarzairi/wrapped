package com.wrapped.world;

/** A cracked wall in a room file: solid until it takes hp hits, then open for the rest of the run. */
public record BreakableDef(String id, float x, float y, float width, float height, int hp) {
}
