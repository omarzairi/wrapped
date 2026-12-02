"""Synthesizes every sound of WRAPPED: effects into assets/audio/sfx, music loops into assets/audio/music.

Nothing is downloaded or sampled: plucked oud and harp, pads, darbuka, gongs, bells, wind and impacts are all built
from sines, filtered noise and envelopes, so the sounds are original and can be remade at any time.
The music uses the Hijaz mode on D (D Eb F# G A Bb C), the sound most people hear as Egyptian.

Usage: python tools/make_sounds.py   (needs numpy and scipy)
"""
import os

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, fftconvolve, lfilter

SFX_RATE, MUSIC_RATE = 44100, 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets', 'audio')
HIJAZ = [0, 1, 4, 5, 7, 8, 10]
D4 = 293.66


def note(degree, octave=0, base=D4):
    """Frequency of a Hijaz scale degree (0..6, wrapping) shifted by octaves."""
    octave += degree // 7
    return base * 2 ** ((HIJAZ[degree % 7] + 12 * octave) / 12)


def time(dur, sr):
    return np.arange(int(dur * sr)) / sr


def env(n, attack, release, sr):
    e = np.ones(n)
    a, r = max(1, int(attack * sr)), max(1, int(release * sr))
    e[:a] = np.linspace(0, 1, a)
    e[-r:] *= np.linspace(1, 0, r)
    return e


def decay(dur, rate, sr):
    return np.exp(-time(dur, sr) * rate)


def filt(x, kind, freq, sr, order=2):
    nyq = sr / 2
    if kind == 'band':
        b, a = butter(order, [max(20, freq[0]) / nyq, min(nyq * 0.99, freq[1]) / nyq], btype='band')
    else:
        b, a = butter(order, min(nyq * 0.99, freq) / nyq, btype=kind)
    return lfilter(b, a, x)


def noise(dur, sr, rng):
    return rng.uniform(-1, 1, int(dur * sr))


def sweep_noise(dur, f0, f1, sr, rng, width=0.6):
    """Noise through a band that glides from f0 to f1, in short overlapping blocks."""
    x, out, block = noise(dur, sr, rng), np.zeros(int(dur * sr)), 512
    for i in range(0, len(x), block):
        k = i / max(1, len(x) - 1)
        f = f0 + (f1 - f0) * k
        seg = filt(x[max(0, i - block):i + block], 'band', (f * (1 - width / 2), f * (1 + width / 2)), sr)
        out[i:i + block] = seg[-len(out[i:i + block]):] if i else seg[:len(out[i:i + block])]
    return out


def glide(f0, f1, dur, sr, shape=1.0):
    t = time(dur, sr)
    f = f0 + (f1 - f0) * (t / dur) ** shape
    return np.sin(2 * np.pi * np.cumsum(f) / sr)


def pluck(freq, dur, sr, bright=1.0, rng=None):
    """An oud or harp string: harmonics that fade faster the higher they are, and a breath of noise on the attack."""
    t, out = time(dur, sr), np.zeros(int(dur * sr))
    for k in range(1, 11):
        out += np.sin(2 * np.pi * freq * k * (1 + 0.0007 * k * k) * t) / k ** (1.4 - 0.3 * bright) * np.exp(-t * (2.2 + 1.3 * k / bright))
    if rng is not None:
        n = min(len(out), int(0.012 * sr))
        out[:n] += filt(rng.uniform(-1, 1, n), 'high', 1500, sr) * 0.3
    return out * env(len(out), 0.002, 0.05, sr)


def bell(freq, dur, sr, decay_rate=2.5):
    t, out = time(dur, sr), np.zeros(int(dur * sr))
    for ratio, amp in ((1, 1), (2.76, 0.5), (5.4, 0.25), (8.9, 0.12)):
        out += amp * np.sin(2 * np.pi * freq * ratio * t) * np.exp(-t * decay_rate * ratio ** 0.6)
    return out * env(len(out), 0.002, 0.1, sr)


