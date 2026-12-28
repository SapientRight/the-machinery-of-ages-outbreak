"""Measures body temperature in the light test instance, on top of solo.py.

From the project folder: python -B tmoa-mods/outbreak/tools/game/climate_solo.py [--triage]
    [--seasons=EARLY_SPRING,MID_WINTER,MID_SUMMER] [--again] [--tuned] [--only=<regex of places>] [--icons]
Then start java with @solo.args from the printed folder. Results are log lines starting with CLIMATE; the game closes itself.
--again keeps the world of the last run, which only reports what the save remembered.
--triage uses the settings of the modpack; --tuned also hands heat and cold from Triage to this mod.
"""
import importlib.util
import json
import re
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
season = next((a.split('=')[1] for a in sys.argv if a.startswith('--seasons=')), '')
only = next((a.split('=')[1] for a in sys.argv if a.startswith('--only=')), '')
sys.argv.append('--pictures')
spec = importlib.util.spec_from_file_location('outbreak_solo', HERE / 'solo.py')
solo = importlib.util.module_from_spec(spec)
spec.loader.exec_module(solo)
PACK = solo.PACK

# Section and key of triage-server.toml to the new value.
TUNED = {('diseases', 'heatStress'): 'false', ('diseases', 'coldRiskPerSecond'): '0.005', ('diseases.hypothermia', 'riskPerSecond'): '0.0'}
CONFIG = '[infected]\ncapPerPlayer = 0\n[hordes]\nenabled = false\n'


def tuned(text):
    section, out, left = '', [], dict(TUNED)
    for line in text.splitlines():
        if head := re.match(r'\s*\[([\w.]+)\]', line):
            section = head[1]
        if (key := re.match(r'(\s*)(\w+) = ', line)) and (section, key[2]) in left:
            line = f'{key[1]}{key[2]} = {left.pop((section, key[2]))}'
        out.append(line)
    assert not left, left
    return '\n'.join(out) + '\n'


if '--again' not in sys.argv:
    solo.main()
    base = solo.SOLO
    for side in ('server', 'client'):
        folder = base / f'kubejs/{side}_scripts'
        shutil.rmtree(folder)
        folder.mkdir()
        shutil.copy2(HERE / f'climate_{side}.js', folder)
    (base / 'config/tmoa_outbreak-common.toml').write_text(CONFIG)
    # Every icon off except the temperature, as in the modpack. --icons shows them all.
    (base / 'config/tmoa_outbreak-client.toml').write_text(f'showMoodles = {str("--icons" in sys.argv).lower()}\n')
    if season:
        for p in (PACK / 'mods').glob('*.jar'):
            if p.name.startswith(('SereneSeasons', 'GlitchCore')):
                shutil.copy2(p, base / 'mods')
        shutil.copytree(PACK / 'config/sereneseasons', base / 'config/sereneseasons')
    if solo.TRIAGE:
        text = (PACK / 'config/triage-server.toml').read_text(encoding='utf-8')
        (base / 'config/triage-server.toml').write_text(tuned(text) if '--tuned' in sys.argv else text, encoding='utf-8')
    (base / 'kubejs/config').mkdir(exist_ok=True)
    (base / 'kubejs/config/climate_test.json').write_text(json.dumps(
        {'season': season, 'icons': '--icons' in sys.argv, 'only': only, 'triage': solo.TRIAGE}))
print(solo.SOLO, sorted(p.name for p in (solo.SOLO / 'mods').glob('*.jar')))
