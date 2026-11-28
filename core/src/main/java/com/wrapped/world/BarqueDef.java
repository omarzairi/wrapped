package com.wrapped.world;

/**
 * Ra's barque as written in a room file: a one-way deck of the given width whose left end glides between
 * (fromX, fromTop) and (toX, toTop) at speed px/s, resting pause seconds at each end.
 */
public record BarqueDef(float fromX, float fromTop, float toX, float toTop, float width, float speed, float pause) {
}
