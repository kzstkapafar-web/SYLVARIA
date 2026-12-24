#!/usr/bin/env python3
"""Генератор всех текстур Sylvaria. Запуск из корня проекта: python3 tools/textures.py"""
import math, random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/sylvaria/textures"

def hx(s, a=255):
    s = s.lstrip('#'); return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)

def ramp(*cols): return [hx(c) for c in cols]

# Палитры: тени уходят в синий/фиолетовый, света в тёплый/бирюзовый
WOOD   = ramp('#1b0f2b', '#2a1840', '#3a2456', '#4c316b', '#634283')
PLANK  = ramp('#3b2358', '#56347a', '#6d4593', '#855aab', '#a074c2')
STRIP  = ramp('#6b4a8c', '#85619f', '#9d78b4', '#b591c7', '#cfaedb')
LEAF   = ramp('#1a1240', '#2d1d63', '#472a86', '#6a3aa8', '#9a5fd0', '#d59cf2')
MOSS   = ramp('#0d2b33', '#134348', '#1c6158', '#2a8267', '#46a878', '#8fe0a0')
SOIL   = ramp('#1a1220', '#271a2e', '#35243c', '#46304b', '#5a405c')
STONE  = ramp('#0b0a12', '#14121e', '#1e1b2b', '#2a263a', '#39344c', '#4b4560')
BLOOD  = ramp('#3a0712', '#6e0d1c', '#a81524', '#de2b32', '#ff6a55', '#ffc2a0')
CYAN   = ramp('#10245c', '#1f4f9c', '#2f8fd0', '#5fd0ee', '#b5f4ff', '#ffffff')
VIOLET = ramp('#220e4a', '#43187e', '#7029b8', '#a84ee6', '#dc92ff', '#f8e0ff')
TEAL   = ramp('#06282c', '#0b4a48', '#12776a', '#21ac8c', '#5fe3b4', '#d0ffe8')
STEM   = ramp('#43365e', '#66568a', '#8f80b0', '#bcb0d6', '#e6def5')

def new(w=16, h=16): return Image.new('RGBA', (w, h), (0, 0, 0, 0))

def save(img, rel):
    p = ROOT / rel; p.parent.mkdir(parents=True, exist_ok=True); img.save(p)

def vnoise(seed, cells, size=16):
    """Бесшовный value noise 0..1."""
    r = random.Random(seed)
    g = [[r.random() for _ in range(cells)] for _ in range(cells)]
    s = lambda t: t * t * (3 - 2 * t)
    def f(x, y):
        u, v = x * cells / size, y * cells / size
        i, j = int(u), int(v); fu, fv = s(u - i), s(v - j)
        a, b = g[j % cells][i % cells], g[j % cells][(i + 1) % cells]
        c, d = g[(j + 1) % cells][i % cells], g[(j + 1) % cells][(i + 1) % cells]
        return (a + (b - a) * fu) * (1 - fv) + (c + (d - c) * fu) * fv
    return f

def pick(r, t): return r[max(0, min(len(r) - 1, int(t)))]

def noisy(pal, seed, lo=1, hi=3, cells=5):
    img = new(); a, b = vnoise(seed, cells), vnoise(seed + 1, 8)
    for y in range(16):
        for x in range(16):
            t = a(x, y) * .65 + b(x, y) * .35
            img.putpixel((x, y), pick(pal, lo + t * (hi - lo + 1) - .2))
    return img

# ---------- дерево
def bark():
    img = new(); r = random.Random(3); wob = vnoise(4, 4)
    cols = [2, 3, 2, 0, 2, 3, 3, 1, 0, 2, 3, 2, 1, 0, 3, 2]
    for y in range(16):
        for x in range(16):
            sx = (x + int(wob(x, y) * 2.4 - 1.2)) % 16
            t = cols[sx] + (1 if r.random() < .08 else 0)
            img.putpixel((x, y), pick(WOOD, t))
    for _ in range(4):  # биолюминесцентные прожилки
        x, y = r.randrange(16), r.randrange(16)
        for k in range(3): img.putpixel((x, (y + k) % 16), TEAL[3 if k == 1 else 2])
    return img

