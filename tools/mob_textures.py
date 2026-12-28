"""Draws the skins of the special infected onto the boxes of their Java models.

The boxes and their places on the sheet are read from client/mob/*Model.java, so the two never drift apart.
python -B tools/mob_textures.py <assets/tmoa_outbreak/textures/entity folder>
python -B tools/mob_textures.py --pack    writes new texOffs numbers into the models after a box changed
Colours come in short ramps from dark to light. Noise lives in model space, so it runs on across the edges of a box.
"""
import math
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
MODELS = HERE.parent / 'src/main/java/dev/tmoa/outbreak/client/mob'
sys.path.insert(0, str(HERE))
from pixels import write_png  # noqa: E402

BOX = re.compile(r'\.texOffs\((\d+), (\d+)\)\.addBox\("(\w+)", ' + ', '.join([r'(-?[\d.]+)F'] * 6))
SHEET = re.compile(r'LayerDefinition\.create\(mesh, (\d+), (\d+)\)')
SIDES = ('top', 'bottom', 'right', 'front', 'left', 'back')


def ramp(text):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in text.split()]


BLOOD = ramp('1c0707 360b0b 56110f 7a1c17 9c3026')
MEAT = ramp('260c0c 451413 672220 87352f a5514a bd7468')
BONE = ramp('4a4030 75684c a0916c c4b78f ded4b2')
TOOTH, GUM, PIT = (201, 188, 148), (92, 24, 24), (14, 9, 10)


