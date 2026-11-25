package com.wrapped.anim;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.AnchorDef;
import com.wrapped.anim.rig.BoneDef;
import com.wrapped.anim.rig.PieceDef;
import com.wrapped.anim.rig.RigDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A posable puppet built from a rig. Positive bone rotation looks clockwise on screen when facing right,
 * because rig space is the source image (y down) and placement flips it to world space (y up).
 */
public final class Skeleton {
    private final RigDefinition def;
    private final Bone root;
    private final Map<String, Bone> bones;
    private final Map<String, AnchorDef> anchors;
    private final List<PieceSprite> drawOrder = new ArrayList<>();
    private final List<PieceSprite> drawOrderView = Collections.unmodifiableList(drawOrder);
    private final Affine2 placement = new Affine2();

    private Skeleton(RigDefinition def, Bone root, Map<String, Bone> bones, Map<String, AnchorDef> anchors) {
        this.def = def;
        this.root = root;
        this.bones = bones;
        this.anchors = anchors;
        rebuildDrawOrder();
    }

    /** Collects every piece in the tree, back to front by z; equal z keeps tree order. */
    private void rebuildDrawOrder() {
        drawOrder.clear();
        root.collectPieces(drawOrder);
        drawOrder.sort(Comparator.comparingInt(PieceSprite::z));
    }

    /** Adds a piece to a bone at runtime (a relic on the hero); a piece whose name is already present is ignored. */
    public void attach(String boneName, PieceSprite piece) {
        Bone bone = bone(boneName);
        for (PieceSprite existing : drawOrder) {
            if (existing.name().equals(piece.name())) return;
        }
        bone.add(piece);
        rebuildDrawOrder();
    }

    public static Skeleton build(RigDefinition def, Function<String, TextureRegion> regionForImage) {
        Map<String, Bone> bones = new LinkedHashMap<>();
        Bone root = null;
        for (BoneDef b : def.bones()) {
            Bone bone = new Bone(b.name(), b.pivotX(), b.pivotY());
            if (b.parent() == null) root = bone;
            else bones.get(b.parent()).add(bone);
            bones.put(b.name(), bone);
        }
        for (PieceDef p : def.pieces()) {
            bones.get(p.bone()).add(new PieceSprite(p, regionForImage.apply(p.image())));
        }
        Map<String, AnchorDef> anchors = new LinkedHashMap<>();
        for (AnchorDef a : def.anchors()) anchors.put(a.name(), a);
        Skeleton skeleton = new Skeleton(def, root, bones, anchors);
        skeleton.setPlacement(0, 0, 1, 1, 1);
        skeleton.update();
        return skeleton;
    }

    public Bone bone(String name) {
        Bone bone = bones.get(name);
        if (bone == null) throw new IllegalArgumentException("unknown bone '" + name + "'");
        return bone;
    }

    public void setPlacement(float x, float y, int facing, float squashX, float squashY) {
        placement.setToTranslation(x, y)
                .scale(def.imageScale() * facing * squashX, -def.imageScale() * squashY)
                .translate(-def.originX(), -def.originY());
    }

    public void resetPose() {
        for (Bone bone : bones.values()) bone.resetLocal();
    }

    public void update() {
        root.updateWorld(placement);
    }

    public Vector2 anchor(String name, Vector2 out) {
        AnchorDef a = anchors.get(name);
        if (a == null) throw new IllegalArgumentException("unknown anchor '" + name + "'");
        out.set(a.x(), a.y());
        bone(a.bone()).world().applyTo(out);
        return out;
    }

    public List<PieceSprite> piecesInDrawOrder() {
        return drawOrderView;
    }

    public void draw(Batch batch) {
        for (PieceSprite piece : drawOrder) piece.draw(batch);
    }
}
