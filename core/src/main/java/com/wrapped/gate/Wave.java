package com.wrapped.gate;

import com.wrapped.enemy.Enemy;

import java.util.List;
import java.util.function.Supplier;

/** One wave of minions; each supplier makes a fresh enemy so a wave can be replayed after the hero dies. */
public record Wave(List<Supplier<Enemy>> spawns) {
}
