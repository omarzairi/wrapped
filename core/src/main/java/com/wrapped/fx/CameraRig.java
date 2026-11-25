package com.wrapped.fx;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.HitKind;

/** Smooth follow camera with trauma-based screen shake (shake grows with trauma squared). */
public final class CameraRig {
    private static final float FOLLOW_RATE = 6, LOOKAHEAD = 90, VELOCITY_LEAD = 0.12f, TRAUMA_DECAY = 1.7f;
    private static final float SHAKE_X = 18, SHAKE_Y = 14;

    private final float viewW, viewH, worldW;
    private float x, trauma, time, shakeX, shakeY;

    public CameraRig(float viewW, float viewH, float worldW) {
        this.viewW = viewW;
        this.viewH = viewH;
        this.worldW = worldW;
        this.x = viewW / 2;
    }

    public void raiseTrauma(float level) {
        trauma = Math.max(trauma, Math.min(1, level));
    }

    public float trauma() {
        return trauma;
    }

    public void update(float realDt, float heroX, int facing, float heroVx) {
        time += realDt;
        float target = heroX + facing * LOOKAHEAD + heroVx * VELOCITY_LEAD;
        x += (target - x) * (1 - (float) Math.exp(-FOLLOW_RATE * realDt));
        x = MathUtils.clamp(x, viewW / 2, worldW - viewW / 2);
        trauma = Math.max(0, trauma - TRAUMA_DECAY * realDt);
        float s = trauma * trauma;
        shakeX = SHAKE_X * s * noise(time * 41f);
        shakeY = SHAKE_Y * s * noise(time * 37f + 11);
    }

    private static float noise(float t) {
        return Noise.wave(t);
    }

    public float x() {
        return x;
    }

    public float shakeX() {
        return shakeX;
    }

    public float shakeY() {
        return shakeY;
    }

    public void apply(OrthographicCamera cam) {
        cam.position.set(x + shakeX, viewH / 2 + shakeY, 0);
        cam.update();
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(EnemyHit.class, e -> raiseTrauma(e.kind() == HitKind.SUN ? 0.15f : 0.45f));
        bus.subscribe(SpellBurst.class, e -> raiseTrauma(0.35f));
        bus.subscribe(AkhAwakened.class, e -> raiseTrauma(0.5f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> raiseTrauma(0.95f));
        bus.subscribe(HeroHurt.class, e -> raiseTrauma(0.6f));
        bus.subscribe(HeroLanded.class, e -> raiseTrauma(0.15f * e.impact()));
        bus.subscribe(HeroDashed.class, e -> raiseTrauma(0.18f));
        bus.subscribe(SlashStruck.class, e -> raiseTrauma(0.12f));
    }
}
