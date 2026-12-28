"""Builds the Outbreak mod without Gradle or downloads.

Usage, from the project folder: python tmoa-mods/outbreak/build.py <triage jar> [<serene seasons jar>] [--vulnus=<jar>]
Serene Seasons is found in the mods folder and Vulnus in tmoa-mods/health/build when they are left out.
Writes tmoa-mods/outbreak/build/tmoa_outbreak-<version>.jar and installs nothing.
"""
import json
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(HERE / 'tools'))
from pixels import draw, write_png  # noqa: E402
import mob_textures  # noqa: E402

INSTALL = Path.home() / 'curseforge/minecraft/Install'
PACK = Path.home() / 'curseforge/minecraft/Instances/The Machinery of Ages'
LOADER = 'neoforge-21.1.268'
JAVAC = Path('C:/Program Files/Java/jdk-21.0.12.1/bin/javac.exe')

# The status icons, one character per pixel. The letters are colors of tools/pixels.py.
MOODLES = {
    'panic': ['..55555555..', '.5555555555.', '555555555555', '500055550005', '50s055550s05', '500055550005',
              '555555555555', '555500005555', '555000000555', '555000000555', '.5550000555.', '..55555555..'],
    'exhausted': ['.....zz.....', '....zzzz....', '....zzzz....', '...zzzzzz...', '..zzzzzzzz..', '..zzzzzzzz..',
                  '.zzzzzzzzzz.', '.zzzzzzzzzz.', '.zzzzzzzzzz.', '.zzzzzzzzzz.', '..zzzzzzzz..', '...zzzzzz...'],
    'sick': ['..ffffffff..', '.ffffffffff.', 'ffffffffffff', 'f0f0ffff0f0f', 'ff0ffffff0ff', 'f0f0ffff0f0f',
             'ffffffffffff', 'ffff0000ffff', 'fff0ffff0fff', 'fff0RRRR0fff', '.fffRRRRfff.', '..ffRRRRff..'],
    'cold': ['.....6.....', '...Z.6.Z...', '.6..ZhZ..6.', '..6..h..6..', '.Z.6.h.6.Z.', '666hhhhh666',
             '.Z.6.h.6.Z.', '..6..h..6..', '.6..ZhZ..6.', '...Z.6.Z...', '.....6.....'],
    'hot': ['.....YY.....', '.Y...YY...Y.', '..Y......Y..', '....yyyy....', '...yYYYYy...', 'YY.yYYYYy.YY',
            'YY.yYYYYy.YY', '...yYYYYy...', '....yyyy....', '..Y......Y..', '.Y...YY...Y.', '.....YY.....'],
}


def classpath(*mods):
    """The game, the loader and their libraries as the launcher installed them, plus the given mods."""
    install = INSTALL / 'libraries'
    base = install / f'net/neoforged/neoforge/21.1.268/{LOADER}'
    jars = [Path(f'{base}-client.jar'), Path(f'{base}-universal.jar'),
            install / 'net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar', *mods]
    for name in (LOADER, '1.21.1'):
        data = json.loads((INSTALL / f'versions/{name}/{name}.json').read_text(encoding='utf-8'))
        jars += [install / row['downloads']['artifact']['path'] for row in data['libraries']]
    return [j for j in dict.fromkeys(jars) if j.exists()]


def glow_mods():
    """Entity Model Features and Entity Texture Features, only needed to compile against."""
    return [next((PACK / 'mods').glob(f'entity_{name}_features-*.jar')) for name in ('model', 'texture')]


def mixin_extras(folder):
    """MixinExtras is a jar inside the jar of the loader."""
    with zipfile.ZipFile(INSTALL / f'libraries/net/neoforged/neoforge/21.1.268/{LOADER}-universal.jar') as z:
        name = next(n for n in z.namelist() if n.startswith('META-INF/jarjar/mixinextras-'))
        jar = folder / name.rsplit('/', 1)[1]
        jar.write_bytes(z.read(name))
    return jar


def main():
    """Compiles, draws the textures and packs the jar. The build folder starts empty every time."""
    given = [a for a in sys.argv[1:] if not a.startswith('--')]
    vulnus = next((a.split('=', 1)[1] for a in sys.argv if a.startswith('--vulnus=')), None)
    triage = Path(given[0]).resolve()
    seasons = Path(given[1]).resolve() if len(given) > 1 else next((PACK / 'mods').glob('SereneSeasons-*.jar'))
    vulnus = Path(vulnus).resolve() if vulnus else next((ROOT / 'tmoa-mods/health/build').glob('tmoa_health-*.jar'))
    source, build = HERE / 'src/main', HERE / 'build'
    if build.exists():
        shutil.rmtree(build)
    classes = build / 'classes'
    classes.mkdir(parents=True)
    quote = lambda p: '"' + Path(p).as_posix() + '"'
    lines = ['-proc:none', '--release 21', '-encoding UTF-8', '-Xlint:deprecation', '-d ' + quote(classes),
             '-cp "' + ';'.join(j.as_posix() for j in classpath(triage, seasons, vulnus, mixin_extras(build), *glow_mods())) + '"']
    lines += [quote(p) for p in sorted((source / 'java').rglob('*.java'))]
    (build / 'javac.args').write_text('\n'.join(lines), encoding='utf-8')
    subprocess.run([str(JAVAC), f'@{build / "javac.args"}'], check=True)
    for name, grid in MOODLES.items():
        write_png(classes / f'assets/tmoa_outbreak/textures/gui/moodle/{name}.png', draw(grid))
    mob_textures.draw_all(classes / 'assets/tmoa_outbreak/textures/entity')
    resources = source / 'resources'
    version = re.search(r'^version="(.+)"', (resources / 'META-INF/neoforge.mods.toml').read_text(encoding='utf-8'), re.M)[1]
    jar = build / f'tmoa_outbreak-{version}.jar'
    with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\n\r\n')
        for root in (classes, resources):
            for p in sorted(root.rglob('*')):
                if p.is_file():
                    z.write(p, p.relative_to(root).as_posix())
    print(jar, jar.stat().st_size, 'bytes')


if __name__ == '__main__':
    main()
