package com.wrapped.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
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
import com.wrapped.render.Typography.Glyph;

import java.util.HashMap;
import java.util.Map;

/** Screen-space overlay: ankh health, Ka charges, the Sun meter, the boss bar, relic icons, and the banners. */
public final class Hud implements Disposable {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float BAR_W = 640, BAR_H = 14, BAR_Y = 46;
    private static final float WAVE_TIME = 1.5f, TITLE_TIME = 2f, RELIC_TIME = 3.2f, AREA_TIME = 3.4f;
    private static final float NAME_GAP = 34, NAME_Y = BAR_Y + BAR_H + 36;
    private static final float SUN_Y = VH - 48, SUN_RADIUS = 22;
    /** Relic icons along the top right: the first this far from the edge, the rest stepping left; centred this far down. */
    private static final float RELIC_RIGHT = 40, RELIC_STEP = 48, RELIC_Y = 44, RELIC_ICON = 40;

    private final Typography type;
    private final String gateEpithet;
    private String epithet;
    private final float[] widths = new float[2];
    private String waveText = "", titleName = "", relicText = "", bannerTitle = "";
    private float waveTimer, titleTimer, relicTimer, areaTimer, chipHp = -1, time, lastDt;
    private String areaName = "";

    private final Texture ankhIcon = Art.load("ui/icon_ankh.png"), scarabIcon = Art.load("ui/icon_scarab.png");
    private final Texture[] abilityIcons = {Art.load("ui/icon_bolt.png"), Art.load("ui/icon_ult.png"), Art.load("ui/icon_dash.png")};
    /** Each won relic's painted icon, loaded the first time it is shown (null when the art is missing). */
    private final Map<String, Texture> relicIcons = new HashMap<>();
    private static final String[] ABILITY_KEYS = {"L", "I", "K"};

