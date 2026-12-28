"""Checks the mod without the pack: only NeoForge and this mod, in a copy of its own. --triage adds Triage.

From the project folder: python -B tmoa-mods/outbreak/tools/game/solo.py [--triage] [--pictures] [--look]
--look adds the zombie resource pack of the modpack and the two mods it needs.
Then start java with @solo.args from the printed folder.
--mobs takes pictures of the special infected, --abilities tests them; both need KubeJS too and write lines starting with MOBS.
Results are chat lines starting with SOLO. --pictures adds KubeJS, which builds the street of scene.py and takes screenshots
instead. Preparing starts nothing.
"""
import gzip
import json
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
MOD = HERE.parents[1]
ROOT = MOD.parents[1]
PACK = Path.home() / 'curseforge/minecraft/Instances/The Machinery of Ages'
# The helpers for test worlds belong to the Cities mod, wherever it keeps them.
sys.path[:0] = {str(p.parent) for name in ('lab', 'labworld', 'solo') for p in (MOD.parent / 'cities').rglob(f'{name}.py')}
import lab  # noqa: E402
import labworld  # noqa: E402
import solo as cities_solo  # noqa: E402

TRIAGE, PICTURES, LOOK, MOBS, ABILITIES = (f'--{name}' in sys.argv for name in ('triage', 'pictures', 'look', 'mobs', 'abilities'))
SCRIPTED = PICTURES or MOBS or ABILITIES
KIND = '-pictures' if PICTURES else '-mobs' if MOBS else '-abilities' if ABILITIES else ''
SOLO = ROOT / f"tmoa-backups/outbreak-solo{'-triage' if TRIAGE else ''}{KIND}{'-look' if LOOK else ''}"

ZOMBIES = "Blue's Better Zombies v0.13.zip"

# Natural spawning is switched off through the cap, so every zombie seen before the first command belongs to a horde.
CHECK_CONFIG = """[wounds]
scratchWeight = 0
lacerationWeight = 0
biteWeight = 100
[infected]
capPerPlayer = 0
[hordes]
graceTicks = 0
minIntervalTicks = 400
maxIntervalTicks = 400
"""
STATE = '{"nbt":"\\"neoforge:attachments\\".\\"tmoa_outbreak:survivor\\"","entity":"@p"}'
COUNT = 'execute store result score n solo if entity @e[type=zombie]\n'
SCORE = '{"score":{"name":"n","objective":"solo"}}'


def check_pack(save):
    base = save / 'datapacks/solo'
    out = base / 'data/solo/function'
    out.mkdir(parents=True)
    (base / 'pack.mcmeta').write_text(json.dumps({'pack': {'pack_format': 48, 'description': 'solo check'}}))
    tag = base / 'data/minecraft/tags/function'
    tag.mkdir(parents=True)
    (tag / 'load.json').write_text('{"values":["solo:start"]}')
    steps = {
        'start': ('scoreboard objectives add solo dummy\nschedule function solo:ready 100t', None, 0),
        'ready': ('gamerule doImmediateRespawn true\ngamerule doDaylightCycle false\ntime set 18000\ndifficulty hard\n'
                  'gamemode survival @a\neffect give @a resistance infinite 4 true', 'horde', 700),
        'horde': (COUNT + f'tellraw @a ["SOLO HORDE zombies without a command: ",{SCORE}]\n'
                  'execute store result score n solo run attribute @e[type=zombie,limit=1] minecraft:generic.max_health get\n'
                  f'tellraw @a ["SOLO HEALTH ",{SCORE}]\ngamerule doMobSpawning false\nkill @e[type=zombie]\neffect clear @a\n'
                  'effect give @a instant_health 1 10', 'wound', 60),
        'wound': ('execute at @p run summon zombie ~ ~ ~4 {NoAI:1b,PersistenceRequired:1b,Tags:["biter"]}\n'
                  'damage @p 2 minecraft:mob_attack by @e[tag=biter,limit=1]', 'wounded', 130),
        'wounded': ('tellraw @a ["SOLO BODY ",{"nbt":"\\"neoforge:attachments\\"","entity":"@p"}]\nkill @e[type=zombie]\n'
                    'execute as @p run outbreak infect 71900', 'infected', 30),
        'infected': (f'tellraw @a ["SOLO INFECTED ",{STATE}]', 'dead', 160),
        'dead': ('execute store result score n solo if entity @e[type=zombie]\n'
                 'execute as @e[type=zombie,limit=1] run tellraw @a ["SOLO NAME ",{"selector":"@s"},{"nbt":"CustomName","entity":"@s"}]\n'
                 f'tellraw @a ["SOLO RISEN ",{SCORE}]\ntellraw @a ["SOLO NEW LIFE ",{STATE}]\ntellraw @a "SOLO DONE"', None, 0),
    }
    for name, (text, after, wait) in steps.items():
        (out / f'{name}.mcfunction').write_text(text + '\n' + (f'schedule function solo:{after} {wait}t\n' if after else ''))


