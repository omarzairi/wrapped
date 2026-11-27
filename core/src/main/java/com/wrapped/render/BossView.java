package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.wrapped.anim.BossAnimator;
import com.wrapped.anim.BossPoser;
import com.wrapped.anim.PriestPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.Skeleton;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.fx.LightField;
import com.wrapped.fx.SurfaceBursts;
import com.wrapped.world.BossFight;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * How a room's boss looks: his puppet (the rig named after his type, posed by that rig's own animator), cut off
 * at his feet so a boss sinking into the water never shows through the floor; what he throws (Sobek's water
 * crocodiles, the priest's water bolts); the whirlpool over a hidden Sobek and the burst when he breaks the
 * surface; and the light of his eye and his water.
 */
public final class BossView implements Disposable {
    private static final Map<String, Function<Skeleton, BossAnimator>> ANIMATORS =
            Map.of("sobek", BossPoser::new, "priest", PriestPoser::new);
    private static final float FEET_MARGIN = 30, FALLEN = 0.55f;
    private final Color color = new Color();

    private final RigAssets rigs = new RigAssets();
    private final Map<String, Skeleton> skeletons = new HashMap<>();
    private final SurfaceBursts bursts = new SurfaceBursts(0.7f);
    private final Rectangle area = new Rectangle(), scissor = new Rectangle();
    private final Vector2 v = new Vector2();
    private BossFight fight;
    private Skeleton skeleton;
    private BossAnimator animator;

    /** Follows the room's fight (or none); a new fight starts its puppet from rest. */
    public void update(BossFight current, float dt) {
        if (current != fight) begin(current);
        if (fight == null) return;
        Boss boss = fight.boss();
        bursts.track(boss.isAlive() && boss.body().submerged, boss.x(), boss.y());
        bursts.update(dt);
        if (skeleton == null) return;
        skeleton.resetPose();
        animator.pose(boss, dt);
        skeleton.setPlacement(boss.x(), boss.y(), animator.facing(boss.body()), animator.squashX(), animator.squashY());
        skeleton.update();
    }

    private void begin(BossFight next) {
        fight = next;
        skeleton = null;
        animator = null;
        if (next == null) return;
        Function<Skeleton, BossAnimator> make = ANIMATORS.get(next.type());
        FileHandle rig = Gdx.files.internal("boss/" + next.type() + ".rig.json");
        if (make == null || !rig.exists()) return;
        skeleton = skeletons.computeIfAbsent(next.type(), type -> rigs.loadSkeleton(rig));
        animator = make.apply(skeleton);
        animator.reset(next.boss());
    }

    /** The boss's puppet, dimmed once he has fallen, cut off a little below his feet. */
    public void draw(SpriteBatch batch, Viewport viewport) {
        if (fight == null || skeleton == null) return;
        Boss boss = fight.boss();
        batch.flush();
        area.set(boss.x() - 1200, boss.y() - FEET_MARGIN, 2400, 2400);
        viewport.calculateScissors(batch.getTransformMatrix(), area, scissor);
        if (!ScissorStack.pushScissors(scissor)) return;
        batch.setColor(tint(boss, color));
        skeleton.draw(batch);
        batch.setColor(1, 1, 1, 1);
        batch.flush();
        ScissorStack.popScissors();
    }

    /**
     * The colour his puppet is drawn in: red-white for a moment when struck, dimmed once he has fallen. A fallen
     * boss stops updating, so the killing blow's flash would otherwise never fade.
     */
    static Color tint(Boss boss, Color out) {
        if (!boss.isAlive()) return out.set(FALLEN, FALLEN, FALLEN, 1);
        if (boss.flash() > 0) return out.set(1f, 0.6f, 0.55f, 1);
        return out.set(Color.WHITE);
    }

    /** What lies on or flies over the water: the whirlpool over him, his waves or bolts, and the bursts he leaves. */
    public void drawWater(SpriteBatch batch, WaterFx fx, float time) {
        if (fight == null || !fx.ready()) return;
        Boss boss = fight.boss();
        boolean sobek = "sobek".equals(fight.type());
        if (boss.isAlive() && boss.body().submerged) {
            boolean lurking = boss.currentAttack() != null && boss.currentAttack().stance() == Stance.LURK;
            fx.drawWhirl(batch, boss.x(), boss.y() + 20, time, lurking ? 1 : 0.35f);
        }
        boss.hazards().forEach(h -> {
            if (sobek) fx.drawWave(batch, h);
            else fx.drawBolt(batch, h);
        });
        bursts.forEach(b -> fx.drawBurst(batch, b));
    }

    /** The glow of his eye and of his water. */
    public void addLights(LightField lights) {
        if (fight == null) return;
        Boss boss = fight.boss();
        if (skeleton != null && boss.isAlive() && !boss.body().submerged) {
            float tele = boss.currentAttack() == null ? 0 : boss.currentAttack().telegraph();
            skeleton.anchor("eye", v);
            lights.add(v.x, v.y, 260, 0.4f, 1f, 0.9f, 0.8f + 0.5f * tele);
            lights.add(boss.x(), boss.y() + boss.body().height * 0.55f, 340, 1f, 0.86f, 0.62f, 0.5f);
        }
        if (boss.isAlive() && boss.body().submerged) lights.add(boss.x(), boss.y() + 20, 260, 0.4f, 1f, 0.92f, 0.6f);
        boss.hazards().forEach(h -> lights.add(h.x(), h.y() + h.height() / 2, 200, 0.4f, 1f, 0.92f, 0.75f));
        bursts.forEach(b -> lights.add(b.x(), b.y() + 80, 340, 0.4f, 1f, 0.92f, 1.2f * (1 - b.progress())));
    }

    /**
     * Additive glows (the batch must be in additive blending): his eye, and for the priest the eye of his staff,
     * pulsing and flaring as he winds up, and the water gathering in his open hand while he channels and casts.
     */
    public void drawGlow(SpriteBatch batch, Texture soft, float time) {
        if (fight == null || skeleton == null) return;
        Boss boss = fight.boss();
        if (!boss.isAlive() || boss.body().submerged) return;
        AttackPattern attack = boss.currentAttack();
        float tele = attack == null ? 0 : attack.telegraph();
        Stance stance = attack == null ? null : attack.stance();
        glow(batch, soft, "eye", 46, 0.55f + 0.35f * tele);
        if (!"priest".equals(fight.type())) return;
        glow(batch, soft, "staffHead", 80, 0.3f + 0.15f * MathUtils.sin(time * 3) + 0.45f * tele);
        if (stance == Stance.CHANNEL || stance == Stance.CAST) glow(batch, soft, "palm", 110, stance == Stance.CAST ? 0.95f : 0.4f + 0.5f * tele);
        batch.setColor(1, 1, 1, 1);
    }

    private void glow(SpriteBatch batch, Texture soft, String anchor, float size, float alpha) {
        skeleton.anchor(anchor, v);
        batch.setColor(0.45f, 1f, 0.92f, alpha);
        batch.draw(soft, v.x - size / 2, v.y - size / 2, size, size);
    }

    /** The boss to show in the HUD: the fight's boss while he lives, else none. */
    public Boss liveBoss() {
        return fight != null && fight.boss().isAlive() ? fight.boss() : null;
    }

    @Override
    public void dispose() {
        rigs.dispose();
    }
}
