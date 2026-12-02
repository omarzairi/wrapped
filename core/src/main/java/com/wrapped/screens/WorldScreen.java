package com.wrapped.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.GameConfig;
import com.wrapped.anim.RigAssets;
import com.wrapped.combat.CombatResolver;
import com.wrapped.audio.SoundBoard;
import com.wrapped.debug.AutoplayScript;
import com.wrapped.debug.DemoKeys;
import com.wrapped.debug.FrameCapture;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.debug.AutoplayStats;
import com.wrapped.debug.Autopilot;
import com.wrapped.debug.ScriptedInput;
import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossRoomCleared;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.fx.CameraRig;
import com.wrapped.fx.FeedbackFx;
import com.wrapped.fx.HitStop;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Lighting;
import com.wrapped.fx.ParticleSystem;
import com.wrapped.fx.SlashArcs;
import com.wrapped.fx.SlowMotion;
import com.wrapped.fx.SoftTextures;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.hero.stats.Relics;
import com.wrapped.input.InputLatch;
import com.wrapped.input.Controls;
import com.wrapped.input.KeyboardInput;
import com.wrapped.record.RunMemento;
import com.wrapped.record.SaveFile;
import com.wrapped.record.ThothRecord;
import com.wrapped.render.AkhAura;
import com.wrapped.render.DummyRenderer;
import com.wrapped.render.HeroView;
import com.wrapped.render.Hud;
import com.wrapped.render.MinionRenderer;
import com.wrapped.render.MinionSprites;
import com.wrapped.render.Typography;
import com.wrapped.ui.Ending;
import com.wrapped.ui.Menu;
import com.wrapped.WrappedGame;
import com.wrapped.render.PropRenderer;
import com.wrapped.render.RoomBackdrop;
import com.wrapped.render.SandstormFx;
import com.wrapped.render.ScalesRenderer;
import com.wrapped.render.ScalesSprites;
import com.wrapped.render.VoidSprites;
import com.wrapped.render.SpellRenderer;
import com.wrapped.render.TerrainRenderer;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.render.AnkhBurst;
import com.wrapped.render.BossView;
import com.wrapped.render.WaterFx;
import com.wrapped.render.WaterStrip;
import com.wrapped.world.Ambush;
import com.wrapped.world.BossFight;
import com.wrapped.world.CheckpointDef;
import com.wrapped.world.Arena;
import com.wrapped.world.Barque;
import com.wrapped.world.BreakableDef;
import com.wrapped.world.BreakableWall;
import com.wrapped.world.Platform;
import com.wrapped.world.PropDef;
import com.wrapped.world.RegionDef;
import com.wrapped.world.RoomCatalog;
import com.wrapped.world.RoomDef;
import com.wrapped.world.Solid;
import com.wrapped.world.WaterDef;
import com.wrapped.world.World;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Plays a region room by room: the {@link World} decides where the prince is, this screen simulates the room,
 * follows him with the camera and draws terrain, props, water, minions, spells and the fades between rooms.
 * The boss arenas still run on {@link ArenaScreen} until they join the world.
 */