def rings(pal, bark_pal, seed):
    img = new(); n = vnoise(seed, 4)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = max(abs(dx), abs(dy)) * .6 + math.hypot(dx, dy) * .4 + n(x, y) * .9
            if max(abs(dx), abs(dy)) > 6.5: c = bark_pal[1 + (x + y) % 2]
            else: c = pal[3 if int(d) % 3 else 1]
            img.putpixel((x, y), c)
    img.putpixel((7, 7), pal[4]); img.putpixel((8, 8), pal[0])
    return img

def planks():
    img = new(); n = vnoise(7, 8); joints = [11, 4, 13, 7]
    for y in range(16):
        b = y // 4
        for x in range(16):
            t = 2 + (n(x * .4, y * 2.0) > .62) - (n(x * .5 + 5, y * 1.7) < .33)
            if y % 4 == 0: t += 1
            if y % 4 == 3: t = 0
            if x == joints[b] and y % 4 != 3: t = 0
            if x == (joints[b] + 1) % 16 and y % 4 != 3: t = 3
            img.putpixel((x, y), PLANK[t])
    return img

def stripped():
    img = new(); n = vnoise(9, 8); cols = [2, 3, 3, 2, 1, 2, 3, 4, 3, 2, 2, 1, 3, 3, 2, 1]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), pick(STRIP, cols[x] + (n(x * 2, y * .5) > .7) - (n(x, y) < .2)))
    return img

def clumps(pal, seed, holes=True):
    img = new(); r = random.Random(seed)
    if not holes:
        img = noisy(pal, seed, 1, 2)
    def dot(x, y, c): img.putpixel((x % 16, y % 16), c)
    for gy in range(0, 16, 3):
        for gx in range(0, 16, 3):
            x, y = gx + r.randrange(3), gy + r.randrange(3); t = r.choice([2, 2, 3, 3, 4])
            for dx, dy in [(1, 0), (0, 1), (1, 1), (2, 1), (1, 2)]: dot(x + dx, y + dy, pal[t - 1])
            for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]: dot(x + dx, y + dy, pal[t])
            dot(x, y, pal[min(t + 1, len(pal) - 1)])
    return img

def leaves():
    img = clumps(LEAF, 11); r = random.Random(12)
    for _ in range(4): img.putpixel((r.randrange(16), r.randrange(16)), CYAN[4])
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3] == 0 and r.random() < .55: img.putpixel((x, y), LEAF[0])
    return img

# ---------- почва
def soil():
    img = noisy(SOIL, 21, 1, 3); r = random.Random(22)
    for _ in range(9):
        x, y = r.randrange(15), r.randrange(15)
        img.putpixel((x, y), SOIL[4]); img.putpixel((x + 1, y + 1), SOIL[0])
    return img

def grass_top():
    img = noisy(MOSS, 23, 2, 3); r = random.Random(24)
    for _ in range(22):
        x, y = r.randrange(16), r.randrange(16)
        img.putpixel((x, y), MOSS[4]); img.putpixel((x, (y + 1) % 16), MOSS[1])
    for _ in range(4): img.putpixel((r.randrange(16), r.randrange(16)), MOSS[5])
    return img

def grass_side():
    img = soil(); top = grass_top(); r = random.Random(25)
    for x in range(16):
        d = r.choice([3, 3, 4, 4, 5, 6])
        for y in range(d): img.putpixel((x, y), top.getpixel((x, y)))
        img.putpixel((x, d), MOSS[1])
    return img

# ---------- камень храма
def bricks(seed, cracked=False):
    img = new(); n = vnoise(seed, 8); r = random.Random(seed)
    for y in range(16):
        row = y // 4; off = 4 if row % 2 else 0
        for x in range(16):
            bx = (x + off) % 8
            t = 3 + (n(x, y) > .66) - (n(x, y) < .3)
            if y % 4 == 0 or bx == 0: t += 1
            if y % 4 == 2: t -= 1
            if y % 4 == 3 or bx == 7: t = 0
            img.putpixel((x, y), pick(STONE, t))
    if cracked:
        for sx, sy, ln in [(3, 0, 12), (11, 7, 9), (13, 2, 5)]:
            x, y = sx, sy
            for _ in range(ln):
                img.putpixel((x % 16, y % 16), STONE[0]); img.putpixel(((x + 1) % 16, y % 16), STONE[4])
                x += r.choice([-1, 0, 1]); y += 1
    return img

