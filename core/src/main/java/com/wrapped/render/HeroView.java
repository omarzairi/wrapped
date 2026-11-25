package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.anim.AnimationClip;
import com.wrapped.anim.ClipLoader;
import com.wrapped.anim.ClipPlayer;
import com.wrapped.anim.HeroPoser;
import com.wrapped.anim.PieceSprite;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.Skeleton;
import com.wrapped.anim.rig.PieceDef;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.RunResumed;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.fx.Afterimages;
import com.wrapped.fx.BandageRope;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Noise;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;

import java.util.Locale;
import java.util.Map;

/**
 * Everything that makes the prince look alive, for any screen: his puppet and its pose, slash clips, floating
 * bandages, dash ghosts, glowing eyes, the Akh aura, and the relic wrapped onto him.
 */
public final class HeroView implements Disposable {
    private static final float GHOST_INTERVAL = 0.022f;
    private static final String[] ROPE_ANCHORS = {"tailHead", "tailWaist", "tailKilt"};

    private final Skeleton skeleton;
    private final Map<String, AnimationClip> clipLibrary;
    private final HeroPoser poser;
    private final ClipPlayer clips = new ClipPlayer();
    private final BandageRope[] ropes = {new BandageRope(8, 12, 15, 9), new BandageRope(6, 11, 12, 8), new BandageRope(4, 10, 10, 7)};
    private final Afterimages afterimages = new Afterimages();
    private final Vector2 v = new Vector2();
    private Texture relicTexture;
    private float ghostTimer, ropeLift;

    public HeroView(RigAssets rigs) {
        skeleton = rigs.loadSkeleton(Gdx.files.internal("hero/hero.rig.json"));
        clipLibrary = ClipLoader.parse(Gdx.files.internal("hero/hero.clips.json").readString("UTF-8"));
        poser = new HeroPoser(skeleton);
    }

    public void listenTo(EventBus bus) {
        poser.listenTo(bus);
        bus.subscribe(RelicGained.class, e -> wrapRelic(e.relicId()));
        bus.subscribe(RunResumed.class, e -> e.relics().forEach(this::wrapRelic));
        bus.subscribe(HeroRespawned.class, e -> {
            resetTrails();
            clips.stop();
        });
        bus.subscribe(SlashStarted.class, e -> {
            AnimationClip clip = clipLibrary.get("slash_" + e.kind().name().toLowerCase(Locale.ROOT));
            if (clip != null) clips.play(clip);
        });
    }

    /** Lays the bandages out fresh and drops the ghosts, after a jump in position (a respawn or a new room). */
    public void resetTrails() {
        for (BandageRope rope : ropes) rope.reset();
        afterimages.clear();
    }

    /** Wraps the relic onto the prince's puppet: the Decorator's effect made visible. */
    private void wrapRelic(String relicId) {
        if (relicTexture != null) return;
        relicTexture = RelicArt.texture(relicId);
        if (relicTexture == null) return;
        TextureRegion region = new TextureRegion(relicTexture);
        region.flip(false, true);
        skeleton.attach("body", new PieceSprite(new PieceDef("relic_" + relicId, "body", null, 500, 840, 120, 120, 3), region));
    }

    public void pose(Hero hero, float dt) {
        skeleton.resetPose();
        poser.pose(hero, dt);
        clips.update(dt);
        clips.apply(skeleton);
        skeleton.setPlacement(hero.body().x, hero.body().y, hero.facing(), poser.squashX(), poser.squashY());
        skeleton.update();
        float liftTarget = hero.state().form() == HeroForm.AKH ? 1 : 0;
        ropeLift += (liftTarget - ropeLift) * Math.min(1, 3 * dt);
        float ground = hero.arena().groundBelow(hero.body().x, hero.body().y + 1);
        for (int i = 0; i < ropes.length; i++) {
            ropes[i].setBuoyancy(ropeLift);
            skeleton.anchor(ROPE_ANCHORS[i], v);
            ropes[i].update(v.x, v.y, dt, hero.time(), hero.facing(), ground);
        }
        if (hero.state().form() == HeroForm.SHEUT) {
            ghostTimer -= dt;
            if (ghostTimer <= 0) {
                ghostTimer = GHOST_INTERVAL;
                afterimages.capture(skeleton);
            }
        } else {
            ghostTimer = 0;
        }
    }

    public void update(float dt) {
        afterimages.update(dt);
    }

    /** Filled ShapeRenderer, normal blending. */
    public void drawRopes(ShapeRenderer s) {
        for (BandageRope rope : ropes) rope.draw(s);
    }

    public void drawPuppet(SpriteBatch batch) {
        skeleton.draw(batch);
    }

    /** Additive SpriteBatch: the Akh aura, the glowing eyes and the dash ghosts. */
    public void drawGlow(SpriteBatch batch, Texture soft, Hero hero, float time) {
        AkhAura.drawGlow(batch, soft, skeleton, hero, AkhAura.intensity(hero), time);
        float flicker = 0.85f + 0.1f * Noise.wave(time * 6);
        for (String eye : new String[]{"eyeLeft", "eyeRight"}) {
            skeleton.anchor(eye, v);
            batch.setColor(1f, 0.7f, 0.28f, 0.9f * flicker);
            batch.draw(soft, v.x - 13, v.y - 13, 26, 26);
            batch.setColor(1f, 0.6f, 0.2f, 0.22f * flicker);
            batch.draw(soft, v.x - 40, v.y - 40, 80, 80);
        }
        afterimages.draw(batch);
    }

    /** Additive filled ShapeRenderer: the Akh crown of rays. */
    public void drawGlowShapes(ShapeRenderer s, Hero hero, float time) {
        AkhAura.drawRays(s, hero, AkhAura.intensity(hero), time);
    }

    /** The prince's own light (his eyes light the scene), brighter in Akh form. */
    public void addLights(LightField lights, Hero hero) {
        skeleton.anchor("headCenter", v);
        lights.add(v.x, v.y, 270, 1f, 0.78f, 0.45f, 0.85f);
        AkhAura.addLight(lights, hero, AkhAura.intensity(hero));
    }

    public Skeleton skeleton() {
        return skeleton;
    }

    @Override
    public void dispose() {
        if (relicTexture != null) relicTexture.dispose();
    }
}
