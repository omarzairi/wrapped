package com.wrapped.hero;

/** Feel numbers for the mummy prince (world units = virtual pixels, seconds). Starting values come from the approved spike. */
public final class HeroTuning {
    public static final float RUN_SPEED = 430, GROUND_ACCEL = 3800, GROUND_DECEL = 4600, AIR_ACCEL = 2600;
    public static final float GRAVITY = 2700, FALL_GRAVITY_MULTIPLIER = 1.3f, MAX_FALL_SPEED = 1500;
    public static final float JUMP_VELOCITY = 1020, JUMP_CUT_MULTIPLIER = 0.5f, COYOTE_TIME = 0.10f, JUMP_BUFFER = 0.12f;
    public static final float STEP_DISTANCE = 70, HALF_WIDTH = 26, HEIGHT = 150;
    public static final float DASH_SPEED = 1150, DASH_TIME = 0.17f, DASH_COOLDOWN = 0.42f, DASH_EXIT_SPEED_FACTOR = 0.8f;
    public static final float SLASH_WINDUP = 0.06f, SLASH_STRIKE = 0.07f, SLASH_RECOVER = 0.17f, SLASH_CHAIN_AFTER = 0.08f;
    public static final float COMBO_WINDOW = 0.5f;
    public static final float SLASH_LUNGE_GROUND = 170, SLASH_LUNGE_AIR = 60, POGO_VELOCITY = 900;
    public static final float RECOIL_GROUND = 260, RECOIL_AIR = 160;
    public static final int MAX_HEALTH = 5;
    public static final int MAX_KA = 3, KA_HITS_PER_CHARGE = 2;
    /** The bolt leaves at hand height so it meets ground minions as well as Sobek. */
    public static final float BOLT_RECOIL = 120, BOLT_OFFSET_X = 50, BOLT_OFFSET_Y = 55;
    public static final float AKH_AWAKEN = 0.6f, AKH_RADIANT = 6.0f, AKH_FINISHER = 1.0f;
    public static final float AKH_HOVER = 70, AKH_HOVER_BOB = 8, AKH_HOVER_STIFFNESS = 10, AKH_SPEED_FACTOR = 0.8f;
    /** Sun bolts fire at the melee slash rate: the ult buys range and safety, not a damage multiplier. */
    public static final float AKH_BOLT_EVERY = 0.3f, AKH_LANCE_EVERY = 1.2f, AKH_BOLT_SPREAD = 0.22f, AKH_CHEST_Y = 95;
    public static final float HURT_STUN = 0.4f, INVULNERABLE_AFTER_HURT = 1.0f, HURT_KNOCKBACK_X = 380, HURT_KNOCKBACK_Y = 420;

    private HeroTuning() {
    }
}
