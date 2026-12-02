# WRAPPED: W7b (Sound and music) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** The game has no sound at all; give it sound effects for every moment of play and a music track per region, for boss fights, the title and the ending, with a mute key.

**Why:** the user, 2026-12-02: "continue add sounds and all". The original spec asks for audio from CC0 sources; downloads need the user's approval, so every sound is synthesized instead by a generator in the repo (original, license-free, reproducible).

**Spec:** `docs/superpowers/specs/2026-11-24-wrapped-game-design.md` (M5 polish: audio; the Observer bus lets audio listen without touching gameplay).

## Global Constraints
- Every earlier constraint holds. Audio is another Observer on the EventBus: gameplay code never calls audio.
- Sounds live in `assets/audio/sfx/*.wav` and `assets/audio/music/*.wav`, made by `tools/make_sounds.py` (numpy + scipy); mono, 22050 Hz for music to keep the assets small.
- The game runs silently when a file or the audio device is missing.

## Tasks
### Task 1: The sound generator and its sounds
- `tools/make_sounds.py`: plucked oud and harp (Karplus-Strong), pads, darbuka, gongs, wind, impacts; writes ~30 effects and 8 loops: title, nile (Sobek), desert (Seth), hall (Anubis), void (Apep), boss, final (Apep's fight), ending.

### Task 2: SoundBoard and MusicDirector
- `audio/AudioOut` (play a sound, play a track, mute), `audio/SoundBoard` (event to sound, with a little pitch variety), `audio/MusicDirector` (region, boss fight, title, ending to track), `audio/GdxAudio` (LibGDX Sound and Music, crossfades, silent when missing).
- Tests: every gameplay event that should sound does; tracks per region and fight; every sound and track named exists in the assets.

### Task 3: Wiring and mute
- WrappedGame owns one GdxAudio; the title, levels, world and ending screens choose their music; the world screen's bus feeds the SoundBoard; M toggles mute (and the pause menu shows SOUND ON/OFF).

### Task 4: Review, merge, push.
