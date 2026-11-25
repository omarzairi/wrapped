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

    /** The prince sits this far below the screen centre; falling fast looks further down, a hop inside the dead zone not at all. */
    private static final float VIEW_OFFSET_Y = 140, DEAD_ZONE_Y = 50, FOLLOW_RATE_Y = 5;
    private static final float FALL_LOOK = 160, FALL_LOOK_FROM = 700, FALL_LOOK_RANGE = 600;

    private final float viewW, viewH;
    private float worldW, worldH, x, y, trauma, time, shakeX, shakeY;

    public CameraRig(float viewW, float viewH, float worldW) {
        this.viewW = viewW;
        this.viewH = viewH;
        this.worldW = worldW;
        this.worldH = viewH;
        this.x = viewW / 2;
        this.y = viewH / 2;
    }

    /** Sets the room the camera must stay inside. */
    public void setWorld(float width, float height) {
        worldW = width;
        worldH = height;
    }

    /** Frames the prince at (heroX, heroY) at once, as on arriving in a room. */
    public void snapTo(float heroX, float heroY) {
        x = clampX(heroX);
        y = clampY(heroY + VIEW_OFFSET_Y);
    }

    private float clampX(float value) {
        return MathUtils.clamp(value, viewW / 2, Math.max(viewW / 2, worldW - viewW / 2));
    }

    private float clampY(float value) {
        return MathUtils.clamp(value, viewH / 2, Math.max(viewH / 2, worldH - viewH / 2));
    }

    public void raiseTrauma(float level) {
        trauma = Math.max(trauma, Math.min(1, level));
    }

    public float trauma() {
        return trauma;
    }

    public void update(float realDt, float heroX, float heroY, int facing, float heroVx, float heroVy) {
        time += realDt;
        float target = heroX + facing * LOOKAHEAD + heroVx * VELOCITY_LEAD;
        x += (target - x) * (1 - (float) Math.exp(-FOLLOW_RATE * realDt));
        x = clampX(x);
        float fallLook = heroVy < -FALL_LOOK_FROM ? FALL_LOOK * Math.min(1, (-heroVy - FALL_LOOK_FROM) / FALL_LOOK_RANGE) : 0;
        float offset = heroY + VIEW_OFFSET_Y - fallLook - y;
        if (Math.abs(offset) > DEAD_ZONE_Y) {
            float beyond = offset - Math.signum(offset) * DEAD_ZONE_Y;
            y += beyond * (1 - (float) Math.exp(-FOLLOW_RATE_Y * realDt));
        }
        y = clampY(y);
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

    public float y() {
        return y;
    }

    public float shakeX() {
        return shakeX;
    }

    public float shakeY() {
        return shakeY;
    }

    public void apply(OrthographicCamera cam) {
        cam.position.set(x + shakeX, y + shakeY, 0);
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