GLYPH = ["...##...",
         "..#..#..",
         ".#.##.#.",
         "#..##..#",
         "...##...",
         ".#.##.#.",
         "..####..",
         "...##..."]

def stamp(img, glyph, ox, oy, core, halo=None):
    pts = {(ox + x, oy + y) for y, row in enumerate(glyph) for x, c in enumerate(row) if c == '#'}
    if halo:
        for x, y in pts:
            for dx, dy in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
                p = (x + dx, y + dy)
                if p not in pts and 0 <= p[0] < 16 and 0 <= p[1] < 16: img.putpixel(p, halo)
    for x, y in pts: img.putpixel((x, y), core)

def runed():
    base = bricks(31); glow = new()
    stamp(base, GLYPH, 4, 4, BLOOD[3], BLOOD[0]); stamp(glow, GLYPH, 4, 4, BLOOD[4])
    return base, glow

def rune_floor():
    base = noisy(STONE, 33, 1, 2); glow = new()
    for i in range(16):
        for a, b in [(i, 0), (0, i)]: base.putpixel((a, b), STONE[4])
        for a, b in [(i, 15), (15, i)]: base.putpixel((a, b), STONE[0])
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d in (6, 2) or (d < 9 and d > 7 and (x in (7, 8) or y in (7, 8))):
                base.putpixel((x, y), BLOOD[2]); glow.putpixel((x, y), BLOOD[3 if d == 6 else 4])
    return base, glow

def pillar_side():
    img = new(); cols = [1, 3, 4, 2, 0, 3, 4, 2, 0, 3, 4, 2, 0, 3, 2, 1]
    n = vnoise(35, 8)
    for y in range(16):
        for x in range(16):
            t = cols[x] - (n(x, y) < .25)
            if y in (0, 14): t = 5 if 0 < x < 15 else 3
            if y in (1, 15): t = 1
            img.putpixel((x, y), pick(STONE, t))
    for x in range(16): img.putpixel((x, 2), BLOOD[1])
    return img

def pillar_top():
    img = new()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            t = {0: 3, 1: 2, 2: 0, 3: 4, 4: 3, 5: 1, 6: 4, 7: 2}[int(d)]
            img.putpixel((x, y), STONE[t])
    for x, y in [(7, 7), (8, 7), (7, 8), (8, 8)]: img.putpixel((x, y), BLOOD[2])
    return img

def altar_parts():
    side = bricks(41); top = pillar_top(); glow = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if 4.4 < d < 5.6 or d < 1.8:
                top.putpixel((x, y), BLOOD[2]); glow.putpixel((x, y), BLOOD[4 if d < 1.8 else 3])
    for x, y in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        top.putpixel((x, y), BLOOD[3]); glow.putpixel((x, y), BLOOD[4])
    return side, top, glow

def frame():
    img = bricks(43); glow = new(); r = random.Random(44); top = grass_top()
    for x in range(16):
        for y in range(r.choice([1, 2, 2, 3, 4])): img.putpixel((x, y), top.getpixel((x, y)))
    g = ["..##..", ".#..#.", "#.##.#", "#.##.#", ".#..#.", "..##.."]
    stamp(img, g, 5, 6, TEAL[3], TEAL[0]); stamp(glow, g, 5, 6, TEAL[4])
    return img, glow

# ---------- растения (нарисованы вручную)
def art(rows, pals):
    img = new()
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': img.putpixel((x, y), pals[c])
    return img

def glow_of(img, keys, pals):
    out = new(); wanted = {pals[k] for k in keys}
    for y in range(img.height):
        for x in range(img.width):
            if img.getpixel((x, y)) in wanted: out.putpixel((x, y), img.getpixel((x, y)))
    return out