def picture_world(save):
    """Flat ground at y 64 and the functions that build the street."""
    sys.path.insert(0, str(HERE))
    import scene
    level = save / 'level.dat'
    reader = labworld.Reader(gzip.decompress(level.read_bytes()))
    reader.num('>b')
    reader.text()
    root = reader.value(10)
    text = lambda s: (8, s.encode())
    layers = [{b'block': text(f'minecraft:{b}'), b'height': (3, n)}
              for b, n in (('bedrock', 1), ('stone', 124), ('dirt', 2), ('grass_block', 1))]
    root[b'Data'][1][b'WorldGenSettings'][1][b'dimensions'][1][b'minecraft:overworld'][1][b'generator'] = (10, {
        b'type': text('minecraft:flat'), b'settings': (10, {b'biome': text('minecraft:plains'), b'features': (1, 0), b'lakes': (1, 0),
                                                           b'layers': (9, (10, layers)), b'structure_overrides': (9, (8, []))})})
    level.write_bytes(gzip.compress(b'\x0a\0\0' + labworld.write(10, root)))
    base = save / 'datapacks/scene'
    print('scene', scene.build(base / 'data/scene/function'))
    (base / 'pack.mcmeta').write_text(json.dumps({'pack': {'pack_format': 48, 'description': 'picture scene'}}))


def main():
    if SOLO.exists():
        for name in ('mods', 'saves', 'config', 'kubejs'):
            shutil.rmtree(SOLO / name, ignore_errors=True)
    wanted = [*(['triage-'] if TRIAGE else []), *(['kubejs-neoforge', 'rhino-'] if SCRIPTED else []),
              *(['entity_model_features', 'entity_texture_features'] if LOOK else [])]
    jars = [p for p in (PACK / 'mods').glob('*.jar') if p.name.lower().startswith(tuple(wanted))]
    if TRIAGE and not any(p.name.lower().startswith('triage-') for p in jars):
        # The pack no longer has it.
        jars.append(next((ROOT / 'tmoa-backups').glob('outbreak-vulnus-*/inputs/triage-*.jar')))
    jars += list((MOD / 'build').glob('tmoa_outbreak-*.jar'))
    for folder in ('mods', 'config'):
        (SOLO / folder).mkdir(parents=True)
    for p in jars:
        shutil.copy2(p, SOLO / 'mods')
    save = SOLO / 'saves/Solo'
    cities_solo.world(save)
    if SCRIPTED:
        picture_world(save)
        server = 'mobs_pictures' if MOBS else 'mobs_check' if ABILITIES else 'pictures_server'
        for side, script in (('server', server), ('client', 'pictures_client')):
            to = SOLO / f'kubejs/{side}_scripts'
            to.mkdir(parents=True)
            shutil.copy2(HERE / f'{script}.js', to)
    else:
        check_pack(save)
        (SOLO / 'config/tmoa_outbreak-common.toml').write_text(CHECK_CONFIG)
    (SOLO / 'options.txt').write_text('soundCategory_master:0.0\npauseOnLostFocus:false\nmaxFps:120\nonboardAccessibility:false\n'
                                      'skipMultiplayerWarning:true\ntutorialStep:none\nrenderDistance:14\ngamma:0.6\nguiScale:2\n'
                                      + (f'resourcePacks:["vanilla","mod_resources","file/{ZOMBIES}"]\n' if LOOK else ''), encoding='utf-8')
    if LOOK:
        (SOLO / 'resourcepacks').mkdir(exist_ok=True)
        shutil.copy2(PACK / 'resourcepacks' / ZOMBIES, SOLO / 'resourcepacks')
    (SOLO / 'solo.args').write_text(lab.arguments('Solo').replace(lab.LAB.as_posix(), SOLO.as_posix()).replace('-Xmx6G', '-Xmx2G'))
    print(SOLO, sorted(p.name for p in (SOLO / 'mods').glob('*.jar')))


if __name__ == '__main__':
    main()
