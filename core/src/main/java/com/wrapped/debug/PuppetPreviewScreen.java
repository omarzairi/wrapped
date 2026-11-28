package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.anim.AmmitPoser;
import com.wrapped.anim.AnubisPoser;
import com.wrapped.anim.ApepPoser;
import com.wrapped.anim.BossAnimator;
import com.wrapped.anim.PriestPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.ScorpionPoser;
import com.wrapped.anim.SethPoser;
import com.wrapped.anim.Skeleton;
import com.wrapped.boss.Boss;
import com.wrapped.events.EventBus;
import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.render.MinionSprites;
import com.wrapped.render.SerpentRenderer;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A close-up sheet of the minion puppets, both facings and several moments of their animation, with their
 * hitboxes or water lines outlined, and a filmstrip of one Drowned Priest attack: {@code -Ppreview=minions} saves one
 * page each to {@code shots/preview/} and quits. It is how the pieces' joints are checked by eye.
 */
public final class PuppetPreviewScreen extends ScreenAdapter {
    private static final float VW = 640, VH = 360;
    private static final String[] PAGES = {"scarabs", "hatchlings", "lurkers", "desert", "judgment", "void", "seth", "seth-storm", "anubis", "anubis-casts", "anubis-calls", "ammit", "ammit-roar", "apep", "apep-calls", "scorpion", "scorpion-rush", "priest"};
    private static final int FIRST_BOSS_PAGE = 6;

    /** Three moments of a god-boss: each the named attack (empty: just standing) caught the given seconds after it starts. */
    private record Strip(String type, String[] attacks, float[] moments) {
    }

    /** Seth at rest, his sweep raised and struck, the storm called and cast, splitting into shades; Anubis likewise. */
    private static final Strip[] STRIPS = {
            new Strip("seth", new String[]{"", "scepter_sweep", "scepter_sweep"}, new float[]{0.5f, 0.45f, 0.7f}),
            new Strip("seth", new String[]{"lightning_columns", "lightning_columns", "chaos_clones"}, new float[]{0.6f, 1.0f, 0.6f}),
            new Strip("anubis", new String[]{"", "shadow_step", "shadow_step"}, new float[]{0.5f, 0.3f, 0.98f}),
            new Strip("anubis", new String[]{"soul_lance", "soul_lance", "soul_rain"}, new float[]{0.5f, 0.68f, 0.9f}),
            new Strip("anubis", new String[]{"summon_ushabti", "summon_ushabti", "soul_rain"}, new float[]{0.6f, 0.75f, 1.15f}),
            new Strip("ammit", new String[]{"", "lunge_bite", "lunge_bite"}, new float[]{0.5f, 0.45f, 0.68f}),
            new Strip("ammit", new String[]{"tail_sweep", "devour_roar", "devour_roar"}, new float[]{0.4f, 0.6f, 0.82f}),
            new Strip("apep", new String[]{"", "venom_spit", "venom_spit"}, new float[]{0.5f, 0.6f, 0.85f}),
            new Strip("apep", new String[]{"void_tendrils", "eclipse_orbs", "coil_shift"}, new float[]{0.8f, 0.9f, 0.5f}),
            new Strip("scorpion", new String[]{"", "tail_strike", "tail_strike"}, new float[]{0.5f, 0.6f, 0.9f}),
            new Strip("scorpion", new String[]{"lunge_bite", "lunge_bite", "venom_spit"}, new float[]{0.4f, 0.65f, 0.8f})};
    /** Attacks only a god's second phase uses, so the preview wounds him to half first. */
    private static final List<String> SECOND_PHASE = List.of("chaos_clones", "soul_rain", "summon_ushabti", "devour_roar", "venom_spit", "eclipse_orbs");
    private static final float DT = 1 / 60f, PRIEST_FLOOR = 40;
    /** Which priest attack the priest page films ({@code -Ppreview=priest:water_volley}), and at how many seconds after it starts. */
    private static final String PRIEST_STRIP = System.getProperty("wrapped.preview", "").startsWith("priest:")
            ? System.getProperty("wrapped.preview").substring("priest:".length()).replace("rest", "") : "staff_sweep";
    private static final float[] PRIEST_MOMENTS = {0.15f, 0.4f, 0.6f, 0.7f, 0.95f};
    private final RigAssets rigs = new RigAssets();
    private Skeleton[] priests;
    private final Skeleton[][] strips = new Skeleton[STRIPS.length][];
    private final Map<Skeleton, ApepPoser> serpents = new HashMap<>();
    private SerpentRenderer serpent;
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final MinionSprites sprites = new MinionSprites();
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private int page, frames;

