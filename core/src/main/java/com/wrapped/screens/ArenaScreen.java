package com.wrapped.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.GameConfig;
import com.wrapped.anim.AnimationClip;
import com.wrapped.anim.ClipLoader;
import com.wrapped.anim.ClipPlayer;
import com.wrapped.anim.HeroPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.Skeleton;
import com.wrapped.combat.CombatResolver;
import com.wrapped.debug.AutoplayScript;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.debug.AutoplayStats;
import com.wrapped.debug.ScriptAction;
import com.wrapped.debug.ScriptedInput;
import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.fx.Afterimages;
import com.wrapped.fx.BandageRope;
import com.wrapped.fx.CameraRig;
import com.wrapped.fx.FeedbackFx;
import com.wrapped.fx.HitStop;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Lighting;
import com.wrapped.fx.Noise;
import com.wrapped.fx.ParticleSystem;
import com.wrapped.fx.SlashArcs;
import com.wrapped.fx.SoftTextures;
import com.wrapped.gate.TrainingArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroInput;
import com.wrapped.input.InputLatch;
import com.wrapped.input.KeyboardInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.render.Backdrop;
import com.wrapped.render.DummyRenderer;
import com.wrapped.world.Arena;
import com.wrapped.world.TestArena;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The M1 test arena: wires gameplay, animation, feedback and rendering together in a fixed frame order. */
public final class ArenaScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float RESPAWN_DELAY = 1.2f, GHOST_INTERVAL = 0.022f;
    private static final String[] ROPE_ANCHORS = {"tailHead", "tailWaist", "tailKilt"};

    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, cam);
    private final Matrix4 screenProj = new Matrix4().setToOrtho2D(0, 0, VW, VH);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = new BitmapFont();
    private final EventBus bus = new EventBus();
    private final Arena arena = TestArena.ARENA;
    private final Hero hero = new Hero(bus, arena, TestArena.SPAWN_X);
    private final List<Enemy> enemies = TestArena.createEnemies();
    private final CombatResolver combat = new CombatResolver(bus);
    private final RigAssets rigAssets = new RigAssets();
    private final Skeleton skeleton = rigAssets.loadSkeleton(Gdx.files.internal("hero/hero.rig.json"));
    private final Map<String, AnimationClip> clipLibrary = ClipLoader.parse(Gdx.files.internal("hero/hero.clips.json").readString("UTF-8"));
    private final HeroPoser poser = new HeroPoser(skeleton);
    private final ClipPlayer clips = new ClipPlayer();
    private final BandageRope[] ropes = {new BandageRope(8, 12, 15, 9), new BandageRope(6, 11, 12, 8), new BandageRope(4, 10, 10, 7)};
    private final ParticleSystem particles = new ParticleSystem(new RandomXS128(42));
    private final SlashArcs arcs = new SlashArcs();
    private final Afterimages afterimages = new Afterimages();
    private final HitStop hitStop = new HitStop();
    private final CameraRig camera = new CameraRig(VW, VH, arena.width());
    private final Lighting lighting = new Lighting((int) VW, (int) VH);
    private final LightField lights = new LightField();
    private final Texture soft = SoftTextures.softCircle(128), vignette = SoftTextures.vignette(256);
    private final Texture wall = new Texture(Gdx.files.internal("arena/test_tomb.png"), true);
    private final Backdrop backdrop = new Backdrop(wall, new TrainingArenaFactory().theme());
    private final KeyboardInput keyboard = new KeyboardInput();
    private final HeroInput input = new HeroInput();
    private final InputLatch inputLatch = new InputLatch();
    private final Vector2 v = new Vector2();

    private final AutoplayScript script;
    private final ScriptedInput scripted;
    private final AutoplayStats stats;
    private float time, scriptTime, prevScriptTime, respawnTimer, ghostTimer, fireAccumulator;
    private boolean finished;

    public ArenaScreen(String autoplayScriptOrNull) {
        wall.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        particles.seedMotes(70, 0, arena.width(), arena.floorY(), VH);

        ThothRecord.getInstance().listenTo(bus);
        hitStop.listenTo(bus);
        camera.listenTo(bus);
        poser.listenTo(bus);
        new FeedbackFx(particles, arcs, skeleton).listenTo(bus);
        bus.subscribe(SlashStruck.class, e -> {
            skeleton.anchor("shoulder", v);
            lighting.flash(v.x + 70 * e.facing(), v.y, 0.7f);
        });
        bus.subscribe(EnemyHit.class, e -> lighting.flash(e.x(), e.y() + 20, 1f));
        bus.subscribe(HeroRespawned.class, e -> {
            for (BandageRope rope : ropes) rope.reset();
            clips.stop();
            afterimages.clear();
        });
        bus.subscribe(SlashStarted.class, e -> {
            AnimationClip clip = clipLibrary.get("slash_" + e.kind().name().toLowerCase(Locale.ROOT));
            if (clip != null) clips.play(clip);
        });

        if (autoplayScriptOrNull != null) {
            script = AutoplayScripts.byName(autoplayScriptOrNull);
            scripted = new ScriptedInput(script.steps());
            stats = new AutoplayStats();
            stats.listenTo(bus);
            script.shots().listenTo(bus);
        } else {
            script = null;
            scripted = null;
            stats = null;
        }
    }

    @Override
    public void render(float delta) {
        float realDt = script != null ? 1 / 60f : Math.min(delta, GameConfig.MAX_FRAME_DT);
        time += realDt;
        float dt = hitStop.filter(realDt);
        readInput(realDt);

        hero.update(inputLatch.next(input, dt > 0), dt);
        for (Enemy e : enemies) e.update(dt);
        combat.resolve(hero, enemies);
        if (hero.isDead()) {
            respawnTimer += realDt;
            if (respawnTimer >= RESPAWN_DELAY) {
                respawnTimer = 0;
                hero.respawn();
            }
        }

        poseHero(dt);
        updateEffects(dt, realDt);
        buildLights();

        lighting.render(cam, lights, soft, batch);
        viewport.apply();
        drawScene();
        lighting.apply(batch, screenProj);
        drawGlow();
        drawOverlay();
        if (script != null) runAutoplayChecks();
    }

    private void readInput(float realDt) {
        if (script != null) {
            prevScriptTime = scriptTime;
            scriptTime += realDt;
            scripted.sample(prevScriptTime, scriptTime, input);
            for (ScriptAction action : scripted.windowActionsDue(prevScriptTime, scriptTime)) {
                if (action == ScriptAction.RESIZE_SMALL) Gdx.graphics.setWindowedMode(1000, 700);
                else Gdx.graphics.setWindowedMode((int) VW, (int) VH);
            }
            return;
        }
        keyboard.read(input);
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode((int) VW, (int) VH);
            else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }
    }

    private void poseHero(float dt) {
        skeleton.resetPose();
        poser.pose(hero, dt);
        clips.update(dt);
        clips.apply(skeleton);
        skeleton.setPlacement(hero.body().x, hero.body().y, hero.facing(), poser.squashX(), poser.squashY());
        skeleton.update();
        for (int i = 0; i < ropes.length; i++) {
            skeleton.anchor(ROPE_ANCHORS[i], v);
            ropes[i].update(v.x, v.y, dt, hero.time(), hero.facing(), arena.floorY());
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

    private void updateEffects(float dt, float realDt) {
        fireAccumulator += dt * 60;
        while (fireAccumulator >= 1) {
            fireAccumulator--;
            for (float x : backdrop.brazierXs()) particles.fire(x, arena.floorY() + 92);
        }
        particles.update(dt, arena.floorY());
        arcs.update(dt);
        afterimages.update(dt);
        lighting.update(dt);
        ThothRecord.getInstance().addPlayTime(realDt);
        camera.update(realDt, hero.body().x, hero.facing(), hero.body().vx);
        camera.apply(cam);
    }

    private void buildLights() {
        lights.clear();
        backdrop.addLights(lights, camera.x(), time, arena.floorY());
        skeleton.anchor("headCenter", v);
        lights.add(v.x, v.y, 270, 1f, 0.78f, 0.45f, 0.85f);
        lighting.contribute(lights);
    }

    private void drawScene() {
        ScreenUtils.clear(0.02f, 0.015f, 0.03f, 1);
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        backdrop.draw(batch, camera.x());
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(cam.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        backdrop.drawShapes(shapes, arena);
        for (Enemy e : enemies) if (e instanceof DummyEnemy d) DummyRenderer.draw(shapes, d);
        particles.drawShards(shapes);
        for (BandageRope rope : ropes) rope.draw(shapes);
        shapes.end();

        batch.begin();
        particles.drawNormal(batch, soft);
        batch.setColor(Color.WHITE);
        skeleton.draw(batch);
        batch.end();
    }

    private void drawGlow() {
        batch.setProjectionMatrix(cam.combined);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();
        float[] braziers = backdrop.brazierXs();
        for (int k = 0; k < braziers.length; k++) {
            batch.setColor(1f, 0.5f, 0.18f, 0.22f + 0.05f * Noise.wave(time * 12 + k));
            batch.draw(soft, braziers[k] - 130, arena.floorY() + 90 - 130, 260, 260);
        }
        particles.drawAdditive(batch, soft, lights);
        float flicker = 0.85f + 0.1f * Noise.wave(time * 6);
        for (String eye : new String[]{"eyeLeft", "eyeRight"}) {
            skeleton.anchor(eye, v);
            batch.setColor(1f, 0.7f, 0.28f, 0.9f * flicker);
            batch.draw(soft, v.x - 13, v.y - 13, 26, 26);
            batch.setColor(1f, 0.6f, 0.2f, 0.22f * flicker);
            batch.draw(soft, v.x - 40, v.y - 40, 80, 80);
        }
        afterimages.draw(batch);
        batch.end();
        batch.setColor(Color.WHITE);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        arcs.draw(shapes);
        particles.drawSparks(shapes);
        shapes.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void drawOverlay() {
        batch.setProjectionMatrix(screenProj);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(vignette, 0, 0, VW, VH);
        font.setColor(0.95f, 0.82f, 0.55f, 1);
        font.draw(batch, "WRAPPED  -  milestone 1 test arena", 20, VH - 18);
        font.setColor(0.8f, 0.75f, 0.65f, 1);
        font.draw(batch, "A/D move   SPACE jump   J slash (S+J in the air = pogo)   K dash   F11 fullscreen", 20, VH - 42);
        font.draw(batch, "state " + hero.state().id() + "    HP " + hero.health() + "/5    deaths " + ThothRecord.getInstance().deaths()
                + "    " + Gdx.graphics.getFramesPerSecond() + " fps", 20, VH - 66);
        batch.end();
    }

    private void runAutoplayChecks() {
        for (String label : script.shots().due(prevScriptTime, scriptTime)) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.local("../shots/" + script.name() + "/" + label + ".png"), pm, 6, true);
            pm.dispose();
        }
        if (!finished && scriptTime >= script.endTime()) {
            finished = true;
            System.out.println("AUTOPLAY " + script.name() + " " + stats.summary());
            Gdx.app.exit();
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        rigAssets.dispose();
        lighting.dispose();
        soft.dispose();
        vignette.dispose();
        wall.dispose();
    }
}