def gong(freq, dur, sr):
    t, out = time(dur, sr), np.zeros(int(dur * sr))
    for ratio, amp in ((1, 1), (1.48, 0.7), (2.1, 0.5), (2.72, 0.35), (3.4, 0.25), (4.9, 0.12)):
        f = freq * ratio * (1 - 0.01 * np.exp(-t * 2))
        out += amp * np.sin(2 * np.pi * np.cumsum(f) / sr) * np.exp(-t * (0.6 + 0.35 * ratio))
    return out * env(len(out), 0.004, 0.3, sr)


def saw(freq, dur, sr, vibrato=0.0):
    t = time(dur, sr)
    f = freq * (1 + vibrato * np.sin(2 * np.pi * 5.2 * t))
    phase = np.cumsum(f) / sr
    return 2 * (phase - np.floor(phase + 0.5))


def pad(freqs, dur, sr, cutoff=900, attack=1.2, release=1.5, detune=0.004):
    out = np.zeros(int(dur * sr))
    for f in freqs:
        for d in (-detune, 0, detune):
            out += saw(f * (1 + d), dur, sr, vibrato=0.002)
    out = filt(out, 'low', cutoff, sr) / (3 * len(freqs))
    return out * env(len(out), attack, release, sr)


def doum(sr, rng):
    t = time(0.4, sr)
    body = np.sin(2 * np.pi * np.cumsum(95 * np.exp(-t * 6) + 55) / sr) * np.exp(-t * 9)
    return body + filt(noise(0.4, sr, rng), 'low', 300, sr) * np.exp(-t * 30) * 0.4


def tek(sr, rng, soft=1.0):
    t = time(0.08, sr)
    click = filt(noise(0.08, sr, rng), 'high', 2500, sr) * np.exp(-t * 70)
    ring = np.sin(2 * np.pi * 620 * t) * np.exp(-t * 45) * 0.4
    return (click + ring) * soft


def reverb(x, sr, seconds=1.6, wet=0.35, rng=None):
    rng = rng or np.random.default_rng(7)
    ir = rng.uniform(-1, 1, int(seconds * sr)) * np.exp(-time(seconds, sr) * 5.5 / seconds)
    ir = filt(ir, 'low', 5000, sr)
    tail = fftconvolve(x, ir)
    tail /= np.max(np.abs(tail)) + 1e-9
    dry = np.concatenate([x, np.zeros(len(tail) - len(x))])
    return (1 - wet) * dry / (np.max(np.abs(dry)) + 1e-9) + wet * tail


def mix(track, sound, at, sr, gain=1.0):
    i = int(at * sr)
    if i >= len(track):
        return
    n = min(len(sound), len(track) - i)
    track[i:i + n] += sound[:n] * gain


