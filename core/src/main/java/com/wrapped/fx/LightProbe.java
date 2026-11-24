package com.wrapped.fx;

/** How lit a world point is (0 = dark, 1 = fully lit). */
public interface LightProbe {
    float intensityAt(float x, float y);
}
