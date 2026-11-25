package com.wrapped.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.GameConfig;
import com.wrapped.boss.Boss;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.HeroRested;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.WaveStarted;
import com.wrapped.hero.AkhState;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroTuning;
import com.wrapped.record.ThothRecord;

/** Screen-space overlay: ankh health, Ka charges, the Sun meter, the boss bar, relic icons, and the banners. */
public final class Hud {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float BAR_W = 640, BAR_H = 14, BAR_Y = 46;
    private static final float WAVE_TIME = 1.5f, TITLE_TIME = 2f, RELIC_TIME = 3.2f;
    private static final float NAME_SCALE = 1.25f, NAME_GAP = 34, NAME_Y = BAR_Y + BAR_H + 26;
    private static final float SUN_Y = VH - 48, SUN_RADIUS = 22;

    private final BitmapFont font;
    private final String epithet;
    private final GlyphLayout layout = new GlyphLayout();
    private final float[] widths = new float[2];
    private String waveText = "", titleName = "", relicText = "", bannerTitle = "";
    private float waveTimer, titleTimer, relicTimer, chipHp = -1, time, lastDt;

    /** epithet is the boss's title from the gate's theme ("THE DROWNED JAW"), or null for none. */
    public Hud(BitmapFont font, String epithet) {
        this.font = font;
        this.epithet = epithet == null ? "" : epithet;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(WaveStarted.class, e -> {
            waveText = "WAVE " + e.index() + " / " + e.total();
            waveTimer = WAVE_TIME;
        });
        bus.subscribe(HeroRested.class, e -> banner("RESTED", "The Shrine of Osiris keeps your place"));
        bus.subscribe(ShardGained.class, e -> banner("ANKH SHARD", "+1 ankh"));
        bus.subscribe(BossAppeared.class, e -> {
            titleName = e.name();
            titleTimer = TITLE_TIME;
            chipHp = e.maxHp();
        });
        bus.subscribe(RelicGained.class, e -> {
            bannerTitle = "RELIC WRAPPED";
            relicText = e.description();
            relicTimer = RELIC_TIME;
        });
    }

    /** A short centred banner (title over a line of text), as for a relic, a rest or a shard. */
    private void banner(String title, String text) {
        bannerTitle = title;
        relicText = text;
        relicTimer = RELIC_TIME;
    }

    public void update(float realDt) {
        time += realDt;
        lastDt = realDt;
        waveTimer = Math.max(0, waveTimer - realDt);
        titleTimer = Math.max(0, titleTimer - realDt);
        relicTimer = Math.max(0, relicTimer - realDt);
    }

