package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroHealed;

/**
 * The radiant ankh from the judgment effects sheet: whenever an ankh comes back to the prince (the Feather of Ma'at
 * weighing his blows true), it pops up above his head, rises with him and fades. Drawn over the light map.
 */
public final class AnkhBurst implements Disposable {
    private static final float LIFE = 0.9f, SIZE = 84, ABOVE = 120, RISE = 46;
    private final Texture ankh;
    private float age = LIFE;

    public AnkhBurst(EventBus bus) {
        FileHandle file = Gdx.files.internal("boss/fx/judgment_ankh.png");
        ankh = file.exists() ? new Texture(file, true) : null;
        if (ankh != null) ankh.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        bus.subscribe(HeroHealed.class, e -> age = 0);
    }

    public void update(float dt) {
        age = Math.min(LIFE, age + dt);
    }

    /** Above the prince standing at (x, y), while a burst is under way. */
    public void draw(SpriteBatch batch, float x, float y) {
        if (ankh == null || age >= LIFE) return;
        float k = age / LIFE, pop = 0.6f + 0.4f * Interpolation.swingOut.apply(Math.min(1, k * 3));
        float w = SIZE * pop, h = w * ankh.getHeight() / ankh.getWidth();
        batch.setColor(1, 1, 1, 1 - k * k);
        batch.draw(ankh, x - w / 2, y + ABOVE + RISE * k, w, h);
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void dispose() {
        if (ankh != null) ankh.dispose();
    }
}
