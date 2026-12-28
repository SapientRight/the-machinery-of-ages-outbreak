"""Writes PNG files and draws small icons from letters. Each letter is one fixed colour. Standard library only."""
import struct
import zlib

PALETTE = {
    # grey metal
    '0': '1d1d1f', '1': '37383b', '2': '5c5e62', '3': '828488', '4': 'a8aaad', '5': 'd3d5d7', '6': 'ffffff',
    # glass and cork
    'q': '5b8fcb', 'Q': '86b3e2', 'h': 'd9edfd', 'c': 'a8451d', 'C': 'd4693f', 'x': 'dfae9e',
    # leather and wood
    'l': '371c0d', 'L': '633618', 'm': '8a4f27', 'M': 'ad6d3b', 'n': 'd09a62',
    # gauze and paper
    'p': '7d705a', 'P': 'b3a589', 'o': 'd8cdb2', 'O': 'f1ead6',
    # red and blood
    'r': '4b0d0f', 'R': '861a1a', 's': 'b52d26', 'S': 'd8564a',
    'b': '38050a', 'B': '680b13', 'd': '92161f', 'D': 'bd3a40',
    # gold
    'g': '6d3807', 'G': 'ab6410', 'y': 'e3ad1c', 'Y': 'fbec63',
    # teal, green, violet, blue, amber
    't': '10363c', 'T': '1b6166', 'u': '2f948c', 'U': '76cfbb',
    'e': '20481c', 'E': '3f8434', 'f': '6fb457', 'F': 'b3e295',
    'i': '372158', 'I': '684691', 'j': '9674c4', 'J': 'cfb5ec',
    'k': '1d3060', 'K': '33589c', 'z': '5789d2', 'Z': 'a7cdf4',
    'a': '732c0c', 'A': 'bb5815', 'H': 'e68a27', 'N': 'fbc96c',
    # skin
    'X': '683926', 'V': 'a96d4d', '7': 'd19570', '8': 'eec09a',
}
PALETTE = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in PALETTE.items()}
PALETTE['.'] = (0, 0, 0, 0)


def write_png(path, pixels):
    height, width = len(pixels), len(pixels[0])
    raw = b''.join(b'\0' + b''.join(bytes(p) for p in row) for row in pixels)

    def chunk(kind, data):
        body = kind + data
        return struct.pack('>I', len(data)) + body + struct.pack('>I', zlib.crc32(body))

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b'\x89PNG\r\n\x1a\n'
                     + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
                     + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def draw(rows):
    """Colour a letter grid and centre it on a 16x16 canvas."""
    width = max(map(len, rows))
    rows = [r.ljust(width, '.') for r in rows]
    used = [x for x in range(width) if any(r[x] != '.' for r in rows)]
    rows = [r[used[0]:used[-1] + 1] for r in rows if r.strip('.')]
    w, h = len(rows[0]), len(rows)
    if w > 16 or h > 16:
        raise ValueError(f'sprite is {w}x{h}')
    left, top = (16 - w) // 2, (16 - h) // 2
    out = [[PALETTE['.']] * 16 for _ in range(16)]
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            out[top + y][left + x] = PALETTE[ch]
    return out
