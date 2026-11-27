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
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.GameConfig;
import com.wrapped.anim.BossPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.Skeleton;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.combat.CombatResolver;
import com.wrapped.debug.AutoplayScript;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.debug.AutoplayStats;
import com.wrapped.debug.Autopilot;
import com.wrapped.debug.ScriptAction;
import com.wrapped.debug.ScriptedInput;
import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.HeroBlocked;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.fx.CameraRig;
import com.wrapped.fx.FeedbackFx;
import com.wrapped.fx.HitStop;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Lighting;
import com.wrapped.fx.Noise;
import com.wrapped.fx.ParticleSystem;
import com.wrapped.fx.SlashArcs;
import com.wrapped.fx.SlowMotion;
import com.wrapped.fx.SoftTextures;
import com.wrapped.fx.SurfaceBursts;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.ArenaTheme;
import com.wrapped.gate.Gate;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.input.InputLatch;
import com.wrapped.input.KeyboardInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.render.AkhAura;
import com.wrapped.render.Backdrop;
import com.wrapped.render.DummyRenderer;
import com.wrapped.render.HeroView;
import com.wrapped.render.Hud;
import com.wrapped.render.MinionRenderer;
import com.wrapped.render.MinionSprites;
import com.wrapped.WrappedGame;
import com.wrapped.render.Typography;
import com.wrapped.render.Typography.Glyph;
import com.wrapped.render.WaterFx;
import com.wrapped.render.SpellRenderer;
import com.wrapped.render.WaterStrip;
import com.wrapped.world.Arena;

import java.util.List;

