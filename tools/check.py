"""Offline checks of the finished jar. Nothing here starts the game.

Usage, after build.py: python tools/check.py <triage jar> <vulnus jar>
Checks the look of the source, languages, settings, private data, which class names which optional mod, linking with and
without the optional mods, body temperature with the times until cold and heat matter, who punishes cold and heat, the
infection chances, and whether every mixin finds its place in the game.
"""
import json
import re
import subprocess
import sys
import tomllib
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HERE))
import build  # noqa: E402

BUILD, JAVA = HERE / 'build', build.JAVAC.parent
SOURCE = HERE / 'src/main/java'
PACKAGE = 'dev.tmoa.outbreak'
# Only these classes may name a class of an optional mod.
OPTIONAL = {
    b'com/claudemods/triage/': {'TriageBridge'},
    b'dev/tmoa/health/': {'VulnusBridge', 'VulnusIcon'},
    b'sereneseasons/': {'SeasonsBridge'},
    b'traben/entity_': {'GlowPlugin', 'GlowPassMixin', 'GlowBoxMixin'},
}
DEPENDENCIES = {'neoforge': 'required', 'minecraft': 'required', 'tmoa_health': 'optional', 'triage': 'optional',
                'sereneseasons': 'optional'}
LANGUAGES = ('en_us', 'tr_tr', 'ru_ru')
LONGEST_LINE = 140
errors = []


def need(good, text):
    if not good:
        errors.append(text)


def run(name, jars, *arguments):
    """Runs one of the Java tests and returns exit code, output and errors."""
    # An argument file, because the class path is longer than a Windows command may be.
    file = BUILD / f'{name}-{len(jars)}-{abs(hash(arguments))}.args'
    path = ';'.join(Path(j).as_posix() for j in jars)
    lines = [f'-cp "{path}"', f'{PACKAGE}.{name}', *(f'"{a}"'.replace('\\', '/') for a in arguments)]
    file.write_text('\n'.join(lines), encoding='utf-8')
    done = subprocess.run([str(JAVA / 'java.exe'), '-Dstdout.encoding=UTF-8', f'@{file}'], capture_output=True, text=True,
                          encoding='utf-8', cwd=BUILD)
    return done.returncode, done.stdout.strip(), done.stderr.strip()


def check_source():
    """Short lines, a comment on every class, and every file where its package says."""
    scripts = [p for p in HERE.rglob('*') if p.suffix in ('.java', '.py', '.js') and BUILD not in p.parents]
    for p in scripts:
        for i, line in enumerate(p.read_text(encoding='utf-8').split('\n'), 1):
            need(len(line) <= LONGEST_LINE, f'{p.name}:{i} has {len(line)} characters')
    for p in SOURCE.rglob('*.java'):
        text = p.read_text(encoding='utf-8')
        need(re.search(r'\*/\n(?:@.*\n(?: .*\n)*)*(?:public |final |abstract )*(?:class|interface|record) ' + p.stem, text),
             f'{p.name} has no class comment')
        need(f'package {".".join(p.parent.relative_to(SOURCE).parts)};' in text, f'{p.name} names another package')


