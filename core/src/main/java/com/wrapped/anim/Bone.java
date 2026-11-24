package com.wrapped.anim;

import com.badlogic.gdx.math.Affine2;

import java.util.ArrayList;
import java.util.List;

/** Composite: a joint that transforms all of its children (sub-bones and pieces). */
public final class Bone implements RigNode {
    private final String name;
    private final float pivotX, pivotY;
    private final List<RigNode> children = new ArrayList<>();
    private final Affine2 world = new Affine2();
    private float rotation, offsetX, offsetY, scaleX = 1, scaleY = 1;

    public Bone(String name, float pivotX, float pivotY) {
        this.name = name;
        this.pivotX = pivotX;
        this.pivotY = pivotY;
    }

    public void add(RigNode child) {
        children.add(child);
    }

    public String name() {
        return name;
    }

    public float get(BoneProperty property) {
        return switch (property) {
            case ROTATION -> rotation;
            case OFFSET_X -> offsetX;
            case OFFSET_Y -> offsetY;
            case SCALE_X -> scaleX;
            case SCALE_Y -> scaleY;
        };
    }

    public void set(BoneProperty property, float value) {
        switch (property) {
            case ROTATION -> rotation = value;
            case OFFSET_X -> offsetX = value;
            case OFFSET_Y -> offsetY = value;
            case SCALE_X -> scaleX = value;
            case SCALE_Y -> scaleY = value;
        }
    }

    public void resetLocal() {
        rotation = offsetX = offsetY = 0;
        scaleX = scaleY = 1;
    }

    public Affine2 world() {
        return world;
    }

    @Override
    public void updateWorld(Affine2 parentWorld) {
        world.set(parentWorld)
                .translate(pivotX + offsetX, pivotY + offsetY)
                .rotate(rotation)
                .scale(scaleX, scaleY)
                .translate(-pivotX, -pivotY);
        for (RigNode child : children) child.updateWorld(world);
    }

    @Override
    public void collectPieces(List<PieceSprite> out) {
        for (RigNode child : children) child.collectPieces(out);
    }
}