    /** Both renderers must already use a screen-space projection. */
    public void draw(SpriteBatch batch, ShapeRenderer s, Hero hero, Boss boss, ThothRecord record) {
        boolean bossBar = boss != null && boss.isAlive();
        if (bossBar) {
            float target = boss.hp();
            chipHp = chipHp < target ? target : chipHp + (target - chipHp) * Math.min(1, lastDt * 2.5f);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        s.begin(ShapeRenderer.ShapeType.Filled);
        drawAnkhs(s, hero);
        drawKa(s, hero);
        drawSun(s, hero);
        drawRelics(s, record);
        if (bossBar) {
            drawBossBar(s, boss);
            drawNameRule(s, boss);
        }
        if (titleTimer > 0) {
            float a = fade(titleTimer, TITLE_TIME) * 0.55f;
            s.setColor(0, 0, 0, a);
            s.rect(0, VH * 0.56f, VW, 110);
        }
        s.end();

        batch.begin();
        if (hero.sun().isFull() && hero.state().form() != HeroForm.AKH) {
            font.getData().setScale(1.3f);
            font.setColor(0.25f, 0.12f, 0.02f, 0.75f + 0.25f * MathUtils.sin(time * 6));
            layout.setText(font, "I");
            font.draw(batch, "I", sunX(hero) - layout.width / 2, SUN_Y + layout.height / 2);
        }
        if (bossBar) drawBossName(batch, boss);
        if (waveTimer > 0) centered(batch, waveText, VH * 0.74f, 2.2f, 0.95f, 0.82f, 0.5f, fade(waveTimer, WAVE_TIME));
        if (titleTimer > 0) {
            float a = fade(titleTimer, TITLE_TIME);
            centered(batch, titleName, VH * 0.56f + 78, 3.6f, 0.98f, 0.86f, 0.55f, a);
            if (!epithet.isEmpty()) centered(batch, epithet, VH * 0.56f + 30, 1.5f, 0.62f, 0.9f, 0.88f, a);
        }
        if (relicTimer > 0) {
            float a = fade(relicTimer, RELIC_TIME);
            centered(batch, bannerTitle, VH * 0.34f, 2.0f, 0.98f, 0.82f, 0.45f, a);
            centered(batch, relicText, VH * 0.34f - 36, 1.2f, 0.7f, 0.95f, 0.9f, a);
        }
        font.getData().setScale(1);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private static float fade(float remaining, float total) {
        float elapsed = total - remaining;
        return MathUtils.clamp(Math.min(elapsed / 0.18f, remaining / 0.5f), 0, 1);
    }

    private void centered(SpriteBatch batch, String text, float y, float scale, float r, float g, float b, float a) {
        font.getData().setScale(scale);
        font.setColor(r, g, b, a);
        layout.setText(font, text);
        font.draw(batch, text, (VW - layout.width) / 2, y);
    }

    private void drawAnkhs(ShapeRenderer s, Hero hero) {
        int max = hero.stats().maxHealth();
        float pulse = hero.health() == 1 ? 0.75f + 0.25f * MathUtils.sin(time * 9) : 1;
        for (int i = 0; i < max; i++) {
            boolean full = i < hero.health();
            float x = 34 + i * 36, y = VH - 66;
            if (full) s.setColor(0.98f * pulse, 0.76f * pulse, 0.3f * pulse, 1);
            else s.setColor(0.16f, 0.12f, 0.1f, 0.85f);
            ankh(s, x, y);
        }
    }

    /** A 26 x 38 ankh with its foot at (x, y): an oval loop over a crossbar and stem. */
    private static void ankh(ShapeRenderer s, float x, float y) {
        s.rect(x - 3, y, 6, 22);
        s.rect(x - 13, y + 18, 26, 5);
        float cx = x, cy = y + 30, rx = 7, ry = 8;
        int seg = 16;
        for (int k = 0; k < seg; k++) {
            float a0 = MathUtils.PI2 * k / seg, a1 = MathUtils.PI2 * (k + 1) / seg;
            s.rectLine(cx + rx * MathUtils.cos(a0), cy + ry * MathUtils.sin(a0),
                    cx + rx * MathUtils.cos(a1), cy + ry * MathUtils.sin(a1), 4);
        }
    }

    /** Ka charges for the Scarab Bolt: small gold-rimmed teal scarab ovals under the ankhs, dark when spent. */
    private static void drawKa(ShapeRenderer s, Hero hero) {
        for (int i = 0; i < HeroTuning.MAX_KA; i++) {
            float x = 40 + i * 30, y = VH - 88;
            boolean full = i < hero.kaCharges();
            s.setColor(full ? 0.95f : 0.3f, full ? 0.72f : 0.24f, full ? 0.28f : 0.18f, full ? 1 : 0.8f);
            s.ellipse(x - 11, y - 8, 22, 16);
            s.setColor(full ? 0.1f : 0.08f, full ? 0.55f : 0.1f, full ? 0.55f : 0.1f, 1);
            s.ellipse(x - 8, y - 5.5f, 16, 11);
            if (full) {
                s.setColor(0.6f, 0.95f, 0.9f, 1);
                s.circle(x - 3, y + 1.5f, 2.2f);
            }
        }
    }

    private static float sunX(Hero hero) {
        return 34 + hero.stats().maxHealth() * 36 + 30;
    }

    /**
     * The Sun meter: a dark disc that fills with a gold wedge; when full it grows rays and shows the Ult key,
     * and during the Akh form a ring burns down with the radiant time left.
     */
    private void drawSun(ShapeRenderer s, Hero hero) {
        float x = sunX(hero), y = SUN_Y, r = SUN_RADIUS;
        boolean akh = hero.state().form() == HeroForm.AKH;
        boolean full = hero.sun().isFull() && !akh;
        if (full || akh) {
            float pulse = 0.5f + 0.5f * MathUtils.sin(time * 6);
            s.setColor(1f, 0.78f, 0.3f, 0.35f + 0.3f * pulse);
            for (int k = 0; k < 10; k++) {
                float a = time * 0.8f + k * MathUtils.PI2 / 10, len = r + 9 + 5 * pulse;
                float ca = MathUtils.cos(a), sa = MathUtils.sin(a), cb = MathUtils.cos(a + 0.16f), sb = MathUtils.sin(a + 0.16f);
                s.triangle(x + ca * (r + 1), y + sa * (r + 1), x + cb * (r + 1), y + sb * (r + 1),
                        x + MathUtils.cos(a + 0.08f) * len, y + MathUtils.sin(a + 0.08f) * len);
            }
        }
        s.setColor(0.55f, 0.4f, 0.18f, 1);
        s.circle(x, y, r + 3, 40);
        s.setColor(0.09f, 0.06f, 0.04f, 1);
        s.circle(x, y, r, 40);
        float fraction = akh ? remainingAkh(hero) : hero.sun().fraction();
        if (fraction > 0) {
            s.setColor(akh ? 1f : 0.95f, akh ? 0.86f : 0.66f, akh ? 0.5f : 0.22f, 1);
            float degrees = 360 * fraction;
            s.arc(x, y, r - 2, 90 - degrees, degrees, 40);
        }
        s.setColor(1f, 0.9f, 0.6f, full ? 1 : 0.55f);
        s.circle(x, y, r * 0.28f, 20);
    }

    /** What is left of the radiant form: full through the awakening, burning down through the radiant phase. */
    private static float remainingAkh(Hero hero) {
        AkhState akh = (AkhState) hero.state();
        return switch (akh.phase()) {
            case AWAKEN -> akh.phaseProgress();
            case RADIANT -> 1 - akh.phaseProgress();
            case FINISHER -> 0;
        };
    }

    private static void drawRelics(ShapeRenderer s, ThothRecord record) {
        float x = VW - 40;
        for (String id : record.relics()) {
            RelicArt.drawIcon(s, id, x, VH - 44, 34);
            x -= 44;
        }
    }

    private void drawBossBar(ShapeRenderer s, Boss boss) {
        float left = (VW - BAR_W) / 2;
        s.setColor(0.02f, 0.015f, 0.01f, 0.92f);
        s.rect(left - 5, BAR_Y - 5, BAR_W + 10, BAR_H + 10);
        s.setColor(0.55f, 0.4f, 0.18f, 1);
        s.rect(left - 3, BAR_Y - 3, BAR_W + 6, 2);
        s.rect(left - 3, BAR_Y + BAR_H + 1, BAR_W + 6, 2);
        s.setColor(0.12f, 0.06f, 0.05f, 1);
        s.rect(left, BAR_Y, BAR_W, BAR_H);
        float max = boss.maxHp();
        s.setColor(0.95f, 0.9f, 0.8f, 0.8f);
        s.rect(left, BAR_Y, BAR_W * chipHp / max, BAR_H);
        s.setColor(0.92f, 0.66f, 0.22f, 1);
        s.rect(left, BAR_Y, BAR_W * boss.hp() / max, BAR_H);
        s.setColor(1f, 0.86f, 0.5f, 1);
        s.rect(left, BAR_Y + BAR_H - 4, BAR_W * boss.hp() / max, 2);
        for (float mark : new float[]{0.6f, 0.25f}) {
            s.setColor(0.02f, 0.015f, 0.01f, 1);
            s.rect(left + BAR_W * mark - 1, BAR_Y, 2, BAR_H);
        }
    }

    private float nameGap() {
        return epithet.isEmpty() ? 0 : NAME_GAP;
    }

    /**
     * Lays out "NAME — EPITHET" centred above the bar and returns the x of the name; the default font has no
     * em dash, so the dash is a rule drawn in the gap between the two parts.
     */
    private float nameLayout(String name, float[] partWidths) {
        font.getData().setScale(NAME_SCALE);
        layout.setText(font, name);
        partWidths[0] = layout.width;
        layout.setText(font, epithet);
        partWidths[1] = layout.width;
        font.getData().setScale(1);
        return (VW - (partWidths[0] + nameGap() + partWidths[1])) / 2;
    }

    private void drawNameRule(ShapeRenderer s, Boss boss) {
        if (epithet.isEmpty()) return;
        float x = nameLayout(boss.name(), widths) + widths[0];
        s.setColor(0.95f, 0.84f, 0.6f, 1);
        s.rect(x + 8, NAME_Y - 9, NAME_GAP - 16, 2);
    }

    private void drawBossName(SpriteBatch batch, Boss boss) {
        float x = nameLayout(boss.name(), widths);
        font.getData().setScale(NAME_SCALE);
        font.setColor(0.95f, 0.84f, 0.6f, 1);
        font.draw(batch, boss.name(), x, NAME_Y);
        if (!epithet.isEmpty()) font.draw(batch, epithet, x + widths[0] + nameGap(), NAME_Y);
    }
}
