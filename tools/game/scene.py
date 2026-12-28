"""A ruined street made of vanilla blocks, written as functions for the picture world. West (-x) is where the sun sets.

The ground is flat and the feet of a standing player are at y 64. The camera stands near x 0 and looks west.
"""
import math
import random

Y = 64
STYLES = [('bricks', 'stone_bricks', 'spruce_planks'), ('light_gray_concrete', 'polished_andesite', 'smooth_stone'),
          ('white_terracotta', 'stone_bricks', 'oak_planks'), ('mud_bricks', 'packed_mud', 'spruce_planks'),
          ('gray_concrete', 'polished_deepslate', 'smooth_stone'), ('brown_terracotta', 'bricks', 'dark_oak_planks')]


def build(folder, seed=7):
    r = random.Random(seed)
    solid, loose = {}, {}

    def put(x, y, z, block):
        solid[x, y, z] = block

    # Road, broken by roots and weather, with pavements on both sides.
    for x in range(-150, 25):
        for z in range(-7, 8):
            edge = abs(z) >= 5
            if edge:
                b = r.choices(['smooth_stone', 'andesite', 'cracked_stone_bricks', 'mossy_cobblestone', 'grass_block'],
                    [50, 22, 12, 10, 6])[0]
            elif z == 0 and x % 6 < 3 and r.random() < 0.8:
                b = 'white_concrete'
            else:
                b = r.choices(['gray_concrete', 'gray_concrete_powder', 'cyan_terracotta', 'gravel', 'coarse_dirt',
                    'moss_block'], [46, 20, 18, 7, 5, 4])[0]
            put(x, Y - 1, z, b)
            if b in ('grass_block', 'moss_block', 'coarse_dirt') and r.random() < 0.45:
                loose[x, Y, z] = r.choice(['short_grass', 'fern', 'short_grass', 'dead_bush' if b == 'coarse_dirt' else 'fern'])

    def house(x0, width, side, floors, damage):
        wall, trim, floor = r.choice(STYLES)
        depth, height = 9, floors * 4 + 1
        cut, tops = r.uniform(0, damage), []
        for _ in range(width):
            cut = min(damage, max(0, cut + r.uniform(-2.2, 2.2)))
            tops.append(height - cut)
        boarded = r.random() < 0.4
        for i in range(width):
            x = x0 - i
            for d in range(depth):
                z = side * (8 + d)
                top = tops[i] - (d * 0.5 if damage > 4 else 0) + r.uniform(-0.8, 0.8)
                front, end = d == 0, i in (0, width - 1)
                for h in range(height):
                    if h > top:
                        continue
                    y, row = Y + h, h % 4
                    if front or end or d == depth - 1:
                        pillar = end if front else d % 4 == 0
                        window = row in (1, 2) and not pillar and (i % 3 != 0 if front else d % 4 == 2 and h > 3)
                        shop = front and h < 3 and not end
                        if shop:
                            if i in (width // 2, width // 2 + 1):
                                continue
                            if boarded and r.random() < 0.6:
                                put(x, y, z, 'spruce_planks')
                            elif h == 0:
                                put(x, y, z, trim)
                            elif r.random() < 0.35:
                                loose[x, y, z] = 'glass_pane'
                        elif window:
                            if r.random() < 0.3:
                                loose[x, y, z] = r.choice(['glass_pane', 'gray_stained_glass_pane', 'iron_bars'])
                        else:
                            aged = r.random()
                            put(x, y, z, trim if row == 3 and front or pillar and front else 'mossy_stone_bricks' if aged < 0.04 else
                                'cracked_stone_bricks' if aged < 0.08 else wall)
                    elif row == 3 and r.random() > 0.12 or h == height - 1 and r.random() > 0.3:
                        put(x, y, z, floor)
            # Ivy hanging down the front.
            if r.random() < 0.42:
                start = int(tops[i]) - r.randint(0, 3)
                for h in range(start, max(1, start - r.randint(3, 10)), -1):
                    if (x, Y + h, side * 8) in solid:
                        loose[x, Y + h, side * 7] = f'vine[{"south" if side > 0 else "north"}=true]'
            if r.random() < 0.2:
                for a, b in ((0, 0), (1, 0), (0, 1), (-1, 0)):
                    put(x + a, Y + int(tops[i]) + b, side * 8, r.choice(['oak_leaves[persistent=true]', 'azalea_leaves[persistent=true]']))
        # A torn awning over the shop.
        if r.random() < 0.6:
            colour = r.choice(['red', 'green', 'orange', 'blue'])
            for i in range(2, width - 2):
                if r.random() < 0.75:
                    put(x0 - i, Y + 3, side * 7, f'{colour if i % 2 else "white"}_wool')
        # What fell off lies in front of it.
        for _ in range(int(damage * 4)):
            x, z = x0 - r.randrange(width), side * r.choice([7, 7, 6, 6, 5])
            loose.setdefault((x, Y, z), r.choice(['cobblestone', 'cobblestone_slab', 'stone_brick_slab',
                'cobblestone_stairs[facing=west]', 'andesite_slab', 'gravel']))

    for side in (-1, 1):
        x = 12
        while x > -96:
            w = r.randint(9, 13)
            near = x > -14
            house(x, w, side, r.randint(2, 3) if near else r.randint(3, 5 + (-x) // 30), r.choice([2, 4, 6, 7]))
            x -= w + (r.random() < 0.25) * 2

    # Hollow towers far down the street.
    for x0, z0, w, h in ((-108, -24, 13, 44), (-118, 13, 15, 52), (-136, -13, 11, 34), (-140, 34, 13, 40), (-132, -44, 15, 38),
        (-104, 34, 12, 30)):
        for i in range(w):
            for j in range(w):
                if i not in (0, w - 1) and j not in (0, w - 1):
                    continue
                top = h - 7 * abs(math.sin(i * 0.5 + j * 0.35 + x0)) - r.random() * 2
                for y in range(h):
                    if y <= top and ((i + j) % 3 == 0 or y % 4 == 0):
                        put(x0 - i, Y + y, z0 + j, 'gray_concrete' if y % 4 else 'light_gray_concrete')

    def car(x, z, body, slab, along=True):
        for a in range(5):
            for b in range(2):
                p = (x - a, z + b) if along else (x - b, z + a)
                put(p[0], Y, p[1], 'black_concrete' if a in (0, 4) and r.random() < 0.6 else body)
                if 1 <= a <= 3:
                    put(p[0], Y + 1, p[1], 'black_stained_glass' if a != 2 else body)
                    loose[p[0], Y + 2, p[1]] = slab
                else:
                    loose[p[0], Y + 1, p[1]] = slab

    car(-9, 3, 'orange_terracotta', 'cut_copper_slab')
    car(-19, -4, 'light_gray_concrete', 'smooth_stone_slab')
    car(-31, 2, 'red_terracotta', 'red_nether_brick_slab', False)
    car(-46, -3, 'cyan_terracotta', 'dark_prismarine_slab')
    car(-60, 2, 'white_concrete', 'smooth_quartz_slab')

    for i, x in enumerate(range(-6, -90, -16)):
        z = 5 if i % 2 else -5
        for h in range(5):
            put(x, Y + h, z, 'polished_deepslate_wall')
        for k in range(1, 3):
            put(x, Y + 5, z - (1 if z > 0 else -1) * k, 'polished_deepslate_slab')
        put(x, Y + 5, z, 'polished_deepslate')
        if i in (1, 3):
            loose[x, Y + 4, z - (2 if z > 0 else -2)] = 'lantern[hanging=true]'

    # A barricade with fires, close to the camera.
    for z, b in ((-4, 'sandstone_wall'), (-3, 'smooth_sandstone'), (4, 'smooth_sandstone'), (3, 'sandstone_wall')):
        put(-4, Y, z, b)
    for x, z in ((-5, -3), (-14, 4), (-27, -2)):
        put(x, Y, z, 'campfire[lit=true]')
    for x, z in ((-23, 4), (-38, -4), (-54, 4)):
        for h in range(4):
            put(x, Y + h, z, 'oak_log')
        for a in range(-2, 3):
            for b in range(-2, 3):
                for h in range(3, 6):
                    if abs(a) + abs(b) + abs(h - 4) < 4 and (a, b) != (0, 0) or h == 5 and abs(a) + abs(b) < 2:
                        put(x + a, Y + h, z + b, 'oak_leaves[persistent=true]')

    lines = [f'setblock {x} {y} {z} {b}' for (x, y, z), b in solid.items()]
    lines += [f'setblock {x} {y} {z} {b}' for (x, y, z), b in loose.items() if (x, y, z) not in solid]
    folder.mkdir(parents=True, exist_ok=True)
    parts = [lines[i:i + 20000] for i in range(0, len(lines), 20000)]
    for i, part in enumerate(parts):
        (folder / f'build{i}.mcfunction').write_text('\n'.join(part) + '\n')
    return len(lines), len(parts)