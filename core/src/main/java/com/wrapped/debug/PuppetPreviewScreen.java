package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.anim.PriestPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.SethPoser;
import com.wrapped.anim.Skeleton;
import com.wrapped.boss.Boss;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.render.MinionSprites;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;

import java.util.List;

/**
 * A close-up sheet of the minion puppets, both facings and several moments of their animation, with their
 * hitboxes or water lines outlined, and a filmstrip of one Drowned Priest attack: {@code -Ppreview=minions} saves one
 * page each to {@code shots/preview/} and quits. It is how the pieces' joints are checked by eye.
 */
public final class PuppetPreviewScreen extends ScreenAdapter {
    private static final float VW = 640, VH = 360;
    private static final String[] PAGES = {"scarabs", "hatchlings", "lurkers", "desert", "seth", "seth-storm", "priest"};
    /** Seth caught in six moments: at rest, the sweep raised and struck, the storm called and cast, and splitting into shades. */
    private static final String[][] SETH_ATTACKS = {{"", "scepter_sweep", "scepter_sweep"}, {"lightning_columns", "lightning_columns", "chaos_clones"}};
    private static final float[][] SETH_MOMENTS = {{0.5f, 0.45f, 0.7f}, {0.6f, 1.0f, 0.6f}};
    private static final float DT = 1 / 60f, PRIEST_FLOOR = 40;
    /** Which priest attack the priest page films ({@code -Ppreview=priest:water_volley}), and at how many seconds after it starts. */
    private static final String PRIEST_STRIP = System.getProperty("wrapped.preview", "").startsWith("priest:")
            ? System.getProperty("wrapped.preview").substring("priest:".length()).replace("rest", "") : "staff_sweep";
    private static final float[] PRIEST_MOMENTS = {0.15f, 0.4f, 0.6f, 0.7f, 0.95f};
    private final RigAssets rigs = new RigAssets();
    private Skeleton[] priests;
    private final Skeleton[][] seths = new Skeleton[2][];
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
            case 4, 5 -> seths(page - 4);
            default -> priests();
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

    /** One page of Seth's moments (see {@link #SETH_ATTACKS}), with his hitbox outlined. */
    private void seths(int strip) {
        if (seths[strip] == null) {
            seths[strip] = new Skeleton[3];
            for (int i = 0; i < 3; i++) seths[strip][i] = posedSeth(110 + i * 210, SETH_ATTACKS[strip][i], SETH_MOMENTS[strip][i]);
        }
        for (Skeleton s : seths[strip]) s.draw(batch);
        shapes.line(0, PRIEST_FLOOR, VW, PRIEST_FLOOR);
        for (int i = 0; i < 3; i++) shapes.rect(110 + i * 210 - 75, PRIEST_FLOOR, 150, 270);
    }

    /** Seth facing right, run until he starts the named attack (none: just standing) and then for the given seconds. */
    private Skeleton posedSeth(float x, String attack, float seconds) {
        Arena room = Arena.room(VW * 4, VH, List.of(new Solid(0, 0, VW * 4, PRIEST_FLOOR)), List.of());
        Boss seth = new SethArenaFactory().createRoomBoss("seth", new EventBus(), new RandomXS128(3), room, x, PRIEST_FLOOR);
        if ("chaos_clones".equals(attack)) seth.takeHit(seth.maxHp() / 2, 1);
        Skeleton skeleton = rigs.loadSkeleton(Gdx.files.internal("boss/seth.rig.json"));
        SethPoser poser = new SethPoser(skeleton);
        poser.reset(seth);
        float left = attack.isEmpty() ? seconds : -1;
        for (int i = 0; i < 60 * 60 && (left < 0 || left > 0); i++) {
            seth.track(seth.x() + 200, PRIEST_FLOOR);
            seth.update(DT);
            seth.body().x = x;
            poser.pose(seth, DT);
            if (left > 0) left = Math.max(0, left - DT);
            else if (seth.currentAttack() != null && seth.currentAttack().name().equals(attack)) left = Math.max(DT, seconds);
        }
        skeleton.resetPose();
        poser.pose(seth, 0);
        skeleton.setPlacement(x, PRIEST_FLOOR, poser.facing(seth.body()), 1, 1);
        skeleton.update();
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
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local(path), pm, 6, true);
        pm.dispose();
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        sprites.dispose();
        rigs.dispose();
    }
}
