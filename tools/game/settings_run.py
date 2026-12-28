"""Prepares the check of the settings screen in empty games beside the pack. Starts nothing.

From the project folder: python -B tmoa-mods/outbreak/tools/game/settings_run.py <part> <folder name> [--keep] <jar> ...
Parts: old, new and short, see settings_client.js. --keep leaves the world and the config of the last run and only changes
the jars. KubeJS is added from the pack. Then: tmoa-tests/run_lab.ps1 -Lab <folder name>
"""
import json
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
PACK = Path.home() / 'curseforge/minecraft/Instances/The Machinery of Ages'


def main():
    part, name, *jars = [a for a in sys.argv[1:] if a != '--keep']
    lab = ROOT / 'tmoa-backups' / name
    jars += [str(p) for p in (PACK / 'mods').glob('*.jar') if p.name.lower().startswith(('kubejs-neoforge', 'rhino-'))]
    if '--keep' in sys.argv:
        shutil.rmtree(lab / 'mods')
        (lab / 'mods').mkdir()
        for jar in jars:
            shutil.copy2(jar, lab / 'mods')
    else:
        subprocess.run([sys.executable, '-B', str(ROOT / 'tmoa-tests/mod_solo.py'), name, *jars], check=True)
    scripts = lab / 'kubejs/client_scripts'
    scripts.mkdir(parents=True, exist_ok=True)
    shutil.copy2(HERE / 'settings_client.js', scripts)
    (lab / 'kubejs/config').mkdir(exist_ok=True)
    (lab / 'kubejs/config/settings_test.json').write_text(json.dumps({'part': part}))
    print(part, lab.name, sorted(p.name for p in (lab / 'mods').glob('*.jar')))


if __name__ == '__main__':
    main()