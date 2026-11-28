package com.wrapped.hero;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.combat.Slash;
import com.wrapped.combat.SlashKind;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroBlocked;
import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroHealed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.HeroStateChanged;
import com.wrapped.events.Events.HeroStepped;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.record.ThothRecord;
import com.wrapped.spell.Projectiles;
import com.wrapped.world.Arena;
import com.wrapped.world.Body;
import com.wrapped.world.Physics;

import static com.wrapped.hero.HeroTuning.AIR_ACCEL;
import static com.wrapped.hero.HeroTuning.HURT_KNOCKBACK_X;
import static com.wrapped.hero.HeroTuning.HURT_KNOCKBACK_Y;
import static com.wrapped.hero.HeroTuning.INVULNERABLE_AFTER_HURT;
import static com.wrapped.hero.HeroTuning.KA_HITS_PER_CHARGE;
import static com.wrapped.hero.HeroTuning.MAX_KA;
import static com.wrapped.hero.HeroTuning.FALL_GRAVITY_MULTIPLIER;
import static com.wrapped.hero.HeroTuning.GRAVITY;
import static com.wrapped.hero.HeroTuning.GROUND_ACCEL;
import static com.wrapped.hero.HeroTuning.GROUND_DECEL;
import static com.wrapped.hero.HeroTuning.HALF_WIDTH;
import static com.wrapped.hero.HeroTuning.HEIGHT;
import static com.wrapped.hero.HeroTuning.MAX_FALL_SPEED;
import static com.wrapped.hero.HeroTuning.POGO_VELOCITY;
import static com.wrapped.hero.HeroTuning.RECOIL_AIR;
import static com.wrapped.hero.HeroTuning.RECOIL_GROUND;
import static com.wrapped.hero.HeroTuning.RUN_SPEED;
import static com.wrapped.hero.HeroTuning.STEP_DISTANCE;

/** State pattern context: owns the body, health and timers, and delegates each frame to the current {@link HeroState}. */
public final class Hero {
    private final EventBus events;
    private final float spawnX;
    private Arena arena;
    private final Body body = new Body();
    private final Projectiles projectiles;
    private final SunMeter sun;
    private HeroState state;
    private HeroStats stats = new BaseHeroStats();
    private RandomXS128 random = new RandomXS128();
    private int facing = 1;
    private int health = stats.maxHealth();
    private int kaCharges = MAX_KA, kaHits, hitsTowardHeal;
    private float time, timeSinceGrounded, stepDistance, accelY;
    private boolean jumpConsumed, jumpCutArmed, airDashUsed;
    private float dashCooldown, invulnerableTimer, jumpBuffer, wind;
    private Slash activeSlash;

    public Hero(EventBus events, Arena arena, float spawnX) {
        this.events = events;
        this.arena = arena;
        this.spawnX = spawnX;
        this.projectiles = new Projectiles(arena, events);
        this.sun = new SunMeter(events);
        sun.listenTo();
        body.halfWidth = HALF_WIDTH;
        body.height = HEIGHT;
        placeAtSpawn();
        state = new KaState();
        state.enter(this);
    }

    private void placeAtSpawn() {
        body.x = spawnX;
        body.y = arena.floorY();
        body.vx = body.vy = 0;
        body.grounded = true;
    }

    public void update(HeroInput input, float dt) {
        if (dt <= 0) return;
        time += dt;
        dashCooldown -= dt;
        invulnerableTimer -= dt;
        jumpBuffer -= dt;
        state.update(this, input, dt);
    }

    /** Takes a hit unless dead, invulnerable, dashing or blocked by a relic. Returns true when the hit landed. */
    public boolean hurt(int damage, float sourceX) {
        if (invulnerableTimer > 0 || state.blocksDamage() || ThothRecord.getInstance().isDemoInvincible()) return false;
        if (random.nextFloat() < stats.blockChance()) {
            invulnerableTimer = INVULNERABLE_AFTER_HURT;
            events.publish(new HeroBlocked(body.x, body.y));
            return false;
        }
        health = Math.max(0, health - damage);
        invulnerableTimer = INVULNERABLE_AFTER_HURT;
        boolean knockedBack = health == 0 || !state.resistsKnockback();
        if (knockedBack) {
            float away = body.x == sourceX ? -facing : Math.signum(body.x - sourceX);
            body.vx = away * HURT_KNOCKBACK_X;
            body.vy = HURT_KNOCKBACK_Y;
            body.grounded = false;
        }
        events.publish(new HeroHurt(damage, health, body.x, body.y));
        if (health == 0) {
            events.publish(new HeroDied(body.x, body.y));
            changeState(new DeadState());
        } else if (knockedBack) {
            changeState(new BaState());
        }
        return true;
    }

