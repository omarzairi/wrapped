package com.wrapped.anim;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.anim.rig.RigLoader;

import java.util.HashMap;
import java.util.Map;

/** Loads rigs from the assets folder and owns the piece textures (needs a GL context). */
public final class RigAssets implements Disposable {
    private final Map<String, Texture> textures = new HashMap<>();

    public Skeleton loadSkeleton(FileHandle rigJson) {
        return Skeleton.build(RigLoader.parse(rigJson.readString("UTF-8")), this::region);
    }

    private TextureRegion region(String imagePath) {
        Texture texture = textures.computeIfAbsent(imagePath, path -> {
            Texture t = new Texture(Gdx.files.internal(path), true);
            t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            return t;
        });
        TextureRegion region = new TextureRegion(texture);
        region.flip(false, true);
        return region;
    }

    @Override
    public void dispose() {
        for (Texture t : textures.values()) t.dispose();
        textures.clear();
    }
}
