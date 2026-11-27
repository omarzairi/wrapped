package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;

/** Optional art: a smooth texture, or null when the file is missing so callers fall back to drawn stand-ins. */
public final class Art {
    private Art() {
    }

    public static Texture load(String path) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }
}