    /**
     * Loses ankhs to a fall into the void: no knockback, no block, and dashing does not dodge it; only demo mode is
     * spared. The usual moment of untouchability follows; losing the last ankh kills him.
     */
    public void hurtByFall(int damage) {
        if (isDead() || ThothRecord.getInstance().isDemoInvincible()) return;
        health = Math.max(0, health - damage);
        invulnerableTimer = INVULNERABLE_AFTER_HURT;
        events.publish(new HeroHurt(damage, health, body.x, body.y));
        if (health == 0) {
            events.publish(new HeroDied(body.x, body.y));
            changeState(new DeadState());
        }
    }

    /** Respawns at this arena's spawn point (the single-room gates). */
    public void respawn() {
        respawnAt(arena, spawnX, arena.floorY());
    }

    /** Respawns, fully healed and back in Ka, at (x, y) in the given arena. */
    public void respawnAt(Arena arena, float x, float y) {
        this.arena = arena;
        projectiles.reset(arena);
        health = stats.maxHealth();
        kaCharges = MAX_KA;
        kaHits = 0;
        invulnerableTimer = 0;
        dashCooldown = 0;
        airDashUsed = false;
        activeSlash = null;
        body.x = x;
        body.y = y;
        body.vx = body.vy = 0;
        body.grounded = arena.groundBelow(x, y) >= y - 0.01f;
        changeState(new KaState());
        events.publish(new HeroRespawned(body.x, body.y));
    }

    /**
     * Moves the prince into another room at (x, y), keeping his speed so a run or a fall carries through the door.
     * Spells in flight stay behind, and the current form re-anchors itself to the new room.
     */
    public void enterRoom(Arena arena, float x, float y) {
        this.arena = arena;
        projectiles.reset(arena);
        body.x = x;
        body.y = y;
        body.grounded = false;
        state.onArenaChanged(this);
    }

    /** Remembers a jump press for a short window so it still fires if pressed slightly early (before landing or during a dash). */
    public void bufferJump() {
        jumpBuffer = HeroTuning.JUMP_BUFFER;
    }

    public boolean jumpBuffered() {
        return jumpBuffer > 0;
    }

    public void clearJumpBuffer() {
        jumpBuffer = 0;
    }

    public boolean isInvulnerable() {
        return invulnerableTimer > 0 || state.blocksDamage();
    }

    public boolean canDash() {
        return dashCooldown <= 0 && (body.grounded || !airDashUsed);
    }

    public void startDashCooldown() {
        dashCooldown = stats.dashCooldown();
        if (!body.grounded) airDashUsed = true;
    }

    public void changeState(HeroState next) {
        String from = state.id();
        state.exit(this);
        state = next;
        events.publish(new HeroStateChanged(from, next.id()));
        next.enter(this);
    }

    public HeroState state() {
        return state;
    }

    public Body body() {
        return body;
    }

    /** Everything the prince has fired that is still flying; the game loop moves them and combat resolves their hits. */
    public Projectiles projectiles() {
        return projectiles;
    }

    /** The Sun meter for the Akh ultimate; kept across respawns. */
    public SunMeter sun() {
        return sun;
    }

    public int facing() {
        return facing;
    }

    public void setFacing(int facing) {
        this.facing = facing < 0 ? -1 : 1;
    }

    public boolean grounded() {
        return body.grounded;
    }

    public int health() {
        return health;
    }

    public HeroStats stats() {
        return stats;
    }

    /** Full health and every Ka charge back, as resting at a shrine gives. */
    public void refresh() {
        health = stats.maxHealth();
        kaCharges = MAX_KA;
        kaHits = 0;
    }

    /**
     * Any blow of his that lands (a slash, a pogo, a bolt, a ray of the Akh): with a relic that heals on hits, every
     * so many of them give back an ankh.
     */
    public void onHitLanded() {
        int every = stats.healEveryHits();
        if (every <= 0) return;
        if (++hitsTowardHeal >= every) {
            hitsTowardHeal = 0;
            heal(1);
        }
    }

    /** Restores health, never past the maximum. */
    public void heal(int amount) {
        int before = health;
        health = Math.min(stats.maxHealth(), health + amount);
        if (health > before) events.publish(new HeroHealed(health - before, health, body.x, body.y));
    }

    /** Swaps in decorated stats (a relic was gained); current health is capped at the new maximum. */
    public void setStats(HeroStats stats) {
        this.stats = stats;
        health = Math.min(health, stats.maxHealth());
    }

    /** Seeds the block roll so runs are reproducible. */
    public void setRandom(RandomXS128 random) {
        this.random = random;
    }

    public boolean isDead() {
        return state.form() == HeroForm.DEAD;
    }

    public float time() {
        return time;
    }

    public EventBus events() {
        return events;
    }

    public Arena arena() {
        return arena;
    }

