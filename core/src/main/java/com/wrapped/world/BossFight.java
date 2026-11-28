package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Summon;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossRoomCleared;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.SunFreed;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.hero.stats.RelicDecorator;
import com.wrapped.hero.stats.Relics;
import com.wrapped.record.ThothRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * A boss fight in one visit of a room. The region's factory makes the boss and the doors shut as the prince
 * comes in; minions he calls are made as the region's own (a few at a time, so the room never floods). When
 * he falls the doors open for good, the run remembers it, and the region's own boss hands over its relic, once.
 * Dying here costs nothing: the prince wakes at his shrine and the next visit is a fresh fight.
 */
public final class BossFight {
    /** At most this many called minions alive at once. */
    public static final int MAX_SUMMONED = 4;
    /** How tall a wall must stand above the boss's feet to stop him. */
    private static final float BODY_REACH = 100;

    private final BossDef def;
    private final String room;
    private final Arena arena;
    private final ArenaFactory factory;
    private final RandomXS128 rng;
    private final EventBus events;
    private final Boss boss;
    private final List<Enemy> summoned = new ArrayList<>();
    private boolean over, gifted;

    public BossFight(BossDef def, String room, Arena arena, ArenaFactory factory, RandomXS128 rng, EventBus events) {
        this.def = def;
        this.room = room;
        this.arena = arena;
        this.factory = factory;
        this.rng = rng;
        this.events = events;
        this.boss = factory.createRoomBoss(def.type(), events, rng, arena, def.x(), def.y());
        def.doors().forEach(arena::addSolid);
        holdBetweenWalls();
        events.publish(new BossAppeared(boss.name(), boss.maxHp()));
    }

    /**
     * Bosses walk and lunge without the room's physics, so their floor is bounded here: by the nearest door or
     * wall on each side that stands as tall as a body at their feet, else by the room's edges.
     */
    private void holdBetweenWalls() {
        float left = 0, right = arena.width(), feet = def.y(), head = feet + BODY_REACH;
        for (Solid s : arena.solids()) {
            if (s.y() > feet + 1 || s.top() < head) continue;
            if (s.right() <= def.x()) left = Math.max(left, s.right());
            else if (s.x() >= def.x()) right = Math.min(right, s.x());
        }
        boss.body().setBounds(left, right);
        boss.body().moveBy(0);
    }

    /** The run record's key for this room's boss being beaten. */
    public static String key(String room) {
        return room + "#boss";
    }

    /** Makes the minions he called and, the moment he has fallen, opens the room. */
    public void update(Hero hero, List<Enemy> enemies) {
        for (Summon call : boss.takeSummons()) {
            summoned.removeIf(e -> !e.isAlive());
            if (summoned.size() >= MAX_SUMMONED) continue;
            Enemy minion = factory.createMinion(call.type(), arena, call.x(), call.y(), rng);
            summoned.add(minion);
            enemies.add(minion);
        }
        if (!gifted && boss.isAlive() && boss.phase().grantsRelic() != null) giftMidFight(hero, boss.phase().grantsRelic());
        if (!over && !boss.isAlive()) finish(hero);
    }

    /**
     * The phase that frees the swallowed sun wraps its relic onto the prince there and then (once per run: a retry
     * after dying finds it already wrapped) and pours the sun into his meter.
     */
    private void giftMidFight(Hero hero, String relicId) {
        gifted = true;
        events.publish(new SunFreed(boss.x(), boss.y() + boss.body().height * 0.7f));
        hero.sun().fill();
        if (hero.stats().hasRelic(relicId)) return;
        hero.setStats(Relics.wrap(hero.stats(), relicId));
        ThothRecord.getInstance().addRelic(relicId);
        events.publish(new RelicGained(relicId, hero.stats().description()));
    }

    private void finish(Hero hero) {
        over = true;
        def.doors().forEach(arena::removeSolid);
        ThothRecord.getInstance().markDone(key(room));
        if (def.type().equals(factory.bossType())) grantRelic(hero);
        events.publish(new BossRoomCleared(room));
    }

    private void grantRelic(Hero hero) {
        events.publish(new GateCleared(factory.gateName(), factory.relicId()));
        if (factory.relic() == null) return;
        HeroStats before = hero.stats();
        HeroStats after = RelicDecorator.wrapOnce(before, factory.relic(), factory.relicId());
        if (after == before) return;
        hero.setStats(after);
        events.publish(new RelicGained(factory.relicId(), after.description()));
    }

    /** The boss, alive or fallen (a fallen boss is still drawn while he sinks). */
    public Boss boss() {
        return boss;
    }

    /** True once he has fallen and the room is open. */
    public boolean over() {
        return over;
    }

    /** The type name the room gave him, which also names his rig ("sobek", "priest"). */
    public String type() {
        return def.type();
    }
}