FLOWERS = {
'star': (["................",
          ".......c........",
          ".......d........",
          "...b..cdc..b....",
          "....c.cdc.c.....",
          ".....cdedc......",
          "..bcddefeddcb...",
          ".....cdedc......",
          "....c.cdc.c.....",
          "...b...g...b....",
          ".......g........",
          "..h....g........",
          "..ih...g...hh...",
          "...ih..g..hi....",
          "....ih.g.hi.....",
          ".....ihghi......"], VIOLET, 'def'),
'bell': (["................",
          "......ggg.......",
          ".....g...g......",
          "....bcb...g.....",
          "...bcddb..g.....",
          "..bcdeddb.g.....",
          "..bcddddb.g.....",
          "..bdbffbdbg.....",
          "......e...g.....",
          "..........g.....",
          "..........g.hh..",
          ".hh.......ghi...",
          "..ih......gi....",
          "...ih....gi.....",
          "....ih..ghi.....",
          ".....ihhghh....."], CYAN, 'def'),
'spiky': (["................",
           "................",
           "................",
           "...b...d...b....",
           "...cb..d..bc....",
           "....cb.d.bc.....",
           "..d..ccdcc..d...",
           "...dccdfdccd....",
           ".bbbcdfffdcbbb..",
           ".....ccdcc......",
           ".......g........",
           "..h....g....h...",
           "..ih...g...hi...",
           "...iihhg.hhii...",
           ".....iighii.....",
           "......ihi......."], BLOOD, 'df'),
'cluster': (["................",
             ".......g........",
             ".....ggg.bcb....",
             "....g..g.cdc....",
             "...bcb.ggbefb...",
             "...cdc.g........",
             "..befb.g..bcb...",
             ".......ggggdc...",
             "..bcb..g..befb..",
             "..cdcggg........",
             ".befb..g....h...",
             ".......g...hi...",
             "..hh...g..hi....",
             "...ih..g.hi.....",
             "....ihhghi......",
             ".....iighi......"], TEAL, 'def'),
}

def flower(name):
    rows, pal, glow = FLOWERS[name]
    pals = {'b': pal[2], 'c': pal[3], 'd': pal[4], 'e': pal[5], 'f': pal[5],
            'g': MOSS[3], 'h': MOSS[4], 'i': MOSS[2]}
    img = art(rows, pals)
    return img, glow_of(img, glow, pals)

SAPLING = ["................",
           "......dd........",
           ".....deed..cc...",
           "....cddddccddc..",
           "..cc.cddccdeec..",
           ".cddc.cg.cddc...",
           ".cdeec.g..cc....",
           "..cddccg.g......",
           "...cc..gg.......",
           ".......g..cc....",
           ".......g.cdd....",
           ".......ggcc.....",
           "......wg........",
           "......wg........",
           ".....wwxx.......",
           "....ww..xx......"]

def sapling():
    return art(SAPLING, {'c': LEAF[3], 'd': LEAF[4], 'e': LEAF[5], 'g': WOOD[4], 'w': WOOD[3], 'x': WOOD[2]})

# ---------- грибы, кристаллы, стручок
def cap(seed=51):
    img = noisy(VIOLET, seed, 2, 3); r = random.Random(seed)
    for x, y in [(2, 3), (9, 1), (12, 9), (5, 11), (1, 13), (8, 6)]:
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]:
            img.putpixel(((x + dx) % 16, (y + dy) % 16), CYAN[4 if dx + dy < 2 else 3])
    glow = new()
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y)) in (CYAN[3], CYAN[4]): glow.putpixel((x, y), img.getpixel((x, y)))
    return img, glow

def gills():
    img = new()
    for y in range(16):
        for x in range(16):
            a = math.atan2(y - 7.5, x - 7.5)
            img.putpixel((x, y), TEAL[4 if int((a + math.pi) * 5) % 2 else 2])
    return img

def mush_stem():
    img = new(); n = vnoise(53, 8); cols = [2, 3, 3, 4, 3, 2, 3, 4, 4, 3, 2, 2, 3, 3, 2, 1]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), pick(STEM, cols[x] - (n(x * 2, y * .6) < .28)))
    return img

def crystal():
    img = new(); n = vnoise(55, 4)
    for y in range(16):
        for x in range(16):
            band = (x * 2 + y) % 16
            t = 2 + (band < 6) + (band < 2) - (band > 12) + (n(x, y) > .7)
            img.putpixel((x, y), pick(CYAN, t))
    return img

def altar_crystal():
    src = crystal(); img = new()
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), BLOOD[CYAN.index(src.getpixel((x, y)))])
    return img