def save(path, x, sr, peak=0.9):
    x = np.asarray(x, dtype=np.float64)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    fade = min(len(x) // 4, int(0.005 * sr))
    if fade:
        x[-fade:] *= np.linspace(1, 0, fade)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    wavfile.write(path, sr, (x * 32767).astype(np.int16))


def loop(x, sr, overlap=2.0):
    """Makes a seamless loop: the last seconds fade into the first."""
    n = int(overlap * sr)
    head, body, tail = x[:n], x[n:-n], x[-n:]
    k = np.linspace(0, 1, n)
    return np.concatenate([tail * (1 - k) + head * k, body])


# ---------------------------------------------------------------- effects

def effects():
    sr, rng = SFX_RATE, np.random.default_rng(11)
    fx = {}
    fx['jump'] = sweep_noise(0.16, 300, 1000, sr, rng) * env(int(0.16 * sr), 0.01, 0.08, sr)
    fx['land'] = (np.sin(2 * np.pi * 80 * time(0.14, sr)) + filt(noise(0.14, sr, rng), 'low', 500, sr) * 0.6) * decay(0.14, 28, sr)
    fx['step'] = filt(noise(0.05, sr, rng), 'band', (1800, 5000), sr) * decay(0.05, 70, sr)
    fx['dash'] = sweep_noise(0.26, 1400, 300, sr, rng) * env(int(0.26 * sr), 0.02, 0.12, sr)
    swish = sweep_noise(0.18, 2600, 700, sr, rng, 0.8) * env(int(0.18 * sr), 0.005, 0.1, sr)
    fx['slash'] = swish + np.sin(2 * np.pi * 1900 * time(0.18, sr)) * decay(0.18, 30, sr) * 0.15
    fx['strike'] = (filt(noise(0.15, sr, rng), 'band', (300, 3000), sr) * decay(0.15, 30, sr)
                    + np.sin(2 * np.pi * 140 * time(0.15, sr)) * decay(0.15, 25, sr))
    fx['kill'] = fx['strike'] + filt(noise(0.35, sr, rng), 'band', (500, 4000), sr)[:len(fx['strike'])] * 0.4 \
        + np.sin(2 * np.pi * np.cumsum(np.linspace(700, 200, len(fx['strike']))) / sr) * decay(0.15, 12, sr) * 0.4
    fx['block'] = sum(np.sin(2 * np.pi * f * time(0.45, sr)) * decay(0.45, d, sr) * a
                      for f, d, a in ((910, 7, 1), (1370, 9, 0.6), (2230, 12, 0.4), (3100, 16, 0.25)))
    fx['hurt'] = (np.sin(2 * np.pi * 70 * time(0.32, sr)) * decay(0.32, 14, sr)
                  + (np.sin(2 * np.pi * 220 * time(0.32, sr)) + np.sin(2 * np.pi * 233 * time(0.32, sr))) * decay(0.32, 9, sr) * 0.4
                  + filt(noise(0.32, sr, rng), 'low', 900, sr) * decay(0.32, 22, sr) * 0.5)
    chime = np.zeros(int(0.7 * sr))
    for i, f in enumerate((note(4, 1), note(0, 2), note(2, 2))):
        mix(chime, bell(f, 0.5, sr, 4), i * 0.08, sr, 0.6)
    fx['heal'] = chime
    fx['death'] = reverb(glide(420, 70, 1.2, sr, 0.6) * decay(1.2, 1.6, sr)
                         + filt(noise(1.2, sr, rng), 'low', 600, sr) * decay(1.2, 3, sr) * 0.4, sr, 1.2, 0.4)
    fx['respawn'] = reverb(sum(glide(f, f * 2, 0.9, sr) * env(int(0.9 * sr), 0.4, 0.4, sr) / (i + 1)
                               for i, f in enumerate((note(0, 0), note(4, 0), note(0, 1)))), sr, 1.0, 0.5)
    rest = gong(note(0, -1), 2.2, sr) * 0.6
    mix(rest, bell(note(4, 1), 1.2, sr, 2), 0.25, sr, 0.5)
    fx['rest'] = reverb(rest, sr, 1.5, 0.35)
    fx['bolt'] = (saw(1, 0.25, sr) * 0 + glide(600, 1500, 0.25, sr, 0.5) * decay(0.25, 9, sr)
                  + filt(noise(0.25, sr, rng), 'high', 4000, sr) * decay(0.25, 14, sr) * 0.5)
    fx['sun_bolt'] = glide(900, 1900, 0.2, sr, 0.5) * decay(0.2, 10, sr) + bell(note(0, 2), 0.2, sr, 10) * 0.4
    fx['lance'] = sweep_noise(0.4, 600, 2400, sr, rng) * env(int(0.4 * sr), 0.02, 0.2, sr) + glide(300, 900, 0.4, sr) * decay(0.4, 5, sr) * 0.5
    fx['burst'] = filt(noise(0.14, sr, rng), 'band', (400, 5000), sr) * decay(0.14, 28, sr)
    sun = np.zeros(int(1.0 * sr))
    for f in (note(0, 1), note(2, 1), note(4, 1), note(0, 2)):
        mix(sun, bell(f, 0.9, sr, 2.5), 0, sr, 0.5)
    fx['sun_full'] = sun
    fx['akh'] = reverb(pad([note(0, -1), note(4, -1), note(0, 0), note(2, 0)], 1.6, sr, 2400, 0.7, 0.6)
                       + sweep_noise(1.6, 300, 3000, sr, rng) * env(int(1.6 * sr), 1.0, 0.4, sr) * 0.3, sr, 1.2, 0.35)
    fx['beam'] = reverb(filt(noise(1.6, sr, rng), 'band', (200, 2200), sr) * env(int(1.6 * sr), 0.05, 0.8, sr)
                        + pad([note(0, 0), note(4, 0), note(0, 1)], 1.6, sr, 3000, 0.05, 0.8), sr, 1.0, 0.3)
    fx['akh_fade'] = reverb(sum(glide(f, f * 0.7, 0.9, sr) * decay(0.9, 3, sr) for f in (note(0, 1), note(4, 1))), sr, 1.0, 0.4)
    horn = filt(saw(note(0, -2), 2.6, sr, 0.004) + saw(note(4, -2), 2.6, sr, 0.004), 'low', 700, sr) * env(int(2.6 * sr), 0.8, 1.2, sr)
    fx['boss_appear'] = reverb(gong(note(0, -2), 2.6, sr) + horn * 0.5, sr, 2.0, 0.4)
    fx['boss_hit'] = (np.sin(2 * np.pi * 90 * time(0.26, sr)) * decay(0.26, 14, sr)
                      + filt(noise(0.26, sr, rng), 'band', (200, 2500), sr) * decay(0.26, 20, sr) * 0.8)
    fx['boss_phase'] = reverb(gong(note(5, -2), 2.2, sr) + filt(noise(2.2, sr, rng), 'low', 160, sr) * env(int(2.2 * sr), 0.3, 1.5, sr), sr, 1.8, 0.4)
    boom = (np.sin(2 * np.pi * np.cumsum(60 * np.exp(-time(3, sr) * 1.5) + 30) / sr) * decay(3, 1.4, sr)
            + filt(noise(3, sr, rng), 'low', 700, sr) * decay(3, 2.5, sr))
    fx['boss_defeated'] = reverb(boom, sr, 2.5, 0.45)
    fanfare = np.zeros(int(1.8 * sr))
    for i, d in enumerate((0, 2, 4, 7)):
        mix(fanfare, pluck(note(d, 0), 1.2, sr, 1.3, rng), i * 0.11, sr, 0.8)
    mix(fanfare, pad([note(0, 0), note(2, 0), note(4, 0)], 1.4, sr, 2000, 0.2, 0.8), 0.33, sr, 0.5)
    fx['relic'] = reverb(fanfare, sr, 1.4, 0.35)
    freed = pad([note(0, 0), note(2, 0), note(4, 0), note(0, 1)], 2.6, sr, 4000, 0.4, 1.4)
    for i in range(8):
        mix(freed, bell(note(rng.integers(0, 7), 2), 0.8, sr, 3), 0.2 + i * 0.18, sr, 0.25)
    fx['sun_freed'] = reverb(freed, sr, 2.0, 0.4)
    cp = np.zeros(int(0.9 * sr))
    mix(cp, bell(note(4, 1), 0.7, sr, 3), 0, sr)
    mix(cp, bell(note(0, 2), 0.7, sr, 3), 0.12, sr)
    fx['checkpoint'] = cp
    rubble = np.zeros(int(1.1 * sr))
    for i in range(26):
        g = filt(noise(0.06, sr, rng), 'band', (200 + 60 * i, 1500 + 80 * i), sr) * decay(0.06, 40, sr)
        mix(rubble, g, rng.uniform(0, 0.8) ** 1.6, sr, rng.uniform(0.3, 1))
    fx['wall_broken'] = rubble + np.sin(2 * np.pi * 55 * time(1.1, sr)) * decay(1.1, 6, sr)
    sparkle = np.zeros(int(1.0 * sr))
    for i in range(7):
        mix(sparkle, bell(note(rng.integers(0, 7), 2), 0.5, sr, 6), i * 0.07, sr, 0.5)
    fx['shard'] = sparkle
    slam = doum(sr, rng) * 1.2
    fx['ambush'] = reverb(np.concatenate([slam, np.zeros(int(0.4 * sr))])
                          + filt(noise(0.8, sr, rng), 'low', 250, sr)[:len(slam) + int(0.4 * sr)] * decay(0.8, 6, sr)[:len(slam) + int(0.4 * sr)], sr, 1.0, 0.3)
    opened = np.zeros(int(1.1 * sr))
    for i, d in enumerate((0, 4, 7)):
        mix(opened, bell(note(d, 1), 0.7, sr, 3), i * 0.15, sr, 0.6)
    fx['ambush_clear'] = opened
    fx['venom'] = (filt(noise(0.22, sr, rng), 'band', (300, 1400), sr) * env(int(0.22 * sr), 0.005, 0.12, sr)
                   + np.sin(2 * np.pi * (180 + 60 * np.sin(2 * np.pi * 30 * time(0.22, sr))) * time(0.22, sr)) * decay(0.22, 12, sr) * 0.4)
    fx['boss_attack'] = filt(noise(0.5, sr, rng), 'low', 300, sr) * env(int(0.5 * sr), 0.25, 0.2, sr)
    fx['menu_move'] = filt(noise(0.04, sr, rng), 'band', (2000, 6000), sr) * decay(0.04, 90, sr)
    fx['menu_select'] = bell(note(0, 1), 0.45, sr, 5)
    for name, x in fx.items():
        save(os.path.join(ROOT, 'sfx', name + '.wav'), x, sr, 0.85)
    return sorted(fx)


# ---------------------------------------------------------------- music

def melody(track, rng, start, end, beat, octave, gain, sr, rest=0.25, steps=(-2, -1, -1, 1, 1, 2), bright=1.0):
    t, degree = start, 0
    while t < end:
        dur = beat * rng.choice([0.5, 1, 1, 1, 2])
        if rng.uniform() > rest:
            mix(track, pluck(note(degree, octave), min(2.2, dur * 3), sr, bright, rng), t, sr, gain * rng.uniform(0.75, 1))
        degree = int(np.clip(degree + rng.choice(steps), -3, 9))
        t += dur


def drums(track, rng, start, end, beat, pattern, gain, sr):
    """Darbuka: D is the deep doum, T the sharp tek, k a soft ka, . a rest; one character per half beat."""
    t, i = start, 0
    while t < end:
        hit = pattern[i % len(pattern)]
        if hit == 'D':
            mix(track, doum(sr, rng), t, sr, gain)
        elif hit == 'T':
            mix(track, tek(sr, rng), t, sr, gain * 0.7)
        elif hit == 'k':
            mix(track, tek(sr, rng, 0.45), t, sr, gain * 0.6)
        t += beat / 2
        i += 1


def drone(dur, sr, freqs, gain=1.0, wobble=0.15):
    t, out = time(dur, sr), np.zeros(int(dur * sr))
    for f in freqs:
        out += np.sin(2 * np.pi * f * t) * (1 - wobble + wobble * np.sin(2 * np.pi * 0.13 * t + f))
    return out * gain / len(freqs)


def wind(dur, sr, rng, low=300, high=1400):
    x, out, block = noise(dur, sr, rng), np.zeros(int(dur * sr)), 2048
    for i in range(0, len(x), block):
        k = 0.5 + 0.5 * np.sin(i / sr * 0.35)
        out[i:i + block] = filt(x[i:i + block * 2], 'band', (low + 200 * k, high + 900 * k), sr)[:len(out[i:i + block])]
    return out * (0.6 + 0.4 * np.sin(time(dur, sr) * 0.5))


def music():
    sr, length = MUSIC_RATE, 46.0
    made = []

    def finish(name, x, wet=0.35, seconds=2.0):
        y = reverb(x, sr, seconds, wet)[:len(x)]
        save(os.path.join(ROOT, 'music', name + '.wav'), loop(y, sr), sr, 0.8)
        made.append(name)

    rng = np.random.default_rng(1)
    x = drone(length, sr, [note(0, -3), note(4, -3)], 0.5)
    for bar in range(0, int(length), 8):
        mix(x, pad([note(0, -1), note(2, -1), note(4, -1)], 8.5, sr, 700, 2.5, 2.5), bar, sr, 0.5)
    melody(x, rng, 2, length - 3, 0.86, 0, 0.55, sr, rest=0.35)
    finish('title', x, 0.45, 2.6)

    rng = np.random.default_rng(2)
    x = drone(length, sr, [note(0, -3)], 0.35) + filt(noise(length, sr, rng), 'band', (400, 1200), sr) * 0.04
    beat = 0.75
    for bar, chord in zip(range(0, int(length), 6), [0, 3, 4, 0, 5, 4, 0, 3]):
        for i in range(8):
            mix(x, pluck(note(chord + (0, 2, 4, 7)[i % 4], 0), 1.6, sr, 1.2, rng), bar + i * beat * 0.5, sr, 0.35)
    melody(x, rng, 3, length - 3, beat, 1, 0.3, sr, rest=0.5, bright=1.3)
    finish('nile', x, 0.4, 2.2)

    rng = np.random.default_rng(3)
    x = drone(length, sr, [note(0, -3), note(5, -3)], 0.4) + wind(length, sr, rng) * 0.12
    beat = 60 / 88
    drums(x, rng, 1, length - 1, beat, 'D.T.D.TkT.D.T...', 0.5, sr)
    melody(x, rng, 4, length - 3, beat, -1, 0.5, sr, rest=0.3)
    finish('desert', x, 0.3, 1.6)

    rng = np.random.default_rng(4)
    x = drone(length, sr, [note(0, -3), note(4, -3), note(0, -2)], 0.45)
    for bar in range(0, int(length), 10):
        mix(x, pad([note(0, -1), note(4, -1), note(1, 0)], 10.5, sr, 500, 3, 3, 0.006), bar, sr, 0.6)
        mix(x, gong(note(0, -1), 6, sr), bar + 0.5, sr, 0.35)
    melody(x, rng, 5, length - 3, 1.2, 0, 0.3, sr, rest=0.55)
    finish('hall', x, 0.55, 3.0)

    rng = np.random.default_rng(5)
    t = time(length, sr)
    x = (np.sin(2 * np.pi * note(0, -3) * t) + 0.6 * np.sin(2 * np.pi * note(1, -3) * t) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.07 * t))) * 0.4
    x += filt(noise(length, sr, rng), 'low', 120, sr) * 0.2
    for i in range(10):
        f = note(rng.integers(0, 7), 1)
        tone = np.sin(2 * np.pi * f * (1 + 0.004 * np.sin(2 * np.pi * 4.5 * time(4, sr))) * time(4, sr)) * env(int(4 * sr), 1.5, 2, sr)
        mix(x, tone, rng.uniform(0, length - 4), sr, 0.15)
    finish('void', x, 0.6, 3.2)

    def fight(name, seed, bpm, pattern, extra_gongs):
        rng = np.random.default_rng(seed)
        beat = 60 / bpm
        x = drone(length, sr, [note(0, -3), note(4, -3)], 0.45)
        drums(x, rng, 0, length, beat, pattern, 0.7, sr)
        steps = (-1, 1, 1, -2, 2, 0)
        t, degree = 0.0, 0
        while t < length:
            mix(x, pluck(note(degree, -1), beat * 1.5, sr, 1.4, rng), t, sr, 0.35)
            degree = int(np.clip(degree + rng.choice(steps), -2, 7))
            t += beat / 2
        for bar in range(0, int(length), 8):
            swell = filt(saw(note(0, -2), 4, sr, 0.003) + saw(note(4, -2), 4, sr, 0.003), 'low', 800, sr) * env(int(4 * sr), 1.5, 1.5, sr)
            mix(x, swell, bar + 4, sr, 0.35)
            if extra_gongs:
                mix(x, gong(note(0, -2), 5, sr), bar, sr, 0.4)
        finish(name, x, 0.25, 1.4)

    fight('boss', 6, 120, 'D.TkT.D.TkT.DkT.', False)
    fight('final', 7, 128, 'D.T.DkT.D.TkTkT.', True)

    rng = np.random.default_rng(8)
    x = drone(length, sr, [note(0, -2), note(4, -2)], 0.35)
    for bar, chord in zip(range(0, int(length), 6), [0, 3, 4, 0, 5, 4, 3, 0]):
        mix(x, pad([note(chord, -1), note(chord + 2, -1), note(chord + 4, -1)], 6.6, sr, 1600, 1.5, 1.5), bar, sr, 0.45)
        for i in range(6):
            mix(x, pluck(note(chord + (0, 2, 4)[i % 3], 1), 1.5, sr, 1.3, rng), bar + i * 0.5, sr, 0.25)
    finish('ending', x, 0.45, 2.4)
    return made


if __name__ == '__main__':
    print('effects:', ', '.join(effects()))
    print('music:', ', '.join(music()))
