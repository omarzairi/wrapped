package com.wrapped.world;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.WallBroken;
import com.wrapped.record.ThothRecord;

/**
 * A cracked secret wall. It is an Enemy only so the slash can hit it: it never moves or hurts, it is solid
 * terrain while standing, and once broken the run record keeps it open.
 */
public final class BreakableWall implements Enemy {
    private static final float FLASH_TIME = 0.1f;

    private final BreakableDef def;
    private final Arena arena;
    private final EventBus events;
    private final String key;
    private final Solid solid;
    private int hp;
    private float flash;

    public BreakableWall(BreakableDef def, Arena arena, EventBus events, String key) {
        this.def = def;
        this.arena = arena;
        this.events = events;
        this.key = key;
        this.hp = def.hp();
        this.solid = new Solid(def.x(), def.y(), def.width(), def.height());
        arena.addSolid(solid);
    }

    @Override
    public boolean takeHit(int damage, int fromFacing) {
        if (!isAlive()) return false;
        hp = Math.max(0, hp - 1);
        flash = FLASH_TIME;
        if (hp > 0) return false;
        arena.removeSolid(solid);
        ThothRecord.getInstance().markDone(key);
        events.publish(new WallBroken(def.id()));
        return true;
    }

    public BreakableDef def() {
        return def;
    }

    /** 0..1 how cracked it is, for drawing. */
    public float damage() {
        return 1 - hp / (float) def.hp();
    }

    @Override
    public float x() {
        return def.x() + def.width() / 2;
    }

    @Override
    public float y() {
        return def.y();
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(def.x(), def.y(), def.width(), def.height());
    }

    @Override
    public int contactDamage() {
        return 0;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
    }

    @Override
    public float flash() {
        return flash;
    }
}
