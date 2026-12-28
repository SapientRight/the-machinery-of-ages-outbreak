"""Compares the rounds of spawn_rounds.js. Usage: python tools/game/spawn_rounds.py <log>

Spawning is random, so two rounds are never the same. The question is whether early and late differ by more than chance:
z is the difference of the averages in units of its own standard error. Below 2 is what chance gives in 19 of 20 cases.
"""
import json
import re
import sys
from collections import Counter
from pathlib import Path
from statistics import mean, stdev


def main():
    log = Path(sys.argv[1]).read_text(encoding='utf-8', errors='replace')
    looks = [json.loads(m[1]) for m in re.finditer(r'VP LOOK (\{.*\})', log)]
    if not looks:
        sys.exit('no rounds in this log')
    last = max(look['tick'] for look in looks)
    rows = [(what, tick) for what in ('infected', 'others') for tick in sorted({look['tick'] for look in looks})]
    rows += [(what, last) for what in ('babies', 'runners', 'refused', 'ms')]
    print(f'{"":10}{"tick":>6}{"late":>17}{"early":>17}{"z":>7}')
    for what, tick in rows:
        late, early = ([look[what] for look in looks if look['tick'] == tick and look['way'] == way] for way in ('late', 'early'))
        if min(len(late), len(early)) < 2:
            sys.exit('at least two rounds of each way are needed')
        error = (stdev(late) ** 2 / len(late) + stdev(early) ** 2 / len(early)) ** 0.5
        gap = mean(early) - mean(late)
        z = gap / error if error else 0.0 if not gap else float('inf')
        print(f'{what:10}{tick:6}{mean(late):10.2f} ±{stdev(late):5.2f}{mean(early):10.2f} ±{stdev(early):5.2f}{z:7.2f}')
    print(f'\nkinds at tick {last}, all rounds together')
    totals = {way: sum((Counter(look['kinds']) for look in looks if look['tick'] == last and look['way'] == way), Counter())
              for way in ('late', 'early')}
    for kind in sorted(totals['late'] | totals['early'], key=lambda k: -totals['late'][k]):
        print(f'{kind:40}{totals["late"][kind]:7}{totals["early"][kind]:7}')


if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf-8')
    main()