    /**
     * The student's icons: an ankh per point of health (dark once lost, pulsing at the last), a scarab per Ka charge,
     * and the three abilities with their keys, bright when ready.
     */
    private void drawIcons(SpriteBatch batch, Hero hero) {
        float pulse = hero.health() == 1 ? 0.75f + 0.25f * MathUtils.sin(time * 9) : 1;
        if (ankhIcon != null) {
            for (int i = 0; i < hero.stats().maxHealth(); i++) {
                boolean full = i < hero.health();
                float h = 40, w = h * ankhIcon.getWidth() / ankhIcon.getHeight();
                if (full) batch.setColor(pulse, pulse, pulse, 1);
                else batch.setColor(0.22f, 0.19f, 0.17f, 0.85f);
                batch.draw(ankhIcon, 34 + i * 36 - w / 2, VH - 67, w, h);
            }
        }
        if (scarabIcon != null) {
            for (int i = 0; i < HeroTuning.MAX_KA; i++) {
                boolean full = i < hero.kaCharges();
                float h = 20, w = h * scarabIcon.getWidth() / scarabIcon.getHeight();
                if (full) batch.setColor(1, 1, 1, 1);
                else batch.setColor(0.25f, 0.22f, 0.2f, 0.8f);
                batch.draw(scarabIcon, 40 + i * 30 - w / 2, VH - 98, w, h);
            }
        }
        boolean[] ready = {hero.kaCharges() > 0, hero.sun().isFull() || hero.state().form() == HeroForm.AKH, true};
        for (int i = 0; i < abilityIcons.length; i++) {
            Texture icon = abilityIcons[i];
            if (icon == null) continue;
            float size = 38, x = 24 + i * 50, y = 44, a = ready[i] ? 1 : 0.35f;
            batch.setColor(ready[i] ? 1 : 0.45f, ready[i] ? 1 : 0.45f, ready[i] ? 1 : 0.45f, a);
            batch.draw(icon, x, y, size, size * icon.getHeight() / icon.getWidth());
            type.small.setColor(0.98f, 0.86f, 0.55f, a);
            type.small.draw(batch, ABILITY_KEYS[i], x + size - 8, y + 12);
        }
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{ankhIcon, scarabIcon, abilityIcons[0], abilityIcons[1], abilityIcons[2]}) {
            if (t != null) t.dispose();
        }
        for (Texture t : relicIcons.values()) {
            if (t != null) t.dispose();
        }
    }

    /** epithet is the boss's title from the gate's theme ("THE DROWNED JAW"), or null; a boss's own title wins. */
    public Hud(Typography type, String epithet) {
        this.type = type;
        this.gateEpithet = epithet == null ? "" : epithet;
        this.epithet = gateEpithet;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(WaveStarted.class, e -> {
            waveText = "WAVE " + Roman.numeral(e.index()) + " OF " + Roman.numeral(e.total());
            waveTimer = WAVE_TIME;
        });
        bus.subscribe(HeroRested.class, e -> banner("RESTED", "The Shrine of Osiris keeps your place"));
        bus.subscribe(ShardGained.class, e -> banner("ANKH SHARD", "+1 ankh"));
        bus.subscribe(com.wrapped.events.Events.CheckpointReached.class, e -> banner("CHECKPOINT", "The obelisk will call you back"));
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

    /** Carves the name of the area the prince just entered across the top of the screen, for a few seconds. */
    public void areaCard(String name) {
        areaName = name;
        areaTimer = AREA_TIME;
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
        areaTimer = Math.max(0, areaTimer - realDt);
    }

    /** Both renderers must already use a screen-space projection. */
    public void draw(SpriteBatch batch, ShapeRenderer s, Hero hero, Boss boss, ThothRecord record) {
        if (boss != null) epithet = boss.epithet().isEmpty() ? gateEpithet : boss.epithet();
        boolean bossBar = boss != null && boss.isAlive();
        if (bossBar) {
            float target = boss.hp();
            chipHp = chipHp < target ? target : chipHp + (target - chipHp) * Math.min(1, lastDt * 2.5f);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        s.begin(ShapeRenderer.ShapeType.Filled);
        if (ankhIcon == null) drawAnkhs(s, hero);
        if (scarabIcon == null) drawKa(s, hero);
        drawSun(s, hero);
        drawRelicShapes(s, record);
        if (bossBar) {
            drawBossBar(s, boss);
            drawNameRule(s, boss);
        }
        if (titleTimer > 0) {
            float a = fade(titleTimer, TITLE_TIME), bottom = VH * 0.56f - 54, height = 172;
            s.setColor(0, 0, 0, a * 0.6f);
            s.rect(0, bottom, VW, height);
            s.setColor(0.85f, 0.66f, 0.3f, a * 0.55f);
            s.rect(0, bottom, VW, 1.5f);
            s.rect(0, bottom + height - 1.5f, VW, 1.5f);
        }
        s.end();

        batch.begin();
        drawIcons(batch, hero);
        drawRelicIcons(batch, record);
        if (hero.sun().isFull() && hero.state().form() != HeroForm.AKH) {
            BitmapFont key = type.heading;
            float h = key.getCapHeight();
            type.centered(batch, key, "I", sunX(hero), SUN_Y + h / 2, 0.25f, 0.12f, 0.02f, 0.75f + 0.25f * MathUtils.sin(time * 6));
        }
        if (bossBar) drawBossName(batch, boss);
        if (waveTimer > 0) {
            type.framed(batch, type.banner, waveText, Glyph.SCARAB, VW / 2, VH * 0.74f, 0.97f, 0.8f, 0.45f, fade(waveTimer, WAVE_TIME));
        }
        if (titleTimer > 0) drawTitleCard(batch, fade(titleTimer, TITLE_TIME));
        if (areaTimer > 0 && titleTimer <= 0) {
            float a = fade(areaTimer, AREA_TIME) * 0.95f, w = type.width(type.banner, areaName) + 160;
            type.framed(batch, type.banner, areaName, Glyph.SCARAB, VW / 2, VH - 118, 0.96f, 0.82f, 0.5f, a);
            type.rule(batch, (VW - w) / 2, VH - 178, w, 1.5f, 0.85f, 0.66f, 0.3f, 0.7f * a);
        }
        if (relicTimer > 0) {
            float a = fade(relicTimer, RELIC_TIME), y = VH * 0.34f;
            type.framed(batch, type.banner, bannerTitle, Glyph.ANKH, VW / 2, y, 0.98f, 0.8f, 0.42f, a);
            float below = y - type.banner.getCapHeight() - 18, w = type.width(type.body, relicText) + 60;
            type.rule(batch, (VW - w) / 2, below + 6, w, 1.5f, 0.85f, 0.66f, 0.3f, 0.7f * a);
            type.centered(batch, type.body, relicText, VW / 2, below - 6, 0.66f, 0.94f, 0.9f, a);
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    /** The boss's name in carved gold between two eyes of Horus, his epithet under a gold rule. */
    private void drawTitleCard(SpriteBatch batch, float a) {
        float nameTop = VH * 0.56f + 88;
        type.framed(batch, type.display, titleName, Glyph.EYE_OF_HORUS, VW / 2, nameTop, 0.98f, 0.84f, 0.5f, a);
        if (epithet.isEmpty()) return;
        float ruleY = nameTop - type.display.getCapHeight() - 24, w = Math.max(type.width(type.display, titleName), type.width(type.body, epithet)) + 120;
        type.rule(batch, (VW - w) / 2, ruleY, w, 2, 0.85f, 0.66f, 0.3f, 0.8f * a);
        type.centered(batch, type.body, epithet, VW / 2, ruleY - 12, 0.62f, 0.92f, 0.88f, a);
    }

    private static float fade(float remaining, float total) {
        float elapsed = total - remaining;
        return MathUtils.clamp(Math.min(elapsed / 0.18f, remaining / 0.5f), 0, 1);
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

    /** The relics won, right to left along the top: each by its painted icon, or drawn in shapes when it has none. */
    private void drawRelicIcons(SpriteBatch batch, ThothRecord record) {
        float x = VW - RELIC_RIGHT;
        for (String id : record.relics()) {
            Texture icon = relicIcon(id);
            if (icon != null) {
                float h = RELIC_ICON, w = h * icon.getWidth() / icon.getHeight();
                batch.draw(icon, x - w / 2, VH - RELIC_Y - h / 2, w, h);
            }
            x -= RELIC_STEP;
        }
    }

    private void drawRelicShapes(ShapeRenderer s, ThothRecord record) {
        float x = VW - RELIC_RIGHT;
        for (String id : record.relics()) {
            if (relicIcon(id) == null) RelicArt.drawIcon(s, id, x, VH - RELIC_Y, 34);
            x -= RELIC_STEP;
        }
    }

    private Texture relicIcon(String id) {
        if (!relicIcons.containsKey(id)) {
            String path = RelicArt.iconPath(id);
            relicIcons.put(id, path == null ? null : Art.load(path));
        }
        return relicIcons.get(id);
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
     * Lays out "NAME — EPITHET" centred above the bar and returns the x of the name; the dash is a small gold
     * diamond on a rule, drawn in the gap between the two parts.
     */
    private float nameLayout(String name, float[] partWidths) {
        partWidths[0] = type.width(type.heading, name);
        partWidths[1] = type.width(type.heading, epithet);
        return (VW - (partWidths[0] + nameGap() + partWidths[1])) / 2;
    }

    private void drawNameRule(ShapeRenderer s, Boss boss) {
        if (epithet.isEmpty()) return;
        float x = nameLayout(boss.name(), widths) + widths[0], mid = NAME_Y - type.heading.getCapHeight() / 2;
        s.setColor(0.95f, 0.84f, 0.6f, 1);
        s.rect(x + 7, mid - 1, NAME_GAP - 14, 2);
        float cx = x + NAME_GAP / 2;
        s.triangle(cx - 5, mid, cx, mid + 5, cx + 5, mid);
        s.triangle(cx - 5, mid, cx, mid - 5, cx + 5, mid);
    }

    private void drawBossName(SpriteBatch batch, Boss boss) {
        float x = nameLayout(boss.name(), widths);
        type.heading.setColor(0.97f, 0.85f, 0.58f, 1);
        type.heading.draw(batch, boss.name(), x, NAME_Y);
        if (!epithet.isEmpty()) type.heading.draw(batch, epithet, x + widths[0] + nameGap(), NAME_Y);
    }
}