def check_files(files):
    """The jar holds readable files without private data, and optional mods are named only where that is safe."""
    for n, data in files.items():
        if n.endswith(('.json', '.mcmeta')):
            json.loads(data)
        need(b'\\Users\\' not in data and b'/Users/' not in data and b'@gmail' not in data, f'private data in {n}')
    for stage in (1, 2, 3):
        icon = files.get(f'assets/tmoa_outbreak/textures/gui/sprites/virus_{stage}.png', b'')
        need(icon[16:24] == b'\0\0\0\x12' * 2, f'icon of the virus {stage}')
    for mine, theirs in (('winter_clothing', 'warm_clothing'), ('heat_clothing', 'heat_clothing')):
        # Optional, or the tag would break without Vulnus.
        tag = json.loads(files[f'data/tmoa_outbreak/tags/item/{mine}.json'])['values']
        need(tag == [{'id': f'#tmoa_health:{theirs}', 'required': False}], f'tag {mine}: {tag}')
    for mod, allowed in OPTIONAL.items():
        users = {n.rsplit('/', 1)[1][:-6].split('$')[0] for n in files if n.endswith('.class') and mod in files[n]}
        need(users == allowed, f'{mod.decode()} is named by {users}')
    needs = tomllib.loads(files['META-INF/neoforge.mods.toml'].decode())['dependencies']['tmoa_outbreak']
    need({d['modId']: d['type'] for d in needs} == DEPENDENCIES, f'dependencies: {needs}')
    ranges = {d['modId']: d['versionRange'] for d in needs}
    need(ranges['tmoa_health'] == '[0.3.3,)', 'Vulnus before 0.3.3 lacks a part of the API')


def check_languages(files):
    """The same keys and the same places for names in every language."""
    langs = {n: json.loads(files[f'assets/tmoa_outbreak/lang/{n}.json']) for n in LANGUAGES}
    holes = lambda text: sorted(re.findall(r'%(?:\d\$)?s', text))
    for name, lang in langs.items():
        need(lang.keys() == langs['en_us'].keys(), f'{name}: other keys')
        for key, text in lang.items():
            need(text.strip() and holes(text) == holes(langs['en_us'].get(key, '')), f'{name}: {key}')
    return langs


def settings(jars, config):
    """Every entry of the config classes, by file and path."""
    code, out, err = run('SettingsList', jars, config)
    need(code == 0, 'settings: ' + err[:1500])
    # The logger may greet on the same stream.
    rows = [line.split('\t') for line in out.splitlines() if line.startswith(('COMMON\t', 'CLIENT\t'))]
    return {(file, path): rest for file, path, *rest in rows}


def check_settings(jars, langs):
    """Comments and texts for every setting, and nothing moved or changed since 1.8.0."""
    now = settings(jars, f'{PACKAGE}.config.OutbreakConfig')
    prefix = 'tmoa_outbreak.configuration.'
    known = {prefix + 'title'}
    for file in ('common', 'client'):
        known |= {f'{prefix}section.tmoa.outbreak.{file}.toml{end}' for end in ('', '.title')}
    for (file, path), (default, _, key, comment) in now.items():
        need(comment, f'{path} has no comment')
        need(key == prefix + path, f'{path} has the key {key}')
        known |= {key, key + '.tooltip'} | (set() if default else {key + '.button'})
        # The screen shows the same words as the file. A percent sign is written twice for the game.
        need(langs['en_us'].get(key + '.tooltip', '').replace('%%', '%') == comment.split(' Default: ')[0].split(' Range: ')[0],
             f'{path}: file and screen differ')
    for name, lang in langs.items():
        texts = {k for k in lang if k.startswith(prefix)}
        need(texts == known, f'{name}, settings screen: {sorted(texts ^ known)[:5]}')
    before = json.loads((HERE / 'tools/settings-1.8.0.json').read_text(encoding='utf-8'))
    for file, path, default, reach in before:
        need((file, path) in now and now[file, path][:2] == [default, reach], f'{path} is not as in 1.8.0')
    return len([1 for row in now.values() if row[0]])


def check_api(vulnus):
    """A new wound is reported by a hit and by the API call that adds one, never by a treatment or a look at the body."""
    with zipfile.ZipFile(vulnus) as z:
        reporters = {n.rsplit('/', 1)[1] for n in z.namelist()
                     if n.endswith('.class') and b'dev/tmoa/health/api/WoundMadeEvent' in z.read(n)}
    need(reporters == {'DamageEvents.class', 'WoundMadeEvent.class'}, f'wounds are reported by {reporters}')


