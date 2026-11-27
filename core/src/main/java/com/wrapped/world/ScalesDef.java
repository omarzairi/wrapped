package com.wrapped.world;

/** A balance of two pans as written in a room file: each pan's left edge, resting top and width, and how far a pan can sink. */
public record ScalesDef(float leftX, float leftTop, float leftWidth, float rightX, float rightTop, float rightWidth, float travel) {
}
