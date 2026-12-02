"""Picks Kenney CC0 recordings for the game's sound effects.

Unzips the packs in art-inbox/pack-05-audio/sfx, then for each sound name copies the first recording whose file name
matches one of its patterns to assets/audio/sfx/<name>.ogg (removing the synthesized stand-in of the same name).
Names without a match keep their stand-in. Usage: python tools/pick_sfx.py
"""
import fnmatch
import glob
import os
import shutil
import zipfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
PACKS = os.path.join(ROOT, 'art-inbox', 'pack-05-audio', 'sfx')
OUT = os.path.join(ROOT, 'assets', 'audio', 'sfx')

PICKS = {
    'slash': ['knifeslice.ogg', 'knifeslice*.ogg'],
    'strike': ['impactpunch_medium_000.ogg'],
    'kill': ['impactpunch_heavy_000.ogg'],
    'block': ['impactmetal_heavy_000.ogg', 'impactplate_heavy_000.ogg'],
    'hurt': ['impactsoft_heavy_000.ogg'],
    'land': ['impactsoft_medium_000.ogg'],
    'step': ['footstep_snow_000.ogg', 'footstep_grass_000.ogg'],
    'jump': ['cloth1.ogg', 'cloth*.ogg'],
    'dash': ['cloth4.ogg', 'cloth3.ogg'],
    'wall_broken': ['impactmining_004.ogg', 'impactmining_000.ogg'],
    'boss_hit': ['impactpunch_heavy_003.ogg', 'impactpunch_heavy_001.ogg'],
    'boss_defeated': ['lowfrequency_explosion_000.ogg', 'explosioncrunch_000.ogg'],
    'boss_phase': ['lowfrequency_explosion_001.ogg', 'explosioncrunch_001.ogg'],
    'boss_appear': ['impactbell_heavy_000.ogg'],
    'rest': ['impactbell_heavy_002.ogg', 'impactbell_heavy_001.ogg'],
    'checkpoint': ['bong_001.ogg'],
    'menu_move': ['tick_001.ogg', 'tick_002.ogg'],
    'menu_select': ['select_001.ogg', 'confirmation_001.ogg'],
    'bolt': ['lasersmall_000.ogg'],
    'sun_bolt': ['lasersmall_002.ogg', 'lasersmall_001.ogg'],
    'lance': ['laserlarge_000.ogg'],
    'beam': ['laserlarge_004.ogg', 'laserlarge_002.ogg'],
    'burst': ['drop_001.ogg', 'impactmetal_000.ogg'],
    'shard': ['glass_001.ogg'],
    'heal': ['glass_004.ogg', 'glass_002.ogg'],
    'sun_full': ['confirmation_001.ogg'],
    'relic': ['confirmation_004.ogg', 'confirmation_003.ogg'],
    'ambush': ['doorclose_1.ogg', 'doorclose_4.ogg'],
    'ambush_clear': ['dooropen_1.ogg', 'dooropen_2.ogg'],
    'venom': ['slime_000.ogg', 'slime_001.ogg'],
    'respawn': ['forcefield_000.ogg'],
    'akh': ['forcefield_002.ogg', 'forcefield_001.ogg'],
    'akh_fade': ['minimize_001.ogg'],
}


def main():
    unpacked = os.path.join(PACKS, 'unpacked')
    for z in glob.glob(os.path.join(PACKS, '*.zip')):
        with zipfile.ZipFile(z) as archive:
            archive.extractall(os.path.join(unpacked, os.path.splitext(os.path.basename(z))[0]))
    files = sorted(glob.glob(os.path.join(unpacked, '**', '*.ogg'), recursive=True))
    by_name = {}
    for f in files:
        by_name.setdefault(os.path.basename(f).lower(), f)
    kept = []
    for sound, patterns in PICKS.items():
        chosen = None
        for pattern in patterns:
            matches = sorted(n for n in by_name if fnmatch.fnmatch(n, pattern))
            if matches:
                chosen = by_name[matches[0]]
                break
        if chosen is None:
            kept.append(sound)
            continue
        shutil.copyfile(chosen, os.path.join(OUT, sound + '.ogg'))
        stand_in = os.path.join(OUT, sound + '.wav')
        if os.path.exists(stand_in):
            os.remove(stand_in)
        print(sound, '<-', os.path.relpath(chosen, unpacked))
    print('kept stand-ins:', ', '.join(kept) or 'none')


if __name__ == '__main__':
    main()
