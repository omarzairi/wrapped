package com.wrapped.boss;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossDefeated;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.BossPhaseChanged;
import com.wrapped.world.Arena;

import java.util.List;

/** State pattern context for a boss fight: the current {@link BossPhase} picks the {@link AttackPattern}s it runs. */
public final class Boss implements Enemy {
    private static final float WALK_SPEED = 120, KEEP_DISTANCE = 380, FLASH_TIME = 0.1f, ENTRANCE_TIME = 1.0f;

    private final String name;
    private final int maxHp;
    private final Arena arena;
    private final RandomXS128 random;
    private final EventBus events;
    private final BossBody body = new BossBody();
    private final Hazards hazards = new Hazards();
    private String epithet = "";
    private BossPhase phase;
    private AttackPattern currentAttack;
    private int hp, nextAttack;
    private float heroX, idleTimer, flash, time, entranceTimer;

    /** A boss standing on the arena's floor. */
    public Boss(String name, int maxHp, float x, Arena arena, BossPhase first, RandomXS128 random, EventBus events) {
        this(name, maxHp, x, arena.floorY(), arena, first, random, events);
    }

    /** A boss standing at (x, y): rooms have no single floor, so the room says where his feet are. */
    public Boss(String name, int maxHp, float x, float y, Arena arena, BossPhase first, RandomXS128 random, EventBus events) {
        this.name = name;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.arena = arena;
        this.random = random;
        this.events = events;
        body.x = x;
        body.y = y;
        body.setBounds(arena.minX(), arena.maxX());
        heroX = x;
        enterPhase(first);
    }

    private void enterPhase(BossPhase next) {
        phase = next;
        body.speedMultiplier = next.speedMultiplier();
        nextAttack = random.nextInt(next.attacks().size());
        idleTimer = next.idleGap();
    }

    /** Starts the boss hidden under the water at x; it rises after a moment, untouchable until then. */
    public void beginEntrance(float x) {
        body.x = x;
        body.moveBy(0);
        body.submerged = true;
        entranceTimer = ENTRANCE_TIME;
    }

    @Override
    public void track(float heroX, float heroY) {
        this.heroX = heroX;
        body.heroY = heroY;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        time += dt;
        hazards.update(dt, arena, heroX);
        if (!isAlive()) return;
        if (entranceTimer > 0) {
            entranceTimer -= dt;
            if (entranceTimer <= 0) endAttack();
            return;
        }
        if (currentAttack != null) {
            if (currentAttack.update(body, heroX, dt, hazards)) endAttack();
            return;
        }
        float dx = heroX - body.x;
        body.face(heroX);
        if (!body.rooted && Math.abs(dx) > KEEP_DISTANCE) {
            body.vx = Math.signum(dx) * WALK_SPEED;
            body.moveBy(body.vx * dt);
        } else {
            body.vx = 0;
        }
        idleTimer -= dt;
        if (idleTimer <= 0) {
            currentAttack = phase.attacks().get(nextAttack);
            nextAttack = (nextAttack + 1) % phase.attacks().size();
            currentAttack.start(body, heroX);
            events.publish(new BossAttackStarted(currentAttack.name(), body.x, body.y));
        }
    }

    private void endAttack() {
        currentAttack = null;
        body.vx = 0;
        body.submerged = false;
        idleTimer = phase.idleGap();
    }

    @Override
    public boolean takeHit(int damage, int fromFacing) {
        if (!isAlive() || body.submerged) return false;
        hp = Math.max(0, hp - damage);
        flash = FLASH_TIME;
        events.publish(new BossHit(hp, maxHp));
        if (hp == 0) {
            endAttack();
            hazards.clear();
            events.publish(new BossDefeated(name));
            return true;
        }
        BossPhase next = phase.next(hp, maxHp);
        while (next != phase) {
            enterPhase(next);
            endAttack();
            events.publish(new BossPhaseChanged(next.id()));
            next = phase.next(hp, maxHp);
        }
        return false;
    }

    /** Fills out with the live attack's hitbox; false when no attack can hurt right now. */
    public boolean attackHitbox(Rectangle out) {
        return isAlive() && currentAttack != null && currentAttack.hitbox(body, out);
    }

    public int attackDamage() {
        return currentAttack == null ? 0 : currentAttack.damage();
    }

    @Override
    public Hazards hazards() {
        return hazards;
    }

    /** Minions this boss has called since the last time; the room makes them. */
    public List<Summon> takeSummons() {
        return body.takeSummons();
    }

    public BossPhase phase() {
        return phase;
    }

    public AttackPattern currentAttack() {
        return currentAttack;
    }

    public BossBody body() {
        return body;
    }

    public String name() {
        return name;
    }

    /** Gives the boss the title shown under his name ("THE DROWNED JAW"); returns him, for building. */
    public Boss titled(String epithet) {
        this.epithet = epithet == null ? "" : epithet;
        return this;
    }

    /** His title, or empty for none. */
    public String epithet() {
        return epithet;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public float time() {
        return time;
    }

    @Override
    public float x() {
        return body.x;
    }

    @Override
    public float y() {
        return body.y;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public boolean isTangible() {
        return isAlive() && !body.submerged;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return body.box(out);
    }

    @Override
    public int contactDamage() {
        return 1;
    }

    @Override
    public float flash() {
        return flash;
    }
}
