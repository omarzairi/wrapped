package com.wrapped.fx;

import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.Skeleton;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyBlocked;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.HeroStepped;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.Events.SpellCast;

/** Observer that turns gameplay events into dust, sparks, shards, slash arcs and spell flashes. */
public final class FeedbackFx {
    private final ParticleSystem particles;
    private final SlashArcs arcs;
    private final Skeleton hero;
    private final Vector2 shoulder = new Vector2();

    public FeedbackFx(ParticleSystem particles, SlashArcs arcs, Skeleton heroSkeleton) {
        this.particles = particles;
        this.arcs = arcs;
        this.hero = heroSkeleton;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(HeroJumped.class, e -> particles.dust(e.x(), e.y(), 6, 0, 120));
        bus.subscribe(HeroLanded.class, e -> particles.dust(e.x(), e.y(), 6 + (int) (10 * e.impact()), 0, 160 + 200 * e.impact()));
        bus.subscribe(HeroStepped.class, e -> particles.dust(e.x(), e.y(), 2, -e.facing(), 60));
        bus.subscribe(HeroDashed.class, e -> particles.dust(e.x(), e.y() + 10, 8, -e.facing(), 260));
        bus.subscribe(EnemyHit.class, this::onEnemyHit);
        bus.subscribe(EnemyBlocked.class, e -> {
            particles.sparks(e.x(), e.y(), 14, -e.facing());
            particles.flash(e.x(), e.y(), 140);
        });
        bus.subscribe(SlashStruck.class, this::onSlashStruck);
        bus.subscribe(SpellCast.class, e -> particles.flash(e.x() + 30 * e.facing(), e.y(), 90));
        bus.subscribe(SpellBurst.class, e -> {
            particles.sparks(e.x(), e.y(), 18, 1);
            particles.sparks(e.x(), e.y(), 18, -1);
            particles.flash(e.x(), e.y(), 320);
        });
    }

    private void onEnemyHit(EnemyHit e) {
        particles.sparks(e.x() - 20 * e.facing(), e.y(), 22, e.facing());
        particles.flash(e.x(), e.y(), 220);
        if (e.killed()) particles.shards(e.x(), e.y(), e.facing());
    }

    private void onSlashStruck(SlashStruck e) {
        float from, to, inner, outer;
        switch (e.kind()) {
            case OVERHEAD -> { from = 140; to = -70; inner = 70; outer = 160; }
            case UPSWING -> { from = -80; to = 115; inner = 70; outer = 160; }
            default -> { from = 200; to = 340; inner = 60; outer = 140; }
        }
        if (e.facing() < 0) {
            from = 180 - from;
            to = 180 - to;
        }
        hero.anchor("shoulder", shoulder);
        arcs.add(shoulder.x + 8 * e.facing(), shoulder.y + 6, from, to, inner, outer);
    }
}