    public Rectangle bodyBox(Rectangle out) {
        return body.box(out);
    }

    /** Registers this frame's gravity; it is integrated exactly in {@link #moveAndCollide} so jump height ignores frame rate. */
    public void applyGravity(float dt) {
        accelY = body.vy < 0 ? -GRAVITY * FALL_GRAVITY_MULTIPLIER : -GRAVITY;
    }

    public void runToward(int dir, float dt) {
        float target = dir * RUN_SPEED;
        float rate = !body.grounded ? AIR_ACCEL : dir != 0 ? GROUND_ACCEL : GROUND_DECEL;
        float step = rate * dt;
        body.vx = body.vx < target ? Math.min(body.vx + step, target) : Math.max(body.vx - step, target);
    }

    public void jump(float velocity) {
        body.vy = velocity;
        body.grounded = false;
        jumpConsumed = true;
        jumpCutArmed = true;
        events.publish(new HeroJumped(body.x, body.y));
    }

    /** The sandstorm push on him this frame in px/s (0 in still air); the room sets it before each update. */
    public void setWind(float push) {
        wind = push;
    }

    public float wind() {
        return wind;
    }

    public void moveAndCollide(float dt) {
        float startVy = body.vy;
        float endVy = startVy + accelY * dt;
        accelY = 0;
        float prevX = body.x;
        body.vy = (startVy + endVy) / 2;
        float ownVx = body.vx, push = state.ignoresWind() ? 0 : wind;
        body.vx = ownVx + push;
        boolean landed = Physics.move(body, arena, dt);
        boolean blocked = body.vx == 0 && ownVx + push != 0;
        body.vx = blocked ? 0 : ownVx;
        if (!body.grounded) body.vy = Math.max(endVy, -MAX_FALL_SPEED);

        if (landed) {
            jumpCutArmed = false;
            airDashUsed = false;
            events.publish(new HeroLanded(body.x, body.y, Math.min(1f, -endVy / 1400f)));
        }
        if (body.grounded) {
            timeSinceGrounded = 0;
            jumpConsumed = false;
            stepDistance += Math.abs(body.x - prevX);
            while (stepDistance >= STEP_DISTANCE) {
                stepDistance -= STEP_DISTANCE;
                events.publish(new HeroStepped(body.x, body.y, facing));
            }
        } else {
            timeSinceGrounded += dt;
        }
    }

    public float timeSinceGrounded() {
        return timeSinceGrounded;
    }

    public boolean jumpConsumed() {
        return jumpConsumed;
    }

    public void consumeJump() {
        jumpConsumed = true;
    }

    public Slash activeSlash() {
        return activeSlash;
    }

    void setActiveSlash(Slash slash) {
        this.activeSlash = slash;
    }

    /** Fills out with the area the current slash can hit; false when no slash is in its strike window. */
    public boolean slashHitbox(Rectangle out) {
        if (activeSlash == null || !activeSlash.isStriking()) return false;
        if (activeSlash.kind() == SlashKind.DOWNWARD) {
            out.set(body.x - 60, body.y - 110, 120, 130);
        } else {
            float reach = 175;
            out.set(facing > 0 ? body.x : body.x - reach, body.y + 10, reach, 160);
        }
        return true;
    }

    /** Ka charges left for the Scarab Bolt. */
    public int kaCharges() {
        return kaCharges;
    }

    /** Spends one Ka charge; false (and nothing spent) when there is none. */
    public boolean spendKa() {
        if (kaCharges <= 0) return false;
        kaCharges--;
        return true;
    }

    /**
     * Called when a slash connects: a down-slash bounces the hero up (pogo), other slashes push him back.
     * Every few melee hits refill a Ka charge; hits made while full are not banked.
     */
    public void onSlashLanded(SlashKind kind) {
        onHitLanded();
        if (kaCharges < MAX_KA && ++kaHits >= KA_HITS_PER_CHARGE) {
            kaHits = 0;
            kaCharges++;
        }
        if (kind == SlashKind.DOWNWARD) {
            body.vy = POGO_VELOCITY;
            body.grounded = false;
            jumpCutArmed = false;
        } else {
            body.vx = -facing * (body.grounded ? RECOIL_GROUND : RECOIL_AIR);
            if (!body.grounded) body.vy = Math.max(body.vy, 140);
        }
    }

    /** Called when a slash rings off a shield: he is pushed back as from any hit, but it earns no Ka and no healing. */
    public void onSlashBlocked() {
        body.vx = -facing * (body.grounded ? RECOIL_GROUND : RECOIL_AIR);
        if (!body.grounded) body.vy = Math.max(body.vy, 140);
    }

    boolean jumpCutArmed() {
        return jumpCutArmed;
    }

    void disarmJumpCut() {
        jumpCutArmed = false;
    }
}