    public PuppetPreviewScreen() {
        camera.setToOrtho(false, VW, VH);
        sprites.clipTo(viewport);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.17f, 0.16f, 0.21f, 1);
        boolean beast = page >= FIRST_BOSS_PAGE && page - FIRST_BOSS_PAGE < STRIPS.length && wide(STRIPS[page - FIRST_BOSS_PAGE].type());
        camera.zoom = beast ? 2.05f : 1;
        camera.position.set(beast ? 655 : VW / 2, beast ? 300 : VH / 2, 0);
        camera.update();
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.4f, 0.9f, 0.6f, 1);
        batch.begin();
        switch (page) {
            case 0 -> scarabs();
            case 1 -> hatchlings();
            case 2 -> lurkers();
            case 3 -> desert();
            case 4 -> judgment();
            case 5 -> voidMinions();
            default -> {
                if (page - FIRST_BOSS_PAGE < STRIPS.length) strip(page - FIRST_BOSS_PAGE);
                else priests();
            }
        }
        batch.end();
        shapes.end();
        if (++frames < 3) return;
        frames = 0;
        capture("../shots/preview/" + PAGES[page] + ".png");
        if (++page >= PAGES.length) Gdx.app.exit();
    }

    private void scarabs() {
        float period = 2 * (float) Math.PI / 38;
        for (int i = 0; i < 4; i++) {
            float x = 90 + i * 155, t = period * i / 4;
            sprites.drawScarab(batch, x, 250, t, false);
            sprites.drawScarab(batch, x, 90, t, true);
            shapes.circle(x, 250, 14);
            shapes.circle(x, 90, 14);
        }
    }

    private void hatchlings() {
        float[] times = {0, 0.1f, 0.3f};
        boolean[] air = {false, false, true};
        for (int i = 0; i < 3; i++) {
            float x = 120 + i * 205;
            sprites.drawHatchling(batch, x, 200, times[i], false, air[i]);
            sprites.drawHatchling(batch, x, 30, times[i], true, air[i]);
            shapes.rect(x - 32, 200, 64, 40);
            shapes.rect(x - 32, 30, 64, 40);
        }
    }

    private void lurkers() {
        float[] rise = {0.5f, 1, 1};
        float[] spit = {0, 0, 1};
        for (int i = 0; i < 3; i++) {
            float x = 130 + i * 200;
            sprites.drawLurker(batch, x, 210, i * 0.7f, false, rise[i], spit[i]);
            sprites.drawLurker(batch, x, 40, i * 0.7f, true, rise[i], spit[i]);
            shapes.line(x - 75, 210, x + 75, 210);
            shapes.line(x - 75, 40, x + 75, 40);
            shapes.rect(x - 30, 210, 60, 110 * rise[i]);
            shapes.rect(x - 30, 40, 60, 110 * rise[i]);
        }
    }

    /** Seth's minions: a jackal running, crouched and in the rising and falling halves of a pounce; a wraith whole, winding up, fading. */
    private void desert() {
        boolean[] running = {true, false, false, false};
        float[] crouch = {0, 1, 0, 0}, vy = {0, 0, 500, -500};
        boolean[] air = {false, false, true, true};
        for (int i = 0; i < 4; i++) {
            float x = 85 + i * 157;
            sprites.drawJackal(batch, x, 215, i * 0.13f, i % 2 == 1, running[i], crouch[i], air[i], vy[i]);
            shapes.rect(x - 60, 215, 120, 95);
        }
        float[] opacity = {1, 1, 0.5f}, casting = {0, 1, 0};
        for (int i = 0; i < 3; i++) {
            float x = 110 + i * 210;
            batch.setColor(1, 1, 1, opacity[i]);
            sprites.drawWraith(batch, x, 30, i * 0.5f, i == 1, opacity[i], casting[i]);
            batch.setColor(1, 1, 1, 1);
            shapes.rect(x - 40, 30, 80, 130);
        }
    }

    /** Anubis's minions: ghost souls at three moments (one facing left); an ushabti standing, marching, and at full jab. */
    private void judgment() {
        for (int i = 0; i < 3; i++) {
            float x = 110 + i * 210;
            batch.setColor(1, 1, 1, 0.85f);
            sprites.drawSoul(batch, x, 270, i * 0.6f, i == 2);
            batch.setColor(1, 1, 1, 1);
            shapes.circle(x, 270, 18);
        }
        float[] jab = {0, 0, 1};
        boolean[] marching = {false, true, false};
        for (int i = 0; i < 3; i++) {
            float x = 110 + i * 210;
            sprites.drawUshabti(batch, x, PRIEST_FLOOR, i * 0.13f, false, marching[i], jab[i]);
            shapes.rect(x - 35, PRIEST_FLOOR, 70 + 70 * jab[i], 130);
        }
    }

    /** The void minions: a chaos serpent coiled, rearing and spitting (one facing left); a Ba hovering, diving and climbing. */
    private void voidMinions() {
        float[] rear = {0, 1, 1}, spit = {0, 0, 1};
        for (int i = 0; i < 3; i++) {
            float x = 110 + i * 210;
            sprites.drawSerpent(batch, x, PRIEST_FLOOR, i * 0.4f, i == 2, rear[i], spit[i]);
            shapes.rect(x - 40, PRIEST_FLOOR, 80, 46 + 78 * rear[i]);
        }
        float[] swoop = {-1, 0.25f, 0.75f};
        for (int i = 0; i < 3; i++) {
            float x = 110 + i * 210;
            sprites.drawBa(batch, x, 250, i * 0.37f, i == 2, swoop[i]);
            shapes.rect(x - 40, 250 - 32, 80, 64);
        }
    }

    /** One page of a god's moments (see {@link #STRIPS}), with his hitbox outlined. */
    private void strip(int index) {
        Strip strip = STRIPS[index];
        if (strips[index] == null) {
            strips[index] = new Skeleton[3];
            for (int i = 0; i < 3; i++) strips[index][i] = posedGod(strip.type(), slot(strip, i), strip.attacks()[i], strip.moments()[i]);
        }
        for (int i = 0; i < 3; i++) {
            Skeleton s = strips[index][i];
            ApepPoser apep = serpents.get(s);
            if (apep != null) {
                if (serpent == null) serpent = new SerpentRenderer("boss/apep/body_medium.png");
                serpent.draw(batch, apep.coil(), slot(strip, i), PRIEST_FLOOR, 1, 46, 46);
                serpent.draw(batch, apep.neck(), slot(strip, i), PRIEST_FLOOR, 1, 70, 52);
            }
            s.draw(batch);
        }
        shapes.line(0, PRIEST_FLOOR, VW, PRIEST_FLOOR);
        boolean beast = wide(strip.type());
        for (int i = 0; i < 3; i++) shapes.rect(slot(strip, i) - (beast ? 120 : 75), PRIEST_FLOOR, beast ? 240 : 150, beast ? 170 : 270);
    }

    /** Where the i-th moment of a strip stands: Ammit is twice as long as a god, so her page is zoomed out and spaced wider. */
    private static float slot(Strip strip, int i) {
        return wide(strip.type()) ? 260 + i * 430 : 110 + i * 210;
    }

    /** Ammit, Apep and the scorpion are about twice as long as a god, so their pages are zoomed out. */
    private static boolean wide(String type) {
        return "ammit".equals(type) || "apep".equals(type) || "scorpion".equals(type);
    }

    /** A god facing right, run until he starts the named attack (none: just standing) and then for the given seconds. */
    private Skeleton posedGod(String type, float x, String attack, float seconds) {
        Arena room = Arena.room(VW * 4, VH, List.of(new Solid(0, 0, VW * 4, PRIEST_FLOOR)), List.of());
        ArenaFactory factory = "seth".equals(type) ? new SethArenaFactory()
                : "apep".equals(type) || "scorpion".equals(type) ? new ApepArenaFactory() : new AnubisArenaFactory();
        Boss god = factory.createRoomBoss(type, new EventBus(), new RandomXS128(3), room, x, PRIEST_FLOOR);
        if (SECOND_PHASE.contains(attack)) god.takeHit(god.maxHp() / 2, 1);
        Skeleton skeleton = rigs.loadSkeleton(Gdx.files.internal("boss/" + type + ".rig.json"));
        BossAnimator poser = switch (type) {
            case "seth" -> new SethPoser(skeleton);
            case "ammit" -> new AmmitPoser(skeleton);
            case "apep" -> new ApepPoser(skeleton);
            case "scorpion" -> new ScorpionPoser(skeleton);
            default -> new AnubisPoser(skeleton);
        };
        poser.reset(god);
        float left = attack.isEmpty() ? seconds : -1;
        for (int i = 0; i < 60 * 60 && (left < 0 || left > 0); i++) {
            god.track(x + 200, PRIEST_FLOOR);
            god.update(DT);
            god.body().x = x;
            poser.pose(god, DT);
            if (left > 0) left = Math.max(0, left - DT);
            else if (god.currentAttack() != null && god.currentAttack().name().equals(attack)) left = Math.max(DT, seconds);
        }
        skeleton.resetPose();
        poser.pose(god, 0);
        skeleton.setPlacement(x, PRIEST_FLOOR, poser.facing(god.body()), poser.squashX(), 1);
        skeleton.update();
        if (poser instanceof ApepPoser apep) serpents.put(skeleton, apep);
        return skeleton;
    }

    /** A filmstrip of one priest attack: the same attack caught at moments after it starts (see {@link #PRIEST_STRIP}). */
    private void priests() {
        if (priests == null) {
            priests = new Skeleton[PRIEST_MOMENTS.length];
            for (int i = 0; i < PRIEST_MOMENTS.length; i++) priests[i] = posedPriest(70 + i * 125, PRIEST_STRIP, PRIEST_MOMENTS[i]);
        }
        for (Skeleton s : priests) s.draw(batch);
        shapes.line(0, PRIEST_FLOOR, VW, PRIEST_FLOOR);
    }

    /** A priest run until the named attack starts (or, for null, left standing), then on for the given seconds. */
    private Skeleton posedPriest(float x, String attack, float seconds) {
        Arena room = Arena.room(VW, VH, List.of(new Solid(0, 0, VW, PRIEST_FLOOR)), List.of());
        Boss priest = new SobekArenaFactory().createMiniBoss(new EventBus(), new RandomXS128(3), room, x, PRIEST_FLOOR);
        if ("summon_hatchlings".equals(attack)) priest.takeHit(priest.maxHp() / 2, 1);
        Skeleton skeleton = rigs.loadSkeleton(Gdx.files.internal("boss/priest.rig.json"));
        PriestPoser poser = new PriestPoser(skeleton);
        poser.reset(priest);
        if (attack != null && attack.isEmpty()) attack = null;
        float left = attack == null ? seconds : -1;
        for (int i = 0; i < 60 * 30 && (left < 0 || left > 0); i++) {
            priest.track(x + 200, PRIEST_FLOOR);
            priest.update(DT);
            poser.pose(priest, DT);
            if (left > 0) left = Math.max(0, left - DT);
            else if (priest.currentAttack() != null && priest.currentAttack().name().equals(attack)) left = Math.max(DT, seconds);
        }
        skeleton.resetPose();
        poser.pose(priest, 0);
        skeleton.setPlacement(priest.x(), priest.y(), poser.facing(priest.body()), 1, 1);
        skeleton.update();
        return skeleton;
    }

    private static void capture(String path) {
        FrameCapture.save(path);
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        sprites.dispose();
        rigs.dispose();
    }
}