def crystal_block():
    img = new(); r = random.Random(57)
    seeds = [(r.uniform(0, 16), r.uniform(0, 16), r.choice([2, 2, 3, 3])) for _ in range(9)]
    def cell(x, y):
        def d(i):
            dx = min(abs(x - seeds[i][0]), 16 - abs(x - seeds[i][0]))
            dy = min(abs(y - seeds[i][1]), 16 - abs(y - seeds[i][1]))
            return dx * dx + dy * dy
        return min(range(9), key=d)
    for y in range(16):
        for x in range(16):
            c = cell(x, y); t = seeds[c][2]
            if cell((x - 1) % 16, y) != c or cell(x, (y - 1) % 16) != c: t += 1
            img.putpixel((x, y), pick(CYAN, t))
    return img

# ---------- портал, предметы, GUI, частицы
def portal(frames=32):
    img = new(16, 16 * frames)
    for f in range(frames):
        p = f / frames * math.tau
        for y in range(16):
            for x in range(16):
                u, v = x / 16 * math.tau, y / 16 * math.tau
                a = math.sin(u + 2 * math.sin(v + p)) + math.sin(2 * v - p + math.sin(2 * u)) + math.sin(u + v + p)
                t = (a + 3) / 6
                c = pick(TEAL, 1 + t * 4.5) if math.sin(v * 2 + u - p) > 0 else pick(VIOLET, 1 + t * 4.5)
                img.putpixel((x, y + f * 16), c[:3] + (int(150 + 90 * t),))
    return img

def shard(frames=4):
    rows = ["................",
            "........a.......",
            ".......aea......",
            "......aedb......",
            "......aedb......",
            ".....aedcba.....",
            ".....aedcba.....",
            "....aedfccba....",
            "....aeffcbba....",
            "....adffccba....",
            ".....adccbba....",
            ".....addcba.....",
            "......acbba.....",
            "......acba......",
            ".......aba......",
            "........a......."]
    img = new(16, 16 * frames)
    for f in range(frames):
        k = [0, 1, 2, 1][f]
        im = art(rows, {'a': BLOOD[0], 'b': BLOOD[1], 'c': BLOOD[2], 'd': BLOOD[3], 'e': BLOOD[4],
                        'f': pick(BLOOD, 3 + k)})
        img.paste(im, (0, 16 * f))
    return img

def book():
    img = new()
    for y in range(1, 15):
        for x in range(2, 14):
            c = STONE[2]
            if x in (2,): c = STONE[0]
            elif x == 3: c = STONE[4]
            if y in (1, 14) or x == 13: c = BLOOD[1]
            if x == 12 and 1 < y < 14: c = STEM[3 if y % 2 else 2]
            img.putpixel((x, y), c)
    stamp(img, ["..#..", ".###.", "#.#.#", ".###.", "..#.."], 5, 5, BLOOD[3], BLOOD[0])
    return img

def book_gui():
    w, h = 192, 256; img = new(w, h); r = random.Random(61); r2 = vnoise(62, 16, 64)
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            if e < 2: c = STONE[0]
            elif e < 8: c = BLOOD[1] if e in (4, 5) else STONE[2 if r.random() < .5 else 1]
            elif e < 10: c = STONE[0]
            else:
                # пергамент тёмный: текст в GUI светлый, контраст должен сохраняться
                t = r2(x % 64, y % 64)
                c = (int(30 + 12 * t), int(19 + 8 * t), int(27 + 9 * t), 255)
                if e < 22: c = tuple(int(v * (.7 + (e - 10) / 40)) for v in c[:3]) + (255,)
            img.putpixel((x, y), c)
    for cx, cy in [(5, 5), (w - 6, 5), (5, h - 6), (w - 6, h - 6)]:
        for dy in range(-4, 5):
            for dx in range(-4, 5):
                d = abs(dx) + abs(dy)
                if d <= 4: img.putpixel((cx + dx, cy + dy), BLOOD[4 - d if d > 0 else 4])
    return img

def blood_moon(s=64):
    img = new(s, s); n = vnoise(71, 8, s); m = vnoise(72, 16, s); c = (s - 1) / 2; R = s * .34
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - c, y - c)
            if d <= R:
                light = 1 - math.hypot(x - c + R * .35, y - c + R * .35) / (R * 2)
                t = light * 4.6 - (n(x, y) > .62) - (m(x, y) > .7)
                img.putpixel((x, y), pick(BLOOD, t + .4))
            elif d < s / 2:
                a = (1 - (d - R) / (s / 2 - R)) ** 2
                img.putpixel((x, y), BLOOD[2][:3] + (int(150 * a),))
    return img

