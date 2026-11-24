package com.wrapped.anim.rig;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RigLoader {
    private RigLoader() {
    }

    public static RigDefinition parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        float scale = root.getFloat("imageScale");
        if (scale <= 0) throw new IllegalArgumentException("imageScale must be > 0, was " + scale);
        float[] origin = root.get("origin").asFloatArray();

        List<BoneDef> bones = new ArrayList<>();
        Set<String> boneNames = new HashSet<>();
        for (JsonValue b : root.get("bones")) {
            String name = b.getString("name");
            String parent = b.getString("parent", null);
            if (!boneNames.add(name)) throw new IllegalArgumentException("duplicate bone '" + name + "'");
            if (parent == null && !bones.isEmpty()) {
                throw new IllegalArgumentException("second root bone '" + name + "' (only the first bone may omit parent)");
            }
            if (parent != null && bones.isEmpty()) {
                throw new IllegalArgumentException("first bone '" + name + "' must be the root and have no parent");
            }
            if (parent != null && !boneNames.contains(parent)) {
                throw new IllegalArgumentException("bone '" + name + "' has unknown parent '" + parent + "' (parents must be declared first)");
            }
            float[] pivot = b.get("pivot").asFloatArray();
            bones.add(new BoneDef(name, parent, pivot[0], pivot[1]));
        }

        List<PieceDef> pieces = new ArrayList<>();
        for (JsonValue p : root.get("pieces")) {
            String name = p.getString("name");
            String bone = p.getString("bone");
            requireBone(boneNames, "piece", name, bone);
            float[] rect = p.get("rect").asFloatArray();
            pieces.add(new PieceDef(name, bone, p.getString("image"), rect[0], rect[1], rect[2], rect[3], p.getInt("z")));
        }

        List<AnchorDef> anchors = new ArrayList<>();
        JsonValue anchorList = root.get("anchors");
        if (anchorList != null) {
            for (JsonValue a : anchorList) {
                String name = a.getString("name");
                String bone = a.getString("bone");
                requireBone(boneNames, "anchor", name, bone);
                float[] at = a.get("at").asFloatArray();
                anchors.add(new AnchorDef(name, bone, at[0], at[1]));
            }
        }
        return new RigDefinition(scale, origin[0], origin[1], List.copyOf(bones), List.copyOf(pieces), List.copyOf(anchors));
    }

    private static void requireBone(Set<String> boneNames, String kind, String name, String bone) {
        if (!boneNames.contains(bone)) {
            throw new IllegalArgumentException(kind + " '" + name + "' references missing bone '" + bone + "'");
        }
    }
}