def main():
    triage, vulnus = (Path(a).resolve() for a in sys.argv[1:3])
    seasons = next((build.PACK / 'mods').glob('SereneSeasons-*.jar'))
    jar, = BUILD.glob('tmoa_outbreak-*.jar')
    with zipfile.ZipFile(jar) as z:
        need(len(z.namelist()) == len(set(z.namelist())), 'files twice in the jar')
        files = {n: z.read(n) for n in z.namelist()}
    check_source()
    check_files(files)
    langs = check_languages(files)
    check_api(vulnus)

    tests = BUILD / 'tests'
    everything = [*build.classpath(triage, seasons, vulnus, build.mixin_extras(BUILD), *build.glow_mods()), BUILD / 'classes']
    args = BUILD / 'tests.args'
    path = ';'.join(j.as_posix() for j in everything)
    sources = '\n'.join(f'"{p.as_posix()}"' for p in (HERE / 'tools/java').rglob('*.java'))
    args.write_text(f'-proc:none --release 21 -encoding UTF-8 -d "{tests.as_posix()}" -cp "{path}"\n{sources}', encoding='utf-8')
    subprocess.run([str(build.JAVAC), f'@{args}'], check=True)
    services = tests / 'META-INF/services'
    services.mkdir(parents=True, exist_ok=True)
    for service, name in (('IMixinService', 'Service'), ('IGlobalPropertyService', 'Properties')):
        (services / f'org.spongepowered.asm.service.{service}').write_text(f'{PACKAGE}.MixinTest${name}')
    mixins = [n[:-6].replace('/', '.') for n in files if n.endswith('.class') and '/mixin/' in n and '$' not in n]
    listed = {f'{one["package"]}.{name}' for one in (json.loads(files[f'tmoa_outbreak{part}.mixins.json']) for part in ('', '.glow'))
              for name in (*one.get('mixins', ()), *one['client'])}
    need(set(mixins) == listed, f'mixins and their lists differ: {set(mixins) ^ listed}')
    profile = BUILD / 'zombie.json'
    with zipfile.ZipFile(vulnus) as z:
        profile.write_bytes(z.read('data/tmoa_health/tmoa_health/profile/zombie.json'))

    # Mixins belong to their own loader.
    names = [n[:-6].replace('/', '.') for n in files if n.endswith('.class') and '/mixin/' not in n]
    own = [BUILD / 'classes', tests]
    base = build.classpath()
    with ThreadPoolExecutor() as pool:
        alone = pool.submit(run, 'LinkTest', [*base, *own], *names)
        together = pool.submit(run, 'LinkTest', [*base, triage, seasons, vulnus, *own], *names)
        # The tests come first, or Mixin would look for the launcher of the game.
        others = {'mixin': pool.submit(run, 'MixinTest', [tests, HERE / 'src/main/resources', *everything], *mixins),
                  'hand-over': pool.submit(run, 'HandoverTest', [*everything, tests]),
                  'climate': pool.submit(run, 'ClimateTest', [*everything, tests]),
                  'infection': pool.submit(run, 'InfectionTest', [*everything, tests], profile)}
        count = check_settings([*base, *own], langs)
    code, out, err = alone.result()
    # A bridge may break without its mod, since nothing calls it then. Any other class must link.
    need(code == 0 and set(filter(None, out.split(','))) <= set().union(*OPTIONAL.values()), f'without other mods: {out} {err[:500]}')
    print('cannot link without the optional mods:', out or 'none')
    code, out, err = together.result()
    need(code == 0 and not out, f'with other mods: {out} {err[:500]}')
    for name, test in others.items():
        code, out, err = test.result()
        print(out)
        need(code == 0, f'{name} test: {err[:1500]}')
    for error in errors:
        print('ERROR:', error)
    print('checks failed' if errors else
          f'all checks passed: {count} settings, {len(langs["en_us"])} texts in 3 languages, {len(names)} classes')
    sys.exit(bool(errors))


if __name__ == '__main__':
    main()