def soft(s, power, peak, wob=0.0, seed=0):
    img = new(s, s); n = vnoise(seed, 4, s); c = (s - 1) / 2
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - c, y - c) / (s / 2) + (n(x, y) - .5) * wob
            a = max(0, 1 - d) ** power
            img.putpixel((x, y), (255, 255, 255, int(peak * min(1, a))))
    return img

def main():
    b = 'block/'
    save(bark(), b + 'sylvaria_log.png'); save(rings(PLANK, WOOD, 5), b + 'sylvaria_log_top.png')
    save(stripped(), b + 'sylvaria_stripped_log.png'); save(rings(STRIP, PLANK, 6), b + 'sylvaria_stripped_log_top.png')
    save(planks(), b + 'sylvaria_planks.png'); save(leaves(), b + 'sylvaria_leaves.png')
    save(soil(), b + 'sylvaria_soil.png'); save(grass_top(), b + 'sylvaria_grass_top.png')
    save(grass_side(), b + 'sylvaria_grass_side.png'); save(sapling(), b + 'sylvaria_sapling.png')
    save(bricks(31), b + 'sylvaria_dark_bricks.png'); save(bricks(37, True), b + 'sylvaria_temple_stone_cracked.png')
    for name, fn in [('sylvaria_dark_bricks_runed', runed), ('sylvaria_rune_floor', rune_floor), ('portal_frame', frame)]:
        base, glow = fn(); save(base, b + name + '.png'); save(glow, b + name + '_glow.png')
    save(pillar_side(), b + 'sylvaria_temple_pillar.png'); save(pillar_top(), b + 'sylvaria_temple_pillar_top.png')
    side, top, glow = altar_parts()
    save(side, b + 'sylvaria_altar_side.png'); save(top, b + 'sylvaria_altar_top.png'); save(glow, b + 'sylvaria_altar_top_glow.png')
    for n in FLOWERS:
        img, glow = flower(n)
        save(img, b + f'sylvaria_flower_{n}.png'); save(glow, b + f'sylvaria_flower_{n}_glow.png')
    c, cg = cap()
    save(c, b + 'sylvaria_mushroom_cap.png'); save(cg, b + 'sylvaria_mushroom_cap_glow.png')
    save(gills(), b + 'sylvaria_mushroom_gills.png'); save(mush_stem(), b + 'sylvaria_mushroom_stem.png')
    save(crystal(), b + 'sylvaria_glow_crystal.png'); save(altar_crystal(), b + 'sylvaria_altar_crystal.png')
    save(crystal_block(), b + 'sylvaria_crystal_block.png')
    save(portal(), b + 'sylvaria_portal.png')
    (ROOT / b / 'sylvaria_portal.png.mcmeta').write_text('{"animation": {"frametime": 2, "interpolate": true}}\n')
    save(shard(), 'item/sylvaria_cursed_shard.png'); save(book(), 'item/sylvaria_cursed_book.png')
    save(book_gui(), 'gui/cursed_book_background.png'); save(blood_moon(), 'gui/blood_moon.png')
    for i, p in enumerate([2.6, 2.1, 1.7, 2.2]): save(soft(8, p, 235), f'particle/sylvaria_haze_{i}.png')
    save(soft(32, 1.4, 90, .5, 81), 'particle/sylvaria_mist_0.png')
    # старые файлы, которые больше не нужны
    for old in ['block/sylvaria_glow_mushroom.png', 'block/sylvaria_glow_mushroom.png.mcmeta',
                'block/sylvaria_glow_mushroom_emissive.png', 'block/sylvaria_glow_mushroom_emissive.png.mcmeta',
                'block/sylvaria_glow_crystal_emissive.png', 'block/sylvaria_glow_pod.png',
                'block/sylvaria_glow_pod_emissive.png', 'item/sylvaria_glow_mushroom.png']:
        (ROOT / old).unlink(missing_ok=True)

if __name__ == '__main__':
    main()