public final class WorldScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT, RESPAWN_DELAY = 1.2f;
    /** The save file, next to the game's assets. */
    public static final String SAVE_FILE = "wrapped-save.json";
    private static final float SHRINE_HEIGHT = 230, OBELISK_HEIGHT = 170;
    /** The paler teal Sobek's creatures have always glowed with, beside the region's teal for what they throw. */
    private static final float[] NILE_CREATURE_GLOW = {0.55f, 0.95f, 0.85f};
    /** Where a region without its own temple fixtures borrows them from. */
    private static final String SHARED_ART = "world/sobek/";

    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, cam);
    private final Matrix4 screenProj = new Matrix4().setToOrtho2D(0, 0, VW, VH);
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final Typography type = new Typography();
    private final WrappedGame game;
    private final Menu pauseMenu = new Menu(List.of(new Menu.Item("resume", "RESUME", true, null),
            new Menu.Item("title", "RETURN TO TITLE", true, null)));
    private boolean paused;
    private String namedRoom;
    private final EventBus bus = new EventBus();
    private final RoomCatalog catalog;
    private final Hero hero;
    private final World world;
    private final CombatResolver combat = new CombatResolver(bus);
    private final RigAssets rigAssets = new RigAssets();
    private final HeroView heroView = new HeroView(rigAssets);
    private final ParticleSystem particles = new ParticleSystem(new RandomXS128(42));
    private final SlashArcs arcs = new SlashArcs();
    private final MinionSprites minionSprites = new MinionSprites();
    private final WaterFx waterFx = new WaterFx();
    private final BossView bossView = new BossView();
    private final HitStop hitStop = new HitStop();
    private final SlowMotion slowMotion = new SlowMotion();
    private final CameraRig camera = new CameraRig(VW, VH, VW);
    private final Lighting lighting = new Lighting((int) VW, (int) VH);
    private final LightField lights = new LightField();
    private final Texture soft = SoftTextures.softCircle(128), vignette = SoftTextures.vignette(256);
    private final Map<String, Texture> textures = new HashMap<>();
    private final TerrainRenderer terrain;
    private final ScalesSprites scalesArt;
    private final VoidSprites voidArt;
    private final AnkhBurst ankhBurst;
    private final Texture defaultBackdrop;
    /** The light the region's creatures, and what they throw, give off. */
    private final float[] creatureGlow, thrownGlow;
    private final Hud hud;
    private final KeyboardInput keyboard = new KeyboardInput();
    private final HeroInput input = new HeroInput();
    private final InputLatch inputLatch = new InputLatch();
    private final Vector2 v = new Vector2();

    /** The victory beat (his fall, the relic banner) before the sun rises over the ending. */
    private static final float ENDING_DELAY = 5f;
    private final AutoplayScript script;
    /** Seconds until the ending plays once Apep has fallen; 0 when it is not coming. */
    private float endingIn;
    /** A boss room a demo key asked for, entered once this frame is done. */
    private DemoKeys.Jump pendingJump;
    private final ScriptedInput scripted;
    private final AutoplayStats stats;
    private final Autopilot autopilot;
    private float time, scriptTime, prevScriptTime, respawnTimer, fireAccumulator;
    private int overviewIndex;
    private boolean finished;

    /** resume is a saved run to continue, or null to start fresh at (room, entry). */
    public WorldScreen(WrappedGame game, RoomCatalog catalog, ArenaFactory factory, String room, String entry, RunMemento resume,
                       String autoplayScriptOrNull) {
        this.game = game;
        this.catalog = catalog;
        hero = new Hero(bus, Arena.room(VW, VH, List.of(), List.of()), 0);
        hero.setRandom(new RandomXS128(77));
        world = new World(catalog, factory, hero, bus, new RandomXS128(1234));
        String art = "world/" + catalog.region().id() + "/";
        Texture stone = regionTexture("stone_wall.png");
        if (stone != null) stone.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        terrain = new TerrainRenderer(stone, regionTexture("ledge.png"));
        scalesArt = new ScalesSprites(this::regionTexture);
        voidArt = new VoidSprites(this::regionTexture);
        Texture regionBackdrop = texture(art + "bg_flooded_hall.png");
        defaultBackdrop = regionBackdrop != null ? regionBackdrop : texture(factory.theme().backdrop());
        hud = new Hud(type, null);
        minionSprites.clipTo(viewport);
        lighting.setAmbient(catalog.region().ambient());
        thrownGlow = catalog.region().glow();
        creatureGlow = Arrays.equals(thrownGlow, RegionDef.NILE_TEAL) ? NILE_CREATURE_GLOW : thrownGlow;

        ThothRecord.getInstance().listenTo(bus);
        hitStop.listenTo(bus);
        slowMotion.listenTo(bus);
        camera.listenTo(bus);
        heroView.listenTo(bus);
        hud.listenTo(bus);
        new FeedbackFx(particles, arcs, heroView.skeleton()).listenTo(bus);
        ankhBurst = new AnkhBurst(bus);
        bus.subscribe(SlashStruck.class, e -> {
            heroView.skeleton().anchor("shoulder", v);
            lighting.flash(v.x + 70 * e.facing(), v.y, 0.7f);
        });
        bus.subscribe(EnemyHit.class, e -> lighting.flash(e.x(), e.y() + 20, 1f));
        bus.subscribe(AkhAwakened.class, e -> lighting.flash(e.x(), e.y() + 100, 1f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> lighting.flash(e.x(), e.y(), 1f));
        bus.subscribe(RoomEntered.class, e -> onRoomEntered());
        new SoundBoard(game.audio(), new RandomXS128(9)).listenTo(bus);
        bus.subscribe(BossRoomCleared.class, e -> {
            if (Ending.FINAL_ROOM.equals(e.room())) endingIn = ENDING_DELAY;
        });

        if (autoplayScriptOrNull != null) {
            script = AutoplayScripts.byName(autoplayScriptOrNull);
            scripted = new ScriptedInput(script.steps());
            stats = new AutoplayStats();
            stats.listenTo(bus);
            script.shots().listenTo(bus);
            autopilot = script.autopilot() ? new Autopilot() : null;
            ThothRecord.getInstance().setDemoInvincible(script.invincible());
        } else {
            script = null;
            scripted = null;
            stats = null;
            autopilot = null;
        }
        if (script == null && System.getProperty("wrapped.room") == null) {
            SaveFile save = new SaveFile(Gdx.files.local(SAVE_FILE).file().toPath());
            world.setSaver(save::write);
        }
        if (resume != null) world.resume(resume);
        else {
            world.start(room, entry);
            hero.setStats(Relics.wrapAll(hero.stats(), ThothRecord.getInstance().relics()));
        }
    }

    /** Loads (once) an optional texture; null when the file does not exist, so missing art falls back to stand-ins. */
    /**
     * A piece of this region's art (a path under its folder), or the same piece of the Sobek temple's when the region
     * has none of its own: shrines, doors, cracked walls, checkpoint obelisks and common props are shared temple work.
     */
    private Texture regionTexture(String name) {
        Texture own = texture("world/" + catalog.region().id() + "/" + name);
        return own != null ? own : texture(SHARED_ART + name);
    }

    private Texture texture(String path) {
        if (path == null) return null;
        if (!textures.containsKey(path)) {
            FileHandle file = Gdx.files.internal(path);
            Texture t = file.exists() ? new Texture(file, true) : null;
            if (t != null) t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            textures.put(path, t);
        }
        return textures.get(path);
    }

    private RoomDef room() {
        return world.stage().def();
    }

    private void onRoomEntered() {
        RoomDef def = room();
        hitStop.clear();
        slowMotion.clear();
        camera.setWorld(def.width(), def.height());
        camera.snapTo(hero.body().x, hero.body().y);
        particles.clear();
        particles.seedMotes((int) (def.width() * def.height() / 30000), 0, def.width(), 0, def.height());
        heroView.resetTrails();
        if (def.name() != null && !def.id().equals(namedRoom)) hud.areaCard(def.name());
        namedRoom = def.id();
    }

    @Override
    public void render(float delta) {
        if (script == null && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) paused = !paused;
        if (!paused) simulate(delta);
        BossFight fight = world.stage().bossFight();
        game.music().inRoom(catalog.region().id(), fight != null && fight.boss().isAlive());
        if (pendingJump != null) {
            game.jumpTo(pendingJump.region(), pendingJump.room());
            return;
        }
        if (script == null && !paused && endingIn > 0 && (endingIn -= delta) <= 0) {
            game.showEnding();
            return;
        }
        boolean overview = script != null && script.overview();
        lighting.render(cam, lights, soft, batch);
        viewport.apply();
        drawScene();
        if (!overview) {
            lighting.apply(batch, screenProj);
            drawAkhDim();
            drawGlow();
            drawOverlay();
            drawFade();
        }
        if (paused) drawPause();
        if (script != null) runAutoplayChecks(overview);
    }

    /**
     * The pause menu over the frozen room: RESUME, or RETURN TO TITLE (the run is saved first, so nothing the
     * prince earned is lost).
     */
    private void drawPause() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) pauseMenu.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) pauseMenu.move(1);
        boolean press = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.J);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.setProjectionMatrix(screenProj);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.01f, 0.01f, 0.02f, 0.72f);
        shapes.rect(0, 0, VW, VH);
        shapes.end();
        batch.setProjectionMatrix(screenProj);
        batch.begin();
        type.framed(batch, type.banner, "PAUSED", Typography.Glyph.ANKH, VW / 2, VH * 0.66f, 0.98f, 0.82f, 0.45f, 1);
        for (int i = 0; i < pauseMenu.items().size(); i++) {
            boolean on = i == pauseMenu.selected();
            type.centered(batch, type.heading, pauseMenu.items().get(i).label(), VW / 2, VH * 0.48f - i * 56,
                    on ? 0.98f : 0.75f, on ? 0.84f : 0.7f, on ? 0.5f : 0.62f, 1);
        }
        batch.end();
        if (!press) return;
        String chosen = pauseMenu.press();
        if ("resume".equals(chosen)) paused = false;
        else if ("title".equals(chosen)) {
            world.saveNow();
            game.showTitle();
        }
    }

    private void simulate(float delta) {
        float realDt = script != null ? 1 / 60f : Math.min(delta, GameConfig.MAX_FRAME_DT);
        time += realDt;
        world.update(realDt);
        float dt = world.frozen() ? 0 : slowMotion.filter(realDt, hitStop.filter(realDt));
        readInput(realDt);

        HeroInput frame = inputLatch.next(input, dt > 0);
        if (frame.interactPressed) world.tryRest();
        hero.update(frame, dt);
        world.stage().update(dt, hero);
        List<Enemy> enemies = world.stage().enemies();
        for (Enemy e : enemies) e.update(dt);
        hero.projectiles().update(dt, enemies);
        combat.resolve(hero, enemies);
        bossView.update(world.stage().bossFight(), dt);
        if (hero.isDead()) {
            respawnTimer += realDt;
            if (respawnTimer >= RESPAWN_DELAY) {
                respawnTimer = 0;
                world.respawnHero();
            }
        }

        heroView.pose(hero, dt);
        updateEffects(dt, realDt);
        buildLights();
    }

    /** A presenter's hotkey: invincibility, a full sun meter, full health, or a jump into a god's room. */
    private void demo(int key) {
        ThothRecord record = ThothRecord.getInstance();
        switch (DemoKeys.action(key)) {
            case INVINCIBLE -> record.setDemoInvincible(!record.isDemoInvincible());
            case FILL_SUN -> hero.sun().fill();
            case HEAL -> hero.heal(hero.stats().maxHealth());
            case JUMP -> pendingJump = DemoKeys.jump(key);
        }
    }

    private void readInput(float realDt) {
        if (script != null) {
            prevScriptTime = scriptTime;
            scriptTime += realDt;
            if (autopilot != null) autopilot.drive(hero, world.stage().enemies(), realDt, input);
            else scripted.sample(prevScriptTime, scriptTime, input);
            return;
        }
        keyboard.read(input);
        for (int key : DemoKeys.keys()) if (Gdx.input.isKeyJustPressed(key)) demo(key);
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) game.audio().setMuted(!game.audio().muted());
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode((int) VW, (int) VH);
            else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }
    }

    private void updateEffects(float dt, float realDt) {
        fireAccumulator += dt * 60;
        while (fireAccumulator >= 1) {
            fireAccumulator--;
            for (PropDef p : room().props()) if (PropRenderer.burns(p)) particles.fire(p.x(), PropRenderer.fireY(p));
        }
        particles.update(dt, hero.arena().groundBelow(hero.body().x, hero.body().y + 1));
        ankhBurst.update(dt);
        arcs.update(dt);
        heroView.update(dt);
        lighting.update(dt);
        hud.update(realDt);
        ThothRecord.getInstance().addPlayTime(realDt);
        camera.update(realDt, hero.body().x, hero.body().y, hero.facing(), hero.body().vx, hero.body().vy);
        camera.apply(cam);
        if (script != null && script.overview()) {
            RoomDef def = room();
            cam.zoom = Math.max(def.width() / VW, def.height() / VH);
            cam.position.set(def.width() / 2, def.height() / 2, 0);
            cam.update();
        }
    }

    private void buildLights() {
        lights.clear();
        heroView.addLights(lights, hero);
        SpellRenderer.addLights(lights, hero.projectiles());
        for (Enemy e : world.stage().enemies()) {
            if (e instanceof Boss) continue;
            if (e.isTangible() && e.contactDamage() > 0) lights.add(e.x(), e.y() + 30, 190, creatureGlow[0], creatureGlow[1], creatureGlow[2], 0.6f);
            if (e.hazards() != null) e.hazards().forEach(h -> lights.add(h.x(), h.y() + h.height() / 2, 150, thrownGlow[0], thrownGlow[1], thrownGlow[2], 0.7f));
        }
        bossView.addLights(lights);
        for (Barque b : world.stage().barques()) {
            Platform deck = b.platform();
            lights.add((deck.left() + deck.right()) / 2, deck.top() + 40, 300, 1f, 0.8f, 0.45f, 0.8f);
        }
        for (CheckpointDef c : room().checkpoints()) {
            boolean lit = ThothRecord.getInstance().isDone(room().id() + "#" + c.entry());
            lights.add(c.x(), c.y() + 120, lit ? 260 : 120, 0.4f, 1f, 0.92f, lit ? 0.9f : 0.25f);
        }
        List<PropDef> props = room().props();
        for (int i = 0; i < props.size(); i++) if (PropRenderer.burns(props.get(i))) PropRenderer.addLight(lights, props.get(i), time, i);
        lighting.contribute(lights);
    }

    private void drawScene() {
        ScreenUtils.clear(0.02f, 0.015f, 0.03f, 1);
        RoomDef def = room();
        Arena arena = world.stage().arena();
        float viewW = VW * cam.zoom, viewH = VH * cam.zoom;
        float left = cam.position.x - viewW / 2, bottom = cam.position.y - viewH / 2;
        Texture backdrop = def.backdrop() != null ? texture(def.backdrop()) : defaultBackdrop;

        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        if (backdrop != null) RoomBackdrop.draw(batch, backdrop, cam.position.x, cam.position.y, def.width(), def.height());
        terrain.drawBatch(batch, arena, left, bottom, viewW, viewH);
        scalesArt.draw(batch, world.stage().scales(), arena);
        voidArt.drawLedges(batch, arena);
        voidArt.drawBarques(batch, world.stage().barques(), time);
        drawFixtures(def);
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(cam.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        terrain.drawShapes(shapes, arena, left, bottom, viewW, viewH);
        if (!scalesArt.ready()) ScalesRenderer.draw(shapes, world.stage().scales(), arena);
        voidArt.drawBarqueShapes(shapes, world.stage().barques());
        for (PropDef p : def.props()) PropRenderer.draw(shapes, p);
        for (Enemy e : world.stage().enemies()) {
            if (e instanceof DummyEnemy d) DummyRenderer.draw(shapes, d);
            else if (!minionSprites.draws(e)) MinionRenderer.draw(shapes, e);
        }
        SpellRenderer.drawShapes(shapes, hero.projectiles(), time);
        particles.drawShards(shapes);
        heroView.drawRopes(shapes);
        shapes.end();

        batch.begin();
        particles.drawNormal(batch, soft);
        for (Enemy e : world.stage().enemies()) minionSprites.draw(batch, e);
        bossView.draw(batch, viewport);
        batch.setColor(Color.WHITE);
        heroView.drawPuppet(batch);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (WaterDef w : def.water()) WaterStrip.drawSegment(shapes, w.x(), w.surfaceY(), w.width(), time);
        if (!waterFx.ready()) drawThrown(h -> WaterStrip.drawBolt(shapes, h));
        shapes.end();
        if (!waterFx.ready()) return;
        batch.begin();
        drawThrown(h -> waterFx.drawBolt(batch, h));
        bossView.drawWater(batch, waterFx, time);
        batch.end();
    }

    /** What the room's minions have thrown, drawn over the water (the boss's own is drawn by the boss view). */
    private void drawThrown(Consumer<Hazard> draw) {
        for (Enemy e : world.stage().enemies()) {
            if (!(e instanceof Boss) && e.hazards() != null && !minionSprites.drawsThrown(e)) e.hazards().forEach(draw);
        }
    }

    /**
     * The shrine, cracked secret walls and shut ambush doors, drawn from the region's art over the stone those
     * solids already get from the terrain pass (so a region without this art still shows them as stone).
     */
    private void drawFixtures(RoomDef def) {
        Texture shrine = regionTexture("shrine.png"), wall = regionTexture("cracked_wall.png"), door = regionTexture("door.png");
        for (PropDef p : def.props()) PropRenderer.drawDecor(batch, this::regionTexture, "props/", p);
        if (shrine != null && def.shrine() != null) {
            float h = SHRINE_HEIGHT, w = h * shrine.getWidth() / shrine.getHeight();
            batch.draw(shrine, def.shrine().x() - w / 2, def.shrine().y(), w, h);
        }
        for (Enemy e : world.stage().enemies()) {
            if (wall == null || !(e instanceof BreakableWall b) || !b.isAlive()) continue;
            BreakableDef r = b.def();
            float hit = b.flash() > 0 ? 1.6f : 1;
            batch.setColor(hit, hit * (1 - 0.25f * b.damage()), hit * (1 - 0.25f * b.damage()), 1);
            batch.draw(wall, r.x() - 24, r.y(), r.width() + 48, r.height());
        }
        batch.setColor(Color.WHITE);
        Ambush ambush = world.stage().ambush();
        if (door != null && ambush != null && ambush.fighting()) {
            for (Solid d : ambush.def().doors()) batch.draw(door, d.x() - 12, d.y(), d.width() + 24, d.height());
        }
        Texture obelisk = regionTexture("props/obelisk.png");
        for (CheckpointDef c : def.checkpoints()) {
            if (obelisk == null) break;
            boolean lit = ThothRecord.getInstance().isDone(def.id() + "#" + c.entry());
            float h = OBELISK_HEIGHT, w = h * obelisk.getWidth() / obelisk.getHeight(), glow = lit ? 0.85f + 0.15f * MathUtils.sin(time * 2.5f) : 0.45f;
            batch.setColor(lit ? glow : 0.5f, lit ? 1f : 0.5f, lit ? 0.95f : 0.55f, 1);
            batch.draw(obelisk, c.x() - w / 2, c.y(), w, h);
        }
        batch.setColor(Color.WHITE);
        BossFight fight = world.stage().bossFight();
        if (door != null && fight != null && !fight.over()) {
            for (Solid d : def.boss().doors()) batch.draw(door, d.x() - 12, d.y(), d.width() + 24, d.height());
        }
    }

    private void drawAkhDim() {
        float dim = AkhAura.dim(hero);
        if (dim > 0) screenRect(0.02f, 0.01f, 0.03f, dim);
    }

    /** The fade between rooms, over everything but the HUD's text. */
    private void drawFade() {
        float fade = world.fade();
        if (fade > 0) screenRect(0, 0, 0, fade);
    }

    private void screenRect(float r, float g, float b, float a) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(screenProj);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(r, g, b, a);
        shapes.rect(0, 0, VW, VH);
        shapes.end();
    }

    private void drawGlow() {
        if (!room().wind().isEmpty()) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.setProjectionMatrix(cam.combined);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            SandstormFx.draw(shapes, room().wind(), time);
            shapes.end();
        }
        batch.setProjectionMatrix(cam.combined);
        batch.begin();
        bossView.drawStorm(batch, time);
        ankhBurst.draw(batch, hero.body().x, hero.body().y);
        batch.end();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();
        heroView.drawGlow(batch, soft, hero, time);
        bossView.drawGlow(batch, soft, time);
        particles.drawAdditive(batch, soft, lights);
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

    private void drawOverlay() {
        batch.setProjectionMatrix(screenProj);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(vignette, 0, 0, VW, VH);
        type.small.setColor(0.8f, 0.75f, 0.65f, 0.7f);
        type.small.draw(batch, Controls.hint() + "   M SOUND   F11 FULLSCREEN    "
                + Gdx.graphics.getFramesPerSecond() + " fps", 20, 24);
        if (script == null && ThothRecord.getInstance().isDemoInvincible()) {
            type.small.setColor(1f, 0.82f, 0.4f, 0.95f);
            type.small.draw(batch, DemoKeys.hint(), 20, 52);
        }
        batch.end();
        shapes.setProjectionMatrix(screenProj);
        hud.draw(batch, shapes, hero, bossView.liveBoss(), ThothRecord.getInstance());
    }

    private void runAutoplayChecks(boolean overview) {
        if (overview) {
            capture("../shots/rooms/" + room().id().replace('/', '_') + ".png");
            List<String> rooms = catalog.region().rooms();
            if (++overviewIndex < rooms.size()) {
                world.start(rooms.get(overviewIndex), catalog.room(rooms.get(overviewIndex)).firstEntry());
                return;
            }
            finish();
            return;
        }
        for (String label : script.shots().due(prevScriptTime, scriptTime)) {
            capture("../shots/" + script.name() + "/" + label + ".png");
        }
        if (!finished && scriptTime >= script.endTime()) finish();
    }

    private void capture(String path) {
        FrameCapture.save(path);
    }

    private void finish() {
        if (finished) return;
        finished = true;
        System.out.println("AUTOPLAY " + script.name() + " " + stats.summary() + " room=" + room().id());
        Gdx.app.exit();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    @Override
    public void dispose() {
        ThothRecord.getInstance().setDemoInvincible(false);
        batch.dispose();
        shapes.dispose();
        type.dispose();
        hud.dispose();
        rigAssets.dispose();
        lighting.dispose();
        soft.dispose();
        vignette.dispose();
        heroView.dispose();
        minionSprites.dispose();
        bossView.dispose();
        ankhBurst.dispose();
        waterFx.dispose();
        for (Texture t : textures.values()) if (t != null) t.dispose();
    }
}