/** One gate built by an {@link ArenaFactory}: wires gameplay, animation, feedback and rendering together in a fixed frame order. */
public final class ArenaScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float RESPAWN_DELAY = 1.2f, CLEARED_LINGER = 3f;

    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, cam);
    private final Matrix4 screenProj = new Matrix4().setToOrtho2D(0, 0, VW, VH);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Typography type = new Typography();
    private final EventBus bus = new EventBus();
    private final ArenaFactory factory;
    private final WrappedGame game;
    private final ArenaTheme theme;
    private final Arena arena;
    private final Hero hero;
    private final Gate gate;
    private final CombatResolver combat = new CombatResolver(bus);
    private final RigAssets rigAssets = new RigAssets();
    private final HeroView heroView = new HeroView(rigAssets);
    private final Skeleton bossSkeleton;
    private final BossPoser bossPoser;
    private final ParticleSystem particles = new ParticleSystem(new RandomXS128(42));
    private final SlashArcs arcs = new SlashArcs();
    private final MinionSprites minionSprites = new MinionSprites();
    private final WaterFx waterFx = new WaterFx();
    private final SurfaceBursts surfaceBursts = new SurfaceBursts(0.7f);
    private final HitStop hitStop = new HitStop();
    private final SlowMotion slowMotion = new SlowMotion();
    private final CameraRig camera;
    private final Lighting lighting = new Lighting((int) VW, (int) VH);
    private final LightField lights = new LightField();
    private final Texture soft = SoftTextures.softCircle(128), vignette = SoftTextures.vignette(256);
    private final Texture wall;
    private final Backdrop backdrop;
    private final Hud hud;
    private final KeyboardInput keyboard = new KeyboardInput();
    private final HeroInput input = new HeroInput();
    private final InputLatch inputLatch = new InputLatch();
    private final Vector2 v = new Vector2();

    private final AutoplayScript script;
    private final ScriptedInput scripted;
    private final AutoplayStats stats;
    private final Autopilot autopilot;
    private float time, scriptTime, prevScriptTime, respawnTimer, fireAccumulator, clearedAt = -1;
    private boolean finished;

    public ArenaScreen(ArenaFactory factory, String autoplayScriptOrNull) {
        this(null, factory, autoplayScriptOrNull);
    }

    /** game, when given, lets ESC leave the arena for the title screen. */
    public ArenaScreen(WrappedGame game, ArenaFactory factory, String autoplayScriptOrNull) {
        this.game = game;
        this.factory = factory;
        theme = factory.theme();
        arena = factory.createArena();
        hero = new Hero(bus, arena, factory.heroSpawnX());
        hero.setRandom(new RandomXS128(77));
        gate = new Gate(factory, bus, hero, new RandomXS128(1234));
        camera = new CameraRig(VW, VH, arena.width());
        wall = new Texture(Gdx.files.internal(theme.backdrop()), true);
        wall.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        backdrop = new Backdrop(wall, theme);
        bossSkeleton = theme.bossRig() == null ? null : rigAssets.loadSkeleton(Gdx.files.internal(theme.bossRig()));
        bossPoser = bossSkeleton == null ? null : new BossPoser(bossSkeleton);
        hud = new Hud(type, theme.bossEpithet());
        particles.seedMotes(70, 0, arena.width(), arena.floorY(), VH);

        ThothRecord.getInstance().listenTo(bus);
        hitStop.listenTo(bus);
        slowMotion.listenTo(bus);
        camera.listenTo(bus);
        heroView.listenTo(bus);
        hud.listenTo(bus);
        new FeedbackFx(particles, arcs, heroView.skeleton()).listenTo(bus);
        bus.subscribe(SlashStruck.class, e -> {
            heroView.skeleton().anchor("shoulder", v);
            lighting.flash(v.x + 70 * e.facing(), v.y, 0.7f);
        });
        bus.subscribe(EnemyHit.class, e -> lighting.flash(e.x(), e.y() + 20, 1f));
        bus.subscribe(HeroBlocked.class, e -> lighting.flash(e.x(), e.y() + 80, 0.8f));
        bus.subscribe(BossAttackStarted.class, e -> lighting.flash(e.x(), e.y() + 220, 0.9f));
        bus.subscribe(AkhAwakened.class, e -> lighting.flash(e.x(), e.y() + 100, 1f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> lighting.flash(e.x(), e.y(), 1f));
        bus.subscribe(BossAppeared.class, e -> {
            if (bossPoser != null) bossPoser.reset(gate.boss());
        });

        if (autoplayScriptOrNull != null) {
            script = AutoplayScripts.byName(autoplayScriptOrNull);
            scripted = new ScriptedInput(script.steps());
            stats = new AutoplayStats();
            stats.listenTo(bus);
            script.shots().listenTo(bus);
            autopilot = script.autopilot() ? new Autopilot() : null;
            ThothRecord.getInstance().setDemoInvincible(script.invincible());
            bus.subscribe(GateCleared.class, e -> clearedAt = scriptTime);
        } else {
            script = null;
            scripted = null;
            stats = null;
            autopilot = null;
        }
        gate.start();
    }

    @Override
    public void render(float delta) {
        if (game != null && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.showTitle();
            return;
        }
        float realDt = script != null ? 1 / 60f : Math.min(delta, GameConfig.MAX_FRAME_DT);
        time += realDt;
        float dt = slowMotion.filter(realDt, hitStop.filter(realDt));
        readInput(realDt);

        hero.update(inputLatch.next(input, dt > 0), dt);
        gate.update(dt);
        List<Enemy> enemies = gate.enemies();
        for (Enemy e : enemies) e.update(dt);
        hero.projectiles().update(dt, enemies);
        combat.resolve(hero, enemies);
        if (hero.isDead()) {
            respawnTimer += realDt;
            if (respawnTimer >= RESPAWN_DELAY) {
                respawnTimer = 0;
                hero.respawn();
            }
        }

        heroView.pose(hero, dt);
        poseBoss(dt);
        updateEffects(dt, realDt);
        buildLights();

        lighting.render(cam, lights, soft, batch);
        viewport.apply();
        drawScene();
        lighting.apply(batch, screenProj);
        drawAkhDim();
        drawGlow();
        drawOverlay();
        if (script != null) runAutoplayChecks();
    }

    private void readInput(float realDt) {
        if (script != null) {
            prevScriptTime = scriptTime;
            scriptTime += realDt;
            if (autopilot != null) {
                autopilot.drive(hero, gate.enemies(), realDt, input);
                return;
            }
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

    private void poseBoss(float dt) {
        Boss boss = gate.boss();
        if (boss == null || bossSkeleton == null) return;
        bossSkeleton.resetPose();
        bossPoser.pose(boss, dt);
        bossSkeleton.setPlacement(boss.x(), boss.y(), BossPoser.artFacing(boss.body()), bossPoser.squashX(), bossPoser.squashY());
        bossSkeleton.update();
    }

    private boolean bossVisible(Boss boss) {
        return boss != null && bossSkeleton != null && boss.isAlive() && !boss.body().submerged;
    }

    private void updateEffects(float dt, float realDt) {
        fireAccumulator += dt * 60;
        while (fireAccumulator >= 1) {
            fireAccumulator--;
            for (float x : backdrop.brazierXs()) particles.fire(x, arena.floorY() + 92);
        }
        particles.update(dt, arena.floorY());
        Boss boss = gate.boss();
        if (boss != null) surfaceBursts.track(boss.isAlive() && boss.body().submerged, boss.x(), arena.floorY());
        surfaceBursts.update(dt);
        arcs.update(dt);
        heroView.update(dt);
        lighting.update(dt);
        hud.update(realDt);
        ThothRecord.getInstance().addPlayTime(realDt);
        camera.update(realDt, hero.body().x, hero.body().y, hero.facing(), hero.body().vx, hero.body().vy);
        camera.apply(cam);
    }

    private void buildLights() {
        lights.clear();
        backdrop.addLights(lights, camera.x(), time, arena.floorY());
        heroView.addLights(lights, hero);
        SpellRenderer.addLights(lights, hero.projectiles());
        for (Enemy e : gate.enemies()) if (e.isAlive() && e.contactDamage() > 0) lights.add(e.x(), e.y() + 30, 190, 0.55f, 0.95f, 0.85f, 0.6f);
        Boss boss = gate.boss();
        if (bossVisible(boss)) {
            float tele = boss.currentAttack() == null ? 0 : boss.currentAttack().telegraph();
            bossSkeleton.anchor("eye", v);
            lights.add(v.x, v.y, 260, 0.4f, 1f, 0.9f, 0.8f + 0.5f * tele);
        }
        if (boss != null) boss.hazards().forEach(h -> lights.add(h.x(), h.y() + 40, 220, 0.4f, 1f, 0.92f, 0.75f));
        if (boss != null && boss.isAlive() && boss.body().submerged) lights.add(boss.x(), arena.floorY() + 20, 260, 0.4f, 1f, 0.92f, 0.6f);
        surfaceBursts.forEach(b -> lights.add(b.x(), b.y() + 80, 340, 0.4f, 1f, 0.92f, 1.2f * (1 - b.progress())));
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
        for (Enemy e : gate.enemies()) {
            if (e instanceof DummyEnemy d) DummyRenderer.draw(shapes, d);
            else if (!minionSprites.draws(e)) MinionRenderer.draw(shapes, e);
        }
        SpellRenderer.drawShapes(shapes, hero.projectiles(), time);
        particles.drawShards(shapes);
        heroView.drawRopes(shapes);
        shapes.end();

        batch.begin();
        particles.drawNormal(batch, soft);
        for (Enemy e : gate.enemies()) minionSprites.draw(batch, e);
        if (gate.boss() != null && bossSkeleton != null) {
            float dim = gate.boss().isAlive() ? 1 : 0.55f;
            batch.setColor(dim, dim, dim, 1);
            bossSkeleton.draw(batch);
        }
        batch.setColor(Color.WHITE);
        heroView.drawPuppet(batch);
        batch.end();

        drawWater();
    }

    /** Water goes over the boss and the prince's feet so a dive really vanishes under the surface. */
    private void drawWater() {
        Boss boss = gate.boss();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        boolean under = boss != null && boss.isAlive() && boss.body().submerged;
        float pull = under && boss.currentAttack() != null && boss.currentAttack().stance() == Stance.LURK ? 1 : 0.35f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (theme.water()) WaterStrip.draw(shapes, arena, time);
        if (boss != null && !waterFx.ready()) {
            if (under) WaterStrip.drawRipples(shapes, boss.x(), arena.floorY(), time, pull);
            boss.hazards().forEach(h -> WaterStrip.drawWave(shapes, h));
        }
        shapes.end();
        if (boss == null || !waterFx.ready()) return;
        batch.begin();
        if (under) waterFx.drawWhirl(batch, boss.x(), arena.floorY() + 20, time, pull);
        boss.hazards().forEach(h -> waterFx.drawWave(batch, h));
        surfaceBursts.forEach(b -> waterFx.drawBurst(batch, b));
        batch.end();
    }

    /** The ultimate's cinematic: the lit scene darkens under the glow pass, so only the prince's light cuts through. */
    private void drawAkhDim() {
        float dim = AkhAura.dim(hero);
        if (dim <= 0) return;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(screenProj);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.02f, 0.01f, 0.03f, dim);
        shapes.rect(0, 0, VW, VH);
        shapes.end();
    }

    private void drawGlow() {
        batch.setProjectionMatrix(cam.combined);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();
        heroView.drawGlow(batch, soft, hero, time);
        float[] braziers = backdrop.brazierXs();
        for (int k = 0; k < braziers.length; k++) {
            batch.setColor(1f, 0.5f, 0.18f, 0.22f + 0.05f * Noise.wave(time * 12 + k));
            batch.draw(soft, braziers[k] - 130, arena.floorY() + 90 - 130, 260, 260);
        }
        particles.drawAdditive(batch, soft, lights);
        drawBossGlow(0.85f + 0.1f * Noise.wave(time * 6));
        SpellRenderer.drawGlow(batch, soft, hero.projectiles(), time);
        batch.end();
        batch.setColor(Color.WHITE);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        shapes.setProjectionMatrix(cam.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        heroView.drawGlowShapes(shapes, hero, time);
        SpellRenderer.drawGlowShapes(shapes, hero.projectiles(), time);
        arcs.draw(shapes);
        particles.drawSparks(shapes);
        shapes.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Sobek's teal eye (brighter while he winds up) and a white hit flash over his puppet. Additive batch. */
    private void drawBossGlow(float flicker) {
        Boss boss = gate.boss();
        if (!bossVisible(boss)) return;
        float tele = boss.currentAttack() == null ? 0 : boss.currentAttack().telegraph();
        bossSkeleton.anchor("eye", v);
        float core = 22 + 26 * tele, halo = 90 + 70 * tele;
        batch.setColor(0.4f, 1f, 0.9f, 0.95f * flicker);
        batch.draw(soft, v.x - core / 2, v.y - core / 2, core, core);
        batch.setColor(0.3f, 0.95f, 0.85f, (0.25f + 0.35f * tele) * flicker);
        batch.draw(soft, v.x - halo / 2, v.y - halo / 2, halo, halo);
        if (boss.flash() > 0) {
            batch.setColor(1, 1, 1, Math.min(1, boss.flash() / 0.1f) * 0.7f);
            bossSkeleton.draw(batch);
        }
    }

    private void drawOverlay() {
        batch.setProjectionMatrix(screenProj);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(vignette, 0, 0, VW, VH);
        String title = "WRAPPED  ·  GATE OF " + factory.gateName();
        type.framed(batch, type.small, title, Glyph.SUN, VW / 2, VH - 16, 0.95f, 0.82f, 0.55f, 0.85f);
        type.small.setColor(0.8f, 0.75f, 0.65f, 0.7f);
        type.small.draw(batch,"A/D move   SPACE jump   J slash   S+J pogo   K dash   L bolt   I ult   F11 fullscreen    "
                + Gdx.graphics.getFramesPerSecond() + " fps", 20, 24);
        batch.end();

        shapes.setProjectionMatrix(screenProj);
        hud.draw(batch, shapes, hero, gate.boss(), ThothRecord.getInstance());
    }

    private void runAutoplayChecks() {
        for (String label : script.shots().due(prevScriptTime, scriptTime)) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.local("../shots/" + script.name() + "/" + label + ".png"), pm, 6, true);
            pm.dispose();
        }
        boolean done = scriptTime >= script.endTime() || (clearedAt >= 0 && scriptTime >= clearedAt + CLEARED_LINGER);
        if (!finished && done) {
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
        type.dispose();
        hud.dispose();
        rigAssets.dispose();
        lighting.dispose();
        soft.dispose();
        vignette.dispose();
        wall.dispose();
        heroView.dispose();
        minionSprites.dispose();
        waterFx.dispose();
    }
}
