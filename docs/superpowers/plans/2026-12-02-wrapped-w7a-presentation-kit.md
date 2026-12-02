# WRAPPED: W7a (Presentation kit) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** Everything the six-minute presentation needs: demo hotkeys to show any boss without skill, a walkthrough doc per design pattern for the two presenters, and the five minors the W6 review left.

**Why:** the user, 2026-12-02: "continue plz", after the recommendation "pattern docs and demo hotkeys next". Every decision here is the implementer's under the user's standing delegation.

**Spec:** `docs/superpowers/specs/2026-11-24-wrapped-game-design.md` (demo mode: jump straight to any boss, invincibility toggle; one walkthrough doc per pattern in `docs/patterns/<pattern>.md`: the problem it solves, the classes, a small diagram, where to look) and `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` §3 (demo mode also jumps to any room).

## Global Constraints
- Every earlier constraint holds (commit style without trailers, gradle through PowerShell, TDD for logic, m2 autoplay unchanged, Typography for text).
- Demo keys never fire during autoplays and never change a saved journey's progress.

## Tasks
### Task 1: Demo hotkeys
- `debug/DemoKeys`: F1 toggles invincibility, F2 fills the sun meter, F3 heals to full, F5–F8 jump to the boss rooms of Sobek, Seth, Anubis and Apep (the relics in the run record stay wrapped). A DEMO badge shows while invincibility is on.
- Tests: each key's action, every jump target is a real boss room of its region, a jump keeps the relics.

### Task 2: Pattern walkthrough docs
- `docs/patterns/` one file per pattern (Singleton, State, Strategy, Template Method, Observer, Composite, Decorator, Abstract Factory, Memento) plus `README.md` index with who presents what and how to show each in the game.
- Test: every source path a doc cites exists.

### Task 3: W6 deferred minors
- The ending countdown waits while paused; Apep's rising gaps clear his whole body; CoilShift keeps him inside his walls; the level card says RELIC WRAPPED only once the region's bosses are beaten; the control hint reads WASD/ZQSD.

### Task 4: Final review, merge, push.