def hash3(x, y, z, seed):
    n = (x * 374761393 + y * 668265263 + z * 2147483647 + seed * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    n = ((n ^ (n >> 16)) * 2246822519) & 0xffffffff
    return ((n ^ (n >> 15)) & 0xffff) / 65535


def noise(p, scale, seed):
    x, y, z = (c / scale + 100 for c in p)
    ix, iy, iz = int(x), int(y), int(z)
    fx, fy, fz = (f * f * (3 - 2 * f) for f in (x - ix, y - iy, z - iz))
    total = 0
    for a, wa in ((0, 1 - fx), (1, fx)):
        for b, wb in ((0, 1 - fy), (1, fy)):
            for c, wc in ((0, 1 - fz), (1, fz)):
                total += hash3(ix + a, iy + b, iz + c, seed) * wa * wb * wc
    return total


def tone(colours, value):
    return colours[max(0, min(len(colours) - 1, int(value + 0.5)))]


def mix(a, b, k):
    return tuple(int(x + (y - x) * k + 0.5) for x, y in zip(a[:3], b[:3]))


class Face:
    """One side of one box as a small canvas."""

    def __init__(self, skin, x, y, w, h):
        self.skin, self.x, self.y, self.w, self.h = skin, x, y, w, h

    def put(self, x, y, colour):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.skin.pixels[self.y + y][self.x + x] = (0, 0, 0, 0) if colour is None else tuple(colour[:3]) + (255,)

    def get(self, x, y):
        return self.skin.pixels[self.y + y][self.x + x]

    def blend(self, x, y, colour, k):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h and self.get(x, y)[3]:
            self.put(x, y, mix(self.get(x, y), colour, k))

    def stamp(self, x, y, rows, colours):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in colours:
                    self.put(x + i, y + j, colours[ch])

    def gash(self, cx, cy, rx, ry, seed, colours=MEAT):
        """Torn skin: a dark rim, strands of muscle and a deep middle."""
        for y in range(self.h):
            for x in range(self.w):
                d = math.hypot((x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry) + (noise((x, y, 0), 2.4, seed) - 0.5) * 1.1 + (hash3(x,
                    y, 3, seed) - 0.5) * 0.2
                if d < 0.85:
                    strand = 2.9 if (x + (y + seed) // 3) % 2 else 1.4
                    self.put(x, y, tone(colours, strand + (noise((x, y, 9), 2.8, seed) - 0.5) * 2.4 + (hash3(x, y, 0, seed) - 0.5) * 0.8))
                elif d < 1.05:
                    self.put(x, y, BLOOD[1 + (hash3(x, y, 8, seed) > 0.6)])
                elif d < 1.4:
                    self.blend(x, y, BLOOD[2], 0.45)

    def splat(self, cx, cy, r, seed, k=0.75):
        for y in range(self.h):
            for x in range(self.w):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy) / r + (noise((x, y, 0), 2.2, seed) - 0.5) * 1.1
                if d < 0.75:
                    self.blend(x, y, BLOOD[1 + (hash3(x, y, 1, seed) > 0.55)], k)

    def drip(self, x, y, length, k=0.85):
        for i in range(length):
            self.blend(x, y + i, BLOOD[2 if i < length - 1 else 1], k)

    def ribs(self, x0, x1, y0, count, step=2):
        """Bone, shadow, bone: the shadow is what makes them read as ribs."""
        for i in range(count):
            for x in range(x0, x1):
                y = y0 + i * step + (0 if (x - x0) * (x1 - 1 - x) // 9 else 1)
                self.put(x, y, tone(BONE, 2.6 + hash3(x, y, 4, 9) - 0.4 * i / count))
                for d in range(1, step):
                    self.put(x, y + d, tone(BLOOD, 0.6 + hash3(x, y, 5, 9)))

    def vein(self, x, y, dx, dy, length, seed, colour, k=0.6):
        for i in range(length):
            self.blend(x, y, colour, k)
            turn = (hash3(i, seed, 7, 3) - 0.5) * 1.5
            x += dx + (turn if abs(dy) > abs(dx) else 0)
            y += dy + (turn if abs(dx) >= abs(dy) else 0)


class Skin:
    def __init__(self, model):
        self.file = MODELS / f'{model}Model.java'
        source = self.file.read_text(encoding='utf-8')
        self.width, self.height = map(int, SHEET.search(source).groups())
        self.boxes = {}
        for m in BOX.finditer(source):
            u, v = int(m[1]), int(m[2])
            box = (u, v, *(float(m[i]) for i in range(4, 7)), *(int(float(m[i])) for i in range(7, 10)))
            if self.boxes.setdefault(m[3], box) != box:
                raise ValueError(f'{model}: two different boxes are called {m[3]}')
        self.pixels = [[(0, 0, 0, 0)] * self.width for _ in range(self.height)]

    def check(self):
        used = {}
        for name in self.boxes:
            for side in SIDES:
                f = self.face(name, side)
                for y in range(f.y, f.y + f.h):
                    for x in range(f.x, f.x + f.w):
                        if x >= self.width or y >= self.height or used.setdefault((x, y), name) != name:
                            raise ValueError(f'{self.file.name}: {name} leaves the sheet or covers {used.get((x, y))} '
                                         f'at {x},{y}; run --pack')

    def face(self, name, side):
        u, v, _, _, _, w, h, d = self.boxes[name]
        return Face(self, *{'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h),
                            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}[side])

    def paint(self, names, colour):
        """colour(p, side, x, y, face) returns a colour, None for a hole or False to keep what is there."""
        for name in names.split():
            _, _, x0, y0, z0, w, h, d = self.boxes[name]
            for side in SIDES:
                f = self.face(name, side)
                for y in range(f.h):
                    for x in range(f.w):
                        i, j = x + 0.5, y + 0.5
                        p = {'top': (i, 0, d - j), 'bottom': (i, h, d - j), 'right': (0, j, d - i), 'front': (i, j, 0),
                             'left': (w, j, i), 'back': (w - i, j, d)}[side]
                        c = colour((p[0] + x0, p[1] + y0, p[2] + z0), side, x, y, f)
                        if c is not False:
                            f.put(x, y, c)

    def save(self, folder, name):
        write_png(folder / f'{name}.png', self.pixels)


LIGHT = {'top': 0.7, 'front': 0.1, 'right': -0.3, 'left': -0.3, 'back': -0.4, 'bottom': -1.3}


def shade(side, x, y, f):
    value = LIGHT[side]
    if side not in ('top', 'bottom'):
        value += 0.3 - 0.8 * y / f.h
        if f.w > 3 and x in (0, f.w - 1):
            value -= 0.5
        if f.h > 4 and y == f.h - 1:
            value -= 0.4
    return value


def skin(colours, seed, bias=0.0, blotch=None):
    """Mottled skin; blotch = (colour, where it starts, strength)."""
    middle = (len(colours) - 1) * 0.58 + bias

    def colour(p, side, x, y, f):
        value = middle + shade(side, x, y, f) + (noise(p, 4.5, seed) - 0.5) * 2.6 + (noise(p, 1.6, seed + 1) - 0.5) * 1.5
        c = tone(colours, value)
        if blotch:
            b = noise(p, 3.4, seed + 5)
            if b > blotch[1]:
                c = mix(c, blotch[0], blotch[2] * min(1, (b - blotch[1]) * 6))
        return c
    return colour


def cloth(colours, seed, keep=None, bias=0.0):
    """Long folds. keep(p, side, x, y, f) says where there still is cloth."""
    middle = (len(colours) - 1) * 0.55 + bias

    def colour(p, side, x, y, f):
        if keep and not keep(p, side, x, y, f):
            return False
        fold = noise((p[0] * 2.2, p[1] * 0.5, p[2] * 2.2), 3.6, seed)
        return tone(colours, middle + shade(side, x, y, f) + (fold - 0.5) * 3
            + (hash3(int(p[0] * 2), int(p[1] * 2), int(p[2] * 2), seed) - 0.5) * 0.9)
    return colour


def hem(length, jag, seed, holes=2.0):
    """Cloth down to a ragged line, with holes where the noise is highest."""
    def keep(p, side, x, y, f):
        if side == 'top':
            return True
        if side == 'bottom':
            return False
        return y < length + (noise((p[0] * 3, 0, p[2] * 3), 2.4, seed) - 0.5) * jag * 2 and noise(p, 2.6, seed + 3) < holes
    return keep


def spur(s, names):
    def colour(p, side, x, y, f):
        k = y / max(1, f.h - 1) if side not in ('top', 'bottom') else 0
        return mix(tone(BONE, 3.6 - k * 1.5 + LIGHT[side] * 0.7 + hash3(x, y, 0, 5) - 0.5), BLOOD[2], max(0, k - 0.45) * 1.2)
    s.paint(names, colour)


def brute():
    s = Skin('Brute')
    s.check()
    hide = ramp('241f1c 382f2a 50433a 68574a 7f6c5b 96826d a8957e')
    raw = ramp('220b0c 3b1213 581e1d 75302b 8f4840 a86a5c')
    jeans = ramp('15171b 1f2329 2b3139 38404a 48515b')
    shirt = ramp('1d1b18 2c2822 3c372e 4f493c 625b4a')
    bruise = ((74, 38, 52), 0.62, 0.55)
    s.paint('belly chest hump head jaw arm_l fore_l hand_l leg_r leg_l foot_r foot_l', skin(hide, 11, 0, bruise))
    # The grown arm has split its own skin.
    s.paint('arm_r fore_r', skin(raw, 23, 0.1))
    s.paint('arm_r fore_r', lambda p, side, x, y, f: skin(hide, 29, 0.2, bruise)(p, side, x, y, f) if noise(p, 4.2, 31) > 0.55 else False)
    # Trousers with a torn hem, and what is left of a shirt over the shoulders and round the waist.
    s.paint('leg_r', cloth(jeans, 41, hem(9.5, 2.6, 42, 0.74)))
    s.paint('leg_l', cloth(jeans, 43, hem(12.5, 2.2, 44, 0.76)))
    s.paint('belly', cloth(jeans, 45, lambda p, side, x, y, f: side == 'bottom' or side != 'top' and y > 9.4 + noise(p, 2.5, 46)))
    s.paint('chest', cloth(shirt, 47, lambda p, side, x, y, f: side != 'bottom' and p[0] > -7.5 + noise(p, 3, 49) * 6
        and p[1] < -6.5 + p[0] * 0.25 + noise(p, 3, 48) * 8
                           and noise(p, 3.2, 50) < 0.7))
    s.paint('hump', cloth(shirt, 47, lambda p, side, x, y, f: p[0] > -3 + noise(p, 3, 49) * 6 and noise(p, 3.2, 50) < 0.72))
    # Ribs on the open side of the chest, a hole in the belly.
    chest, belly = s.face('chest', 'front'), s.face('belly', 'front')
    chest.gash(16.5, 9.5, 7.5, 5.5, 61)
    chest.ribs(11, 22, 6, 4)
    chest.splat(6, 12, 3.5, 62)
    chest.gash(5, 5, 3, 2.6, 63)
    belly.gash(6, 5, 3.6, 3, 64)
    for x, y, n in ((4, 8, 4), (6, 7, 5), (8, 8, 3), (13, 0, 5), (15, 0, 7), (11, 0, 3)):
        belly.drip(x, y, n)
    for x, y, n in ((13, 13, 2), (17, 13, 2), (6, 7, 5), (4, 7, 6)):
        chest.drip(x, y, n)
    # Bone showing through the upper arm, stitches over the back.
    for side, x, y, rx, ry in (('front', 5, 8, 2.6, 4.5), ('right', 5, 9, 3, 5), ('back', 5, 7, 3.4, 4)):
        s.face('arm_r', side).gash(x, y, rx, ry, 70 + x)
    bone = s.face('arm_r', 'right')
    for y in range(5, 14):
        bone.put(5, y, tone(BONE, 3 - (y % 3) * 0.5))
        bone.put(4, y, BONE[1])
    fore = s.face('fore_r', 'front')
    fore.gash(6, 7, 3.4, 5, 75)
    for i, x in enumerate((2, 5, 7, 10)):
        fore.vein(x, 0, 0.1, 1, 15, 80 + i, BLOOD[1], 0.7)
        s.face('fore_r', 'right').vein(x, 0, -0.1, 1, 15, 84 + i, BLOOD[1], 0.7)
        s.face('fore_r', 'left').vein(x, 0, 0.1, 1, 15, 88 + i, BLOOD[1], 0.7)
        s.face('fore_r', 'back').vein(x, 0, 0.1, 1, 15, 92 + i, BLOOD[0], 0.7)
    s.face('fore_r', 'back').gash(7, 8, 4, 5.5, 79)
    back = s.face('chest', 'back')
    back.gash(17, 8, 4, 4.5, 77)
    for y in range(2, 14):
        back.put(9 + (y > 7), y, BLOOD[1])
        if y % 3 == 0:
            for x in (7, 8, 11):
                back.blend(x, y, (20, 18, 16), 0.8)
    for y in range(0, 6, 2):
        s.face('hump', 'back').put(8, y, BONE[2])
    spur(s, 'spur_a spur_b spur_c spur_d knuckle knuckle_b knuckle_c')
    s.paint('rib_a rib_b rib_c', lambda p, side, x, y, f: tone(BONE, 3.2 + LIGHT[side] + hash3(x, y, 1, 8) - 0.5 - (x == 0)))
    left = s.face('hand_l', 'front')
    left.splat(3, 3, 3, 90)
    for x in (1, 3, 5):
        for y in range(1, 5):
            left.blend(x, y, PIT, 0.6)
    # The face: one eye white and wide, the other a hole, lips gone.
    key = {'k': PIT, 'd': BLOOD[1], 'D': BLOOD[3], 'w': (214, 208, 180), 'p': (60, 16, 14), 't': TOOTH, 'g': GUM, 'b': BONE[3],
        's': hide[1], 'l': hide[5]}
    head = s.face('head', 'front')
    head.stamp(0, 0, ['.....Dd..', '....dbbd.', '.sss.dbd.', 'skkksssss', 'skwpskkks', 'skkksskks', '.s.kkk.s.', 'dgtgtgtgd',
        'ktktktktk'], key)
    s.face('jaw', 'front').stamp(0, 0, ['tktttktt', 'gdgggdgg', '.dD..dD.'], key)
    s.paint('jaw', lambda p, side, x, y, f: (tone(MEAT, 1 + hash3(x, y, 2, 6)) if 0 < x < f.w - 1 and y < f.h - 1 else TOOTH)
        if side == 'top' else False)
    s.face('head', 'bottom').gash(4.5, 4, 5, 5, 91, BLOOD)
    s.face('head', 'top').gash(6, 6, 2.6, 2.4, 92)
    s.face('head', 'left').splat(3, 3, 3.5, 93)
    for side in ('left', 'right'):
        s.face('head', side).stamp(0 if side == 'left' else 5, 7, ['tgtg', 'kktk'], key)
        s.face('jaw', side).splat(2, 1, 2.5, 94)
    return s


def screamer():
    s = Skin('Screamer')
    s.check()
    pale = ramp('2f3435 474e4e 626a68 7d8580 979d95 aeb2a7 c2c4b7')
    gown = ramp('2d3836 43524e 5b6e68 758a82 8fa299 a7b5aa')
    dark = ramp('0b0a0a 15120f 211c17 2f2820 40372c')
    s.paint('leg_r leg_l foot_r foot_l torso neck head jaw arm_r arm_l fore_r fore_l hand_r hand_l',
        skin(pale, 7, 0.2, ((88, 62, 92), 0.55, 0.55)))
    # Barefoot through the dirt.
    grime = skin(ramp('1f1b18 332d27 4a4239 5f564a'), 8)
    s.paint('leg_r leg_l foot_r foot_l', lambda p, side, x, y, f: grime(p, side, x, y, f) if p[1] > 13 or noise(p, 2.2, 9)
        + p[1] * 0.035 > 0.86 else False)
    # Starved: ribs under the skin, a hollow belly.
    torso = s.face('torso', 'front')
    for i in range(5):
        for x in range(8):
            if x not in (3, 4):
                torso.blend(x, 2 + i * 2, pale[0], 0.75)
                torso.blend(x, 1 + i * 2, pale[6], 0.35)
        torso.put(3 + i % 2, 2 + i * 2, pale[2])
    for side in ('left', 'right', 'back'):
        f = s.face('torso', side)
        for i in range(5):
            for x in range(f.w):
                if side != 'back' or x not in (3, 4):
                    f.blend(x, 2 + i * 2, pale[0], 0.65)
        if side == 'back':
            for y in range(13):
                f.put(3 + y % 2, y, pale[5 if y % 2 else 1])
    torso.gash(5.5, 9.5, 2, 2.4, 14)
    # The gown is torn open over the ribs and ends in strips.
    s.paint('gown', cloth(gown, 17, lambda p, side, x, y, f: side == 'top' and not 2 < x < 6 or side not in ('top', 'bottom')
        and noise(p, 2.4, 18) < 0.72
                          and not (side == 'front' and x > 1 + noise((0, y, 0), 2, 19) * 3
                              and x < 8 - noise((9, y, 0), 2, 20) * 2.5 and y < 11)))
    s.paint('skirt', cloth(gown, 21, hem(8.2, 3.6, 22, 0.76)))
    s.paint('sleeve_r', cloth(gown, 24, hem(4, 1.6, 25)))
    s.paint('sleeve_l', cloth(gown, 26, hem(2.4, 1.6, 27)))
    front = s.face('gown', 'front')
    for x, y, n in ((1, 0, 8), (6, 1, 9), (0, 3, 5), (7, 2, 7)):
        front.drip(x, y, n)
    skirt = s.face('skirt', 'front')
    skirt.splat(5, 1, 4, 31, 0.8)
    for x, n in ((2, 4), (4, 8), (5, 6), (7, 7)):
        skirt.drip(x, 1, n)
    s.face('skirt', 'back').splat(3, 6, 3.5, 32, 0.6)
    s.face('skirt', 'left').splat(3, 4, 2.6, 33, 0.6)
    for x, n in ((2, 6), (3, 9), (4, 8), (5, 4)):
        torso.drip(x, 0, n, 0.7)
    for x in range(3):
        s.face('neck', 'front').drip(x, 0, 6 - x, 0.75)
        s.face('neck', 'right').blend(x, 2, pale[0], 0.8)
        s.face('neck', 'left').blend(x, 3, pale[0], 0.8)
    # The face: two pits with a pin of light, no lips, blood down the chin.
    key = {'k': PIT, 'w': (224, 220, 196), 'd': BLOOD[1], 'D': BLOOD[3], 't': TOOTH, 'g': GUM, 's': pale[1], 'm': pale[2]}
    s.face('head', 'front').stamp(0, 0, ['.......', '.......', '.kk.kk.', 'skw.wks', '.kksk k'.replace(' ', 'k'), 'gtktktg'], key)
    s.face('jaw', 'front').stamp(0, 0, ['tktttkt', 'gdDgdDg', '.dD.dd.'], key)
    for side in ('left', 'right'):
        f = s.face('jaw', side)
        for x in range(6):
            f.put(x, 0, GUM if x % 2 else TOOTH)
        f.drip(0 if side == 'left' else 5, 0, 3)
        f = s.face('head', side)
        for x in range(4):
            near = x if side == 'left' else 6 - x
            f.put(near, 5, GUM if x % 2 else TOOTH)
            f.blend(near, 4, BLOOD[2], 0.5)

    def mouth(wanted):
        def colour(p, side, x, y, f):
            if side != wanted:
                return False
            return (TOOTH if (x + y) % 2 else GUM) if x in (0, f.w - 1) or y == f.h - 1 else tone(BLOOD, 1 + hash3(x, y, 0, 4))
        return colour
    s.paint('jaw', mouth('top'))
    s.paint('head', mouth('bottom'))
    s.paint('throat', lambda p, side, x, y, f: tone(BLOOD, 2.2 - abs(x - f.w / 2) * 0.2 - y * 0.6 + (x % 2) * 0.8)
        if side == 'front' else BLOOD[1])
    # Wet hair in strands, longer at the back, a few across the face.

    def hair(p, side, x, y, f):
        if side == 'bottom':
            return None
        strand = hash3(int(p[0] * 1.01 + 40), 0, int(p[2] * 1.01 + 40), 51)
        length = {'top': 99, 'back': 8 + strand * 5, 'front': (0.6 + strand * 1.4 if 1 < x < 6 else 6 + (strand - 0.4) * 6)}.get(side)
        if length is None:
            back = x / f.w if side == 'left' else 1 - x / f.w
            length = 4 + back * 6 + (strand - 0.5) * 6
        bald = side == 'top' and noise(p, 2.4, 52) > 0.66
        return None if y > length or bald else tone(dark, 1.6 + (strand - 0.5) * 3 + LIGHT[side] + (hash3(x, y, 0, 53) - 0.5) * 0.8)
    s.paint('hair', hair)

    # Long nails, blood up to the elbows.
    def fingers(p, side, x, y, f):
        if side in ('left', 'right'):
            if y > 2 and x % 2 == (side == 'left'):
                return None
            return PIT if y == 6 else mix(pale[3], BLOOD[2], 0.35 + 0.1 * y)
        return mix(pale[2], BLOOD[2], 0.5)
    for arm in ('r', 'l'):
        s.paint(f'hand_{arm}', fingers)
        for side in ('front', 'right', 'left', 'back'):
            f = s.face(f'fore_{arm}', side)
            for y in range(10):
                for x in range(2):
                    if hash3(x, y, ord(arm), 61) < y / 9 - 0.15:
                        f.blend(x, y, BLOOD[2], 0.6)
    for leg in ('leg_r', 'leg_l'):
        s.face(leg, 'front').splat(1.5, 10, 2, 71 + ord(leg[-1]), 0.6)
        s.face(leg, 'front').blend(1, 7, pale[0], 0.8)
    s.face('leg_l', 'front').drip(1, 1, 9, 0.6)
    return s


def stalker():
    s = Skin('Stalker')
    s.check()
    hide = ramp('1a171c 2b262d 403941 575059 6e6770 857e84 9a9396')
    everything = 'chest waist hips neck head jaw arm_r arm_l thigh_r thigh_l fore_r fore_l shin_r shin_l hand_r hand_l toes_r toes_l'
    s.paint(everything, skin(hide, 5, 0.1, ((92, 44, 48), 0.6, 0.6)))
    # Skin drawn tight over the ribs, open on one side.
    for side in ('left', 'right'):
        f = s.face('chest', side)
        for x in range(1, 10, 2):
            for y in range(1, 7):
                f.blend(x, y, hide[0], 0.8)
                f.blend(x - 1, y, hide[6], 0.35)
    f = s.face('chest', 'left')
    f.gash(5, 4, 3.6, 2.8, 14)
    for x in range(2, 9, 2):
        for y in range(2, 6):
            f.put(x, y, tone(BONE, 2.8 - y * 0.3))
    s.face('chest', 'right').gash(7, 3, 2, 2, 15)
    s.face('chest', 'top').gash(2.5, 6, 1.8, 3, 16)
    s.face('waist', 'left').gash(3, 2, 2.4, 1.6, 17)
    s.face('hips', 'top').gash(4.5, 2.5, 2, 1.8, 18)

    # A saw of vertebrae.
    def ridge(p, side, x, y, f):
        if side in ('left', 'right'):
            return None if y == 0 and x % 2 else tone(BONE, 2.6 - y * 1.4 + hash3(x, y, 0, 3) - 0.5)
        return None if side == 'top' and y % 2 else tone(BONE, 2.2)
    s.paint('spine spine_b', ridge)
    # Sinew along the limbs, elbows and knees worn to the bone, black claws.
    for name in ('arm_r', 'arm_l', 'thigh_r', 'thigh_l', 'fore_r', 'fore_l', 'shin_r', 'shin_l'):
        for side in ('front', 'back', 'left', 'right'):
            f = s.face(name, side)
            f.vein(f.w / 2, 1, 0.05, 1, f.h - 2, len(name) + ord(name[-1]) + len(side), MEAT[2], 0.55)
            joint = 0 if name[0] in 'at' else 1
            for x in range(f.w):
                f.blend(x, joint, BONE[2], 0.55)
                f.blend(x, joint + 1, BLOOD[2], 0.5)

    def claws(p, side, x, y, f):
        if side in ('top', 'bottom') and x % 2 and p[2] < -2.6:
            return None
        return (24, 20, 18) if p[2] < -4 else BONE[1] if p[2] < -3 else False
    s.paint('hand_r hand_l toes_r toes_l', claws)
    # A long face without a nose. The mouth runs back to the ears.
    key = {'k': PIT, 'e': (112, 100, 62), 's': hide[1], 'l': hide[5], 't': TOOTH, 'g': GUM, 'd': BLOOD[1], 'D': BLOOD[2]}
    s.face('head', 'front').stamp(0, 0, ['.s..s.', 'kksskk', 'kekkek', '.kddk.', 'tktktk'], key)
    s.face('jaw', 'front').stamp(0, 0, ['ktktk', 'dgDgd'], key)
    for side in ('left', 'right'):
        f, last = s.face('head', side), 8
        turn = (lambda x: x) if side == 'left' else (lambda x: last - x)
        for x in range(7):
            f.put(turn(x), 4, TOOTH if x % 2 else PIT)
            f.blend(turn(x), 3, BLOOD[1], 0.6)
        for x, y in ((0, 1), (0, 2), (1, 2)):
            f.put(turn(x), y, PIT)
        f.vein(turn(2), 0, 0.9 if side == 'left' else -0.9, 0.3, 6, 21, MEAT[2])
        f = s.face('jaw', side)
        for x in range(6):
            f.put(x if side == 'left' else 6 - x, 0, PIT if x % 2 else TOOTH)
    s.face('head', 'top').gash(3.5, 5, 2, 3, 23)
    s.paint('jaw', lambda p, side, x, y, f: (TOOTH if x in (0, f.w - 1) and y % 2 else tone(MEAT, 1 + hash3(x, y, 0, 2)))
        if side == 'top' else False)
    s.paint('head', lambda p, side, x, y, f: (TOOTH if x in (0, f.w - 1) and y % 2 else BLOOD[1]) if side == 'bottom' else False)
    return s


def stalker_eyes():
    """Same sheet, only the eyes. The layer adds light, so a dark colour is a dim glow."""
    s = Skin('Stalker')
    for x in (1, 4):
        s.face('head', 'front').put(x, 2, (104, 84, 38))
    return s


def bloater():
    s = Skin('Bloater')
    s.check()
    sick = ramp('2a2d1c 40442a 5a5f39 757a49 91945b aaab71 c0bd8a')
    tight = ramp('4a4a30 666541 827f52 9d9964 b7b17a cdc592')
    shirt = ramp('1f2226 2e3338 3f454b 52595e 676d70')
    trousers = ramp('1c1713 2a231c 3a3127 4b4033 5d5142')
    vein, pus = (72, 38, 66), ramp('5a2a26 7d4636 9a7043 bba45a d8cc8c')
    bruise = ((88, 52, 74), 0.6, 0.55)
    s.paint('chest head goitre jaw arm_r arm_l fore_r fore_l', skin(sick, 3, 0, bruise))
    s.paint('belly bulge bulge_b back side_r side_l sag', skin(tight, 9, 0.15, ((104, 66, 80), 0.6, 0.5)))
    s.paint('leg_r leg_l', skin(sick, 13, -0.4, bruise))
    s.paint('leg_r', cloth(trousers, 15, hem(7, 2, 16, 0.78)))
    s.paint('leg_l', cloth(trousers, 17, hem(5.5, 2.4, 18, 0.78)))
    s.paint('belly', cloth(trousers, 19, lambda p, side, x, y, f: side == 'bottom' or side != 'top' and y > 13.4 + noise(p, 2, 20) * 1.6))
    s.paint('sag', cloth(trousers, 19, lambda p, side, x, y, f: side == 'bottom' or side != 'top' and y > 0.4 + noise(p, 2, 20) * 2))
    # A shirt that no longer closes: shoulders, sleeves and two flaps down the sides.
    s.paint('chest', cloth(shirt, 25, lambda p, side, x, y, f: side == 'top' and noise(p, 3, 26) < 0.66 or side in ('left',
        'right', 'back') and noise(p, 3, 26) < 0.7
                           or side == 'front' and abs(x - 7.5) > 3.4 + y * 0.35 + noise(p, 2, 27)))
    s.paint('side_r side_l back', cloth(shirt, 28, lambda p, side, x, y,
        f: side not in ('top', 'bottom') and y < 3 + noise(p, 3, 29) * 9 and noise(p, 2.8, 30) < 0.68))
    s.paint('belly', cloth(shirt, 28, lambda p, side, x, y, f: side == 'top' or side != 'bottom' and y < 1.5 + noise(p, 3,
        29) * 6 and (side != 'front' or abs(x - 7.5) > 5)))
    s.paint('arm_r', cloth(shirt, 31, hem(6, 2, 32)))
    s.paint('arm_l', cloth(shirt, 33, hem(3.4, 2, 34)))
    # Veins creep in from the rim of the belly to where the skin is thinnest.
    bulge = s.face('bulge', 'front')
    for x, y, dx, dy, n, seed in ((0, 2, 1, 0.3, 7, 1), (0, 8, 1, -0.2, 6, 2), (13, 4, -1, 0.3, 6, 3), (13, 10, -1, -0.4, 8, 4),
        (4, 12, 0.2, -1, 6, 5), (9, 0, -0.2, 1, 5, 6), (2, 0, 0.4, 1, 5, 7)):
        bulge.vein(x, y, dx, dy, n, seed, vein)
    for side in ('left', 'right', 'back', 'front'):
        f = s.face('belly', side)
        for i in range(4):
            f.vein(i * 5 + 1, 15, 0.3 - 0.2 * i, -1, 9, 40 + i, vein, 0.5)
    for name, side in (('side_r', 'right'), ('side_l', 'left')):
        for i in range(3):
            s.face(name, side).vein(i * 4 + 1, 11, 0.2, -1, 8, 50 + i, vein, 0.6)
    # An old cut, sewn up and about to give way.
    tip = s.face('bulge_b', 'front')
    for x, y, dx, dy, n, seed in ((0, 1, 1, 0.4, 4, 8), (0, 6, 1, 0.1, 4, 9), (9, 3, -1, 0.2, 4, 10), (9, 8, -1, -0.4, 4, 11)):
        tip.vein(x, y, dx, dy, n, seed, vein)
    for y in range(9):
        x = 5 + int((noise((0, y, 0), 2, 61) - 0.5) * 3)
        tip.put(x, y, MEAT[4 if 2 < y < 7 else 2] if y != 4 else PIT)
        tip.blend(x - 1, y, BLOOD[2], 0.55)
        tip.blend(x + 1, y, BLOOD[2], 0.55)
        if y % 2 == 0:
            for k in (-2, -1, 1, 2):
                tip.blend(x + k, y, (22, 18, 20), 0.85)
        if y in (3, 5):
            tip.put(x + 1, y, pus[3])
    for x, n in ((6, 4), (8, 2), (5, 3)):
        bulge.drip(x, 13 - n, n)

    def boil(p, side, x, y, f):
        d = math.hypot(x + 0.5 - f.w / 2, y + 0.5 - f.h / 2) / max(f.w, f.h) * 2
        return tone(pus, 4.3 - d * 4 + LIGHT[side] * 0.5 + hash3(x, y, 0, 6) - 0.5)
    boils = [n for n in s.boxes if n.startswith('boil')]
    s.paint(' '.join(boils), boil)
    for n in boils:
        for side in ('front', 'back', 'left', 'right'):
            f = s.face(n, side)
            f.blend(f.w - 1, f.h - 1, BLOOD[2], 0.7)
            f.blend(0, 0, BLOOD[3], 0.4)
    # The face: slits in swollen flesh, bile running from an open mouth.
    bile = (150, 158, 52)
    key = {'k': PIT, 'w': (196, 190, 128), 's': sick[1], 'm': sick[2], 'l': sick[6], 't': TOOTH, 'g': GUM, 'd': BLOOD[1],
        'D': BLOOD[2], 'y': bile, 'Y': (110, 118, 36)}
    s.face('head', 'front').stamp(0, 0, ['..dD....', '.l....l.', 'mkk..kkm', '.kws.wk.', 'lmk..kml', '..mkkm..', 'gtktkktg'], key)
    s.face('jaw', 'front').stamp(0, 0, ['tktktk', 'gyYgyg'], key)
    s.paint('jaw', lambda p, side, x, y, f: (bile if noise(p, 2, 71) > 0.45 else MEAT[1]) if side == 'top' else False)
    s.paint('throat', lambda p, side, x, y, f: PIT if hash3(x, y, 0, 72) < 0.7 else BLOOD[1])
    f = s.face('goitre', 'front')
    for x, n in ((2, 2), (3, 3), (5, 3), (6, 2)):
        for y in range(n):
            f.blend(x, y, bile if y < n - 1 else key['Y'], 0.85)
    for x in (1, 4, 7):
        f.vein(x, 3, 0.2, -1, 3, 80 + x, vein, 0.5)
    for x, n in ((6, 4), (8, 6), (9, 3)):
        for y in range(n):
            s.face('chest', 'front').blend(x, y, bile, 0.6)
    s.face('head', 'top').gash(3, 5, 2, 2, 82)
    s.face('head', 'left').gash(5, 2.5, 1.8, 1.8, 83)
    for arm in ('fore_r', 'fore_l'):
        for side in ('front', 'left', 'right', 'back'):
            f = s.face(arm, side)
            f.vein(1, 0, 0.2, 1, 7, 90 + len(side), vein, 0.5)
            for x in range(4):
                f.blend(x, 7, PIT, 0.75 if x % 2 else 0.2)
    s.face('leg_r', 'front').splat(3, 5, 3, 95)
    return s


def pack(model):
    """Shelves, tallest box first."""
    s = Skin(model)
    x = y = shelf = 0
    places = {}
    for name, (_, _, _, _, _, w, h, d) in sorted(s.boxes.items(), key=lambda b: -(b[1][6] + b[1][7])):
        width, height = 2 * (w + d), h + d
        if x + width > s.width:
            x, y, shelf = 0, y + shelf, 0
        places[name] = (x, y)
        x, shelf = x + width, max(shelf, height)
    if y + shelf > s.height:
        raise ValueError(f'{model}: needs {y + shelf} rows')
    source = s.file.read_text(encoding='utf-8')
    source = re.sub(r'\.texOffs\(\d+, \d+\)\.addBox\("(\w+)"', lambda m: '.texOffs({}, {}).addBox("{}"'.format(*places[m[1]], m[1]), source)
    s.file.write_text(source, encoding='utf-8', newline='\n')
    print(model, 'uses', y + shelf, 'of', s.height, 'rows')


def draw_all(folder):
    for make in (brute, screamer, stalker, stalker_eyes, bloater):
        make().save(Path(folder), make.__name__)


if __name__ == '__main__':
    if sys.argv[1] == '--pack':
        for model in ('Brute', 'Screamer', 'Stalker', 'Bloater'):
            pack(model)
    else:
        draw_all(sys.argv[1])
