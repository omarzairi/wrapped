package com.wrapped.debug;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.GateCleared;
import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.HitKind;
import com.wrapped.record.ThothRecord;

/** Counts what happened during an autoplay run so the run can be checked from the console. */
public final class AutoplayStats {
    private int enemyHits, kills, pogos, heroHurts, deaths, bossHits, gateCleared, bolts, ults;
    private SlashKind lastSlash;

    public void listenTo(EventBus bus) {
        bus.subscribe(SlashStarted.class, e -> lastSlash = e.kind());
        bus.subscribe(EnemyHit.class, e -> {
            enemyHits++;
            if (e.killed()) kills++;
            if (e.kind() == HitKind.MELEE && lastSlash == SlashKind.DOWNWARD) pogos++;
        });
        bus.subscribe(HeroHurt.class, e -> heroHurts++);
        bus.subscribe(HeroDied.class, e -> deaths++);
        bus.subscribe(BossHit.class, e -> bossHits++);
        bus.subscribe(GateCleared.class, e -> gateCleared++);
        bus.subscribe(SpellCast.class, e -> {
            if ("scarab_bolt".equals(e.spell())) bolts++;
        });
        bus.subscribe(AkhAwakened.class, e -> ults++);
    }

    public String summary() {
        return String.format("enemyHits=%d kills=%d pogos=%d heroHurts=%d deaths=%d bossHits=%d gateCleared=%d relics=%d bolts=%d ults=%d",
                enemyHits, kills, pogos, heroHurts, deaths, bossHits, gateCleared, ThothRecord.getInstance().relics().size(),
                bolts, ults);
    }
}
