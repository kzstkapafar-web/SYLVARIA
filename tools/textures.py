#!/usr/bin/env python3
"""Текстуры Sylvaria 32x32: материал = карта высот + цвет из палитры + единый свет сверху-слева.
Запуск из корня проекта: python3 tools/textures.py   (нужны numpy и Pillow)"""
import json, math, random
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/sylvaria/textures"
S = 32
Y, X = np.mgrid[0:S, 0:S].astype(float)

def ramp(*anchors, n=12):
    a = np.array([[int(h[i:i+2], 16) for i in (0, 2, 4)] for h in anchors], float)
    t = np.linspace(0, len(a) - 1, n); i = np.minimum(t.astype(int), len(a) - 2); f = (t - i)[:, None]
    return (a[i] * (1 - f) + a[i + 1] * f).round().astype(np.uint8)

BARK  = ramp('0c0618', '1d0f30', '33204d', '4b2f68', '6a4587', '8e66a8')
PLANK = ramp('1f1036', '3a2259', '573578', '764b97', '9867b4', 'c18fd4')
PALE  = ramp('4a2f68', '6f4f8e', '9674ae', 'b899c9', 'd9bfe0', 'f6e6f4')
LEAF  = ramp('0b0724', '1b1146', '37206e', '5d2f98', '8c49bd', 'c377dc', 'f0b8f4')
MOSS  = ramp('04141d', '09303a', '10524e', '1b775f', '2fa070', '63cb88', 'c4f4b4')
SOIL  = ramp('0d0813', '1c1124', '2d1b34', '422944', '5b3b56', '7d586c')
STONE = ramp('05040a', '0f0d18', '1c1a2a', '2c293e', '403c56', '585371', '7b7493')
BLOOD = ramp('17030a', '450715', '820d20', 'c11a2a', 'f23c31', 'ff8a55', 'ffe0b0')
CYAN  = ramp('0a1242', '143278', '1d63ae', '2b9ed6', '55d6ea', 'aaf6f6', 'ffffff')
VIOLET= ramp('130734', '2d0f64', '521a98', '822bc6', 'b64fe6', 'e394fb', 'fde6ff')
TEAL  = ramp('031b22', '073b3e', '0d685c', '15997a', '2fcb97', '7df0bd', 'e2fff0')
STEM  = ramp('2b2245', '4b3f6b', '726590', '9d91b5', 'c6bdd6', 'eee9f6')
ROSE  = ramp('2a0414', '66091f', 'a9142c', 'e2303c', 'ff6a5c', 'ffb08a', 'fff0d0')
GOLD  = ramp('2a1608', '5c3a12', '94671f', 'c99a35', 'efd066', 'fff4b8')

# ---------------------------------------------------------------- инструменты
def noise(seed, cx, cy=None, w=S, h=S):
    """Бесшовный value noise 0..1."""
    cy = cy or cx; g = np.random.RandomState(seed).rand(cy, cx)
    u = np.arange(w) * cx / w; v = np.arange(h) * cy / h
    i = u.astype(int); j = v.astype(int); fu = u - i; fv = v - j
    fu = fu * fu * (3 - 2 * fu); fv = (fv * fv * (3 - 2 * fv))[:, None]
    a = g[np.ix_(j % cy, i % cx)]; b = g[np.ix_(j % cy, (i + 1) % cx)]
    c = g[np.ix_((j + 1) % cy, i % cx)]; d = g[np.ix_((j + 1) % cy, (i + 1) % cx)]
    return (a * (1 - fu) + b * fu) * (1 - fv) + (c * (1 - fu) + d * fu) * fv

def fbm(seed, c=4): return noise(seed, c) * .55 + noise(seed + 1, c * 2) * .3 + noise(seed + 2, c * 4) * .15

def lit(h, base, relief=1.0, ao=1.0, grain=None):
    """Индекс в палитре (0..11) из карты высот: свет сверху-слева + затенение впадин."""
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) / 2; dy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) / 2
    blur = sum(np.roll(np.roll(h, a, 0), b, 1) for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)) / 25
    t = base + (dx * .65 + dy * .75) * relief + (h - blur) * ao
    if grain is not None: t = t + grain
    return t

def paint(pal, t, alpha=None):
    idx = np.clip(np.rint(t), 0, len(pal) - 1).astype(int)
    rgba = np.zeros(idx.shape + (4,), np.uint8); rgba[..., :3] = pal[idx]
    rgba[..., 3] = 255 if alpha is None else alpha
    return rgba

def over(dst, src, mask):
    out = dst.copy(); out[mask] = src[mask]; return out

def save(arr, rel, frametime=None, interpolate=True):
    """arr: кадр или список кадров (анимация)."""
    p = ROOT / rel; p.parent.mkdir(parents=True, exist_ok=True)
    frames = arr if isinstance(arr, list) else [arr]
    Image.fromarray(np.concatenate(frames, 0), "RGBA").save(p)
    meta = Path(str(p) + ".mcmeta")
    if len(frames) > 1:
        meta.write_text(json.dumps({"animation": {"frametime": frametime or 4, "interpolate": interpolate}}) + "\n")
    else: meta.unlink(missing_ok=True)

def wrapdist(cx, cy, sx=1.0, sy=1.0, ang=0.0):
    dx = (X - cx + S / 2) % S - S / 2; dy = (Y - cy + S / 2) % S - S / 2
    c, s = math.cos(ang), math.sin(ang)
    return np.hypot((dx * c + dy * s) / sx, (-dx * s + dy * c) / sy)

def voronoi(seed, n, stretch=(1, 1)):
    r = np.random.RandomState(seed); pts = r.rand(n, 2) * S
    d = np.stack([wrapdist(px, py, *stretch) for px, py in pts])
    order = np.argsort(d, 0); ds = np.sort(d, 0)
    return order[0], ds[1] - ds[0], pts

# ---------------------------------------------------------------- дерево
def bark(seed=3, veins=True):
    warp = (noise(seed, 4, 3) - .5) * 5
    u = (X + warp) % S
    ridge = np.abs(np.sin(u * math.pi * 5 / S + noise(seed + 1, 3, 2) * 2.5)) ** .45
    cracks = (noise(seed + 2, 4, 8) > .68) & (ridge > .5)
    h = ridge * 5 + noise(seed + 3, 16, 4) * 2.2 - cracks * 3
    img = paint(BARK, lit(h, ridge * 4 + 1.6, 1.5, .9, (noise(seed + 4, 32, 8) - .5) * 1.6))
    moss = (fbm(seed + 5, 3) > .75) & (ridge > .35)
    img = over(img, paint(MOSS, lit(h + noise(seed + 6, 16) * 2, 5, 1.2, 1)), moss)
    glow = np.zeros_like(img)
    if veins:
        r = random.Random(seed)
        for _ in range(4):
            x, y = r.randrange(S), r.randrange(S)
            for k in range(r.randint(7, 13)):
                px, py = int(x - warp[y % S, x % S]) % S, (y + k) % S
                img[py, px] = (*TEAL[9 if 2 < k < 8 else 6], 255); glow[py, px] = img[py, px]
                if r.random() < .3: x += r.choice((-1, 1))
    return img, glow

def rings(wood, rim, seed):
    dx, dy = X - 15.5, Y - 15.5
    wob = (noise(seed, 6) - .5) * 2.6
    d = np.hypot(dx, dy) * .55 + np.maximum(abs(dx), abs(dy)) * .45 + wob
    ring = (np.sin(d * 2.1) > .55).astype(float)
    h = -ring * 1.2 + noise(seed + 1, 16) * .8
    ang = np.arctan2(dy, dx)
    for a in (0.5, 2.4, 4.1):
        crack = (np.abs(np.angle(np.exp(1j * (ang - a - wob * .08)))) < .06) & (d > 3) & (d < 13)
        h = h - crack * 3
    img = paint(wood, lit(h, 7.4 - ring * 2 - d * .09, 1.1, 1))
    edge = np.maximum(abs(dx), abs(dy)) > 12.6
    br = paint(rim, lit(noise(seed + 2, 16) * 4 + noise(seed + 3, 8) * 3, 4, 1.4, 1))
    img = over(img, br, edge)
    seam = (np.maximum(abs(dx), abs(dy)) > 11.6) & ~edge
    img = over(img, paint(rim, np.full_like(X, 1.0)), seam)
    return img

def planks(seed=7):
    img = None; r = random.Random(seed)
    board = (Y // 8).astype(int); local = Y % 8
    wav = noise(seed, 4, 16) * 3.5 + noise(seed + 1, 2, 8) * 2
    grain = np.sin((local + wav + board * 3) * 2.3)
    h = np.where(local == 7, -4.0, 1.5) + np.where(local == 0, .8, 0) + (grain > .6) * -.7 + noise(seed + 2, 8, 32) * .7
    tone = np.choose(board % 4, [6.2, 5.4, 6.8, 5.8])
    joints = [23, 9, 29, 15]
    nails = []
    for b in range(4):
        j = joints[b]; sel = board == b
        h = np.where(sel & (X == j), -3.5, h)
        for nx in ((j + 2) % S, (j - 3) % S): nails.append((nx, b * 8 + 3))
    for kx, ky in ((5, 3), (19, 19)):
        d = wrapdist(kx, ky, 1.8, 1.0)
        h = np.where(d < 1.2, -2.0, h); tone = np.where((d < 2.4) & (d >= 1.2), tone - 1.8, tone)
    img = paint(PLANK, lit(h, tone + (grain > .6) * -1.1, 1.0, .7))
    for nx, ny in nails:
        img[ny, nx] = (*STONE[9], 255); img[(ny + 1) % S, nx] = (*STONE[2], 255)
    return img

def stripped(seed=9):
    warp = (noise(seed, 3, 4) - .5) * 4; u = X + warp
    fib = noise(seed + 1, 32, 3)
    h = fib[Y.astype(int), (u.astype(int)) % S] * 2.6 + np.sin(u * math.pi * 4 / S) * 1.4 + noise(seed + 2, 16, 8) * .5
    return paint(PALE, lit(h, 5.6 + (fib > .6) * .9, 1.1, .8))

# ---------------------------------------------------------------- листва и трава
def stamp_leaf(canvas, height, cx, cy, ang, ln, wd, tone, z):
    dx = (X - cx + S / 2) % S - S / 2; dy = (Y - cy + S / 2) % S - S / 2
    u = dx * math.cos(ang) + dy * math.sin(ang); v = -dx * math.sin(ang) + dy * math.cos(ang)
    prof = wd * np.sqrt(np.clip(1 - (u / ln) ** 2, 0, 1)) * (1 - .25 * u / ln)
    m = (np.abs(u) <= ln) & (np.abs(v) <= prof)
    shade = tone + np.where(v < 0, 1.6, -.6) + (u / ln) * 1.3
    shade = np.where((np.abs(v) < .55) & (u < ln * .6), tone + 2.6, shade)
    shade = np.where(m & (np.abs(v) > prof - .8) & (v > 0), tone - 2.0, shade)
    canvas[m] = shade[m]; height[m] = z

def leaf_frames():
    r = random.Random(11)
    canvas = np.full((S, S), -1.0); height = np.zeros((S, S))
    for layer, (count, tone) in enumerate([(46, 1.2), (40, 3.6), (26, 5.6)]):
        for _ in range(count):
            stamp_leaf(canvas, height, r.uniform(0, S), r.uniform(0, S), r.uniform(.2, 2.6),
                       r.uniform(3.4, 4.8), r.uniform(1.4, 2.1), tone + r.uniform(-.7, .7), layer + 1)
    holes = (canvas < 0) | ((height <= 1) & (noise(12, 8) > .6))
    sparks = [(r.randrange(S), r.randrange(S), r.random()) for _ in range(14)]
    frames = []
    for f in range(8):
        sway = np.sin((X + Y) * math.pi * 2 / S + f * math.tau / 8) * .45
        img = paint(LEAF, canvas + sway * (height > 1), np.where(holes, 0, 255))
        for x, y, ph in sparks:
            b = math.sin(f * math.tau / 8 + ph * math.tau)
            if b > .2 and not holes[y, x]:
                img[y, x] = (*CYAN[8 + int(b * 3)], 255)
        frames.append(img)
    return frames

def soil(seed=21):
    h = fbm(seed, 4) * 5; tone = 3.4 + (fbm(seed + 4, 3) - .5) * 3
    r = random.Random(seed); peb = np.zeros((S, S), bool)
    for _ in range(11):
        cx, cy, rad = r.uniform(0, S), r.uniform(0, S), r.uniform(1.4, 3.2)
        d = wrapdist(cx, cy, 1.25, .9, r.random() * 3) / rad
        m = d < 1; h = np.where(m, 5 + np.sqrt(np.clip(1 - d * d, 0, 1)) * 4, h); peb |= m
    img = paint(SOIL, lit(h, tone, 1.3, .9, (noise(seed + 5, 32) - .5) * 1.8))
    img = over(img, paint(STONE, lit(h, 4.6, 1.3, .8)), peb & (noise(seed + 6, 4) > .45))
    for _ in range(5):
        x, y = r.randrange(S), r.randrange(S)
        for k in range(r.randint(5, 11)):
            img[y % S, x % S] = (*BARK[7], 255); img[(y + 1) % S, x % S] = (*SOIL[1], 255)
            x += 1; y += r.choice((-1, 0, 0, 1))
    return img

def grass_top(seed=23):
    base = paint(MOSS, lit(fbm(seed, 4) * 5, 3.4, 1.2, 1, (noise(seed + 4, 32) - .5) * 2))
    r = random.Random(seed)
    for _ in range(170):
        x, y = r.randrange(S), r.randrange(S); ln = r.randint(2, 5); sl = r.choice((-1, 0, 0, 1)); tone = r.randint(4, 8)
        for k in range(ln):
            px, py = (x + (sl * k) // 2) % S, (y - k) % S
            base[py, px] = (*MOSS[min(11, tone + k)], 255)
        base[(y + 1) % S, x] = (*MOSS[1], 255)
    for _ in range(7):
        x, y = r.randrange(S), r.randrange(S); pal = r.choice((CYAN, VIOLET, TEAL))
        for dx, dy, c in ((0, 0, 11), (1, 0, 8), (-1, 0, 8), (0, 1, 7), (0, -1, 9)):
            base[(y + dy) % S, (x + dx) % S] = (*pal[c], 255)
    return base

def grass_side():
    img = soil(); top = grass_top(); r = random.Random(25)
    edge = (noise(26, 8) * 7 + noise(27, 16) * 4)[0]
    for x in range(S):
        d = int(5 + edge[x] + r.choice((0, 0, 1, 3 if r.random() < .3 else 0)))
        for y in range(d):
            img[y, x] = top[y, x]
            if y > d - 3: img[y, x] = (*MOSS[4 if y == d - 2 else 2], 255)
        for y in range(d, min(S, d + 2)): img[y, x, :3] = (img[y, x, :3] * (.5 if y == d else .75)).astype(np.uint8)
    img[0, :] = paint(MOSS, np.full((S, S), 8.0) + noise(28, 16) * 3)[0]
    return img

def tuft(seed, pal=MOSS, count=15):
    img = np.zeros((S, S, 4), np.uint8); r = random.Random(seed)
    for _ in range(count):
        x = r.uniform(2, 29); ln = r.randint(8, 26); bend = r.uniform(-.45, .45); tone = r.randint(3, 6)
        for k in range(ln):
            px = int(x + bend * k * k / 14); py = S - 1 - k
            if 0 <= px < S:
                img[py, px] = (*pal[min(11, tone + k * 6 // ln)], 255)
                if k < ln // 2 and px + 1 < S: img[py, px + 1] = (*pal[max(0, tone - 2 + k * 4 // ln)], 255)
    return img

# ---------------------------------------------------------------- камень храма
def stones(seed, layout, cracked=False, base=4.6):
    """layout: список (x, y, w, h) с заворотом по краям."""
    h = np.zeros((S, S)); tone = np.zeros((S, S)) + 1.0; stone = np.zeros((S, S), bool); r = random.Random(seed)
    rough = fbm(seed, 8)
    for x0, y0, w, ht in layout:
        u = (X - x0) % S; v = (Y - y0) % S
        m = (u < w - 1) & (v < ht - 1)
        edge = np.minimum(np.minimum(u, w - 2 - u), np.minimum(v, ht - 2 - v))
        chip = (noise(seed + 9, 16) > .72) & (edge == 0)
        m &= ~chip
        h[m] = (4 + np.minimum(edge, 2) * 1.1)[m]; tone[m] = base + r.uniform(-.8, .8); stone |= m
    h = h + rough * 2.6 * stone
    r2 = random.Random(seed + 1)
    for _ in range(9 if cracked else 2):
        x, y = r2.randrange(S), r2.randrange(S)
        for k in range(r2.randint(6, 18 if cracked else 9)):
            if stone[y % S, x % S]: h[y % S, x % S] -= 4.5
            x += r2.choice((-1, 0, 1)); y += r2.choice((0, 1, 1))
    t = lit(h, tone, 1.0, .75, (noise(seed + 3, 32) - .5) * 1.3 + (noise(seed + 4, 4) - .5) * 1.4)
    return paint(STONE, t), h, stone

BRICK = [(0, 0, 18, 8), (18, 0, 14, 8), (9, 8, 16, 8), (25, 8, 16, 8), (0, 16, 14, 8), (14, 16, 18, 8), (6, 24, 16, 8), (22, 24, 16, 8)]

def mossify(img, seed, amount=.7):
    m = (fbm(seed, 3) > amount)
    return over(img, paint(MOSS, lit(noise(seed + 7, 16) * 4, 3.4, 1.3, 1)), m)

def mask_of(rows_fn):
    img = Image.new("L", (S, S), 0); rows_fn(ImageDraw.Draw(img)); return np.array(img) > 0

def rune_a(d):
    d.line([(15, 6), (15, 25)], 255, 2); d.line([(9, 11), (15, 6), (22, 11)], 255, 1)
    d.line([(9, 20), (15, 25), (22, 20)], 255, 1); d.ellipse([11, 12, 20, 19], outline=255)
    for p in ((7, 15), (24, 15)): d.rectangle([p, (p[0] + 1, p[1] + 1)], fill=255)

def carve(img, h, mask, pal, phase_frames=12, strength=1.0):
    """Врезает светящийся знак: возвращает (базовая текстура, кадры свечения)."""
    halo = np.zeros_like(mask)
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)):
        halo |= np.roll(np.roll(mask, a, 0), b, 1)
    halo &= ~mask
    base = img.copy()
    base[halo] = (base[halo] * np.array([.55, .45, .5, 1])).astype(np.uint8)
    lower = np.roll(mask, 1, 0) & ~mask
    base[lower] = (*STONE[9], 255)
    frames = []
    for f in range(phase_frames):
        wave = np.sin(f * math.tau / phase_frames - (Y * .28))
        core = paint(pal, 6.4 + wave * 2.6 * strength + (noise(5, 16) - .5) * 1.5)
        g = np.zeros_like(img); g[mask] = core[mask]
        base_f = base
        frames.append(g)
    base = over(base, frames[0], mask)
    return base, frames

def runed():
    img, h, _ = stones(31, [(0, 0, 32, 5), (3, 5, 26, 24), (29, 5, 6, 12), (29, 17, 6, 12), (0, 29, 16, 3), (16, 29, 16, 3)])
    return carve(img, h, mask_of(rune_a), BLOOD)

def rune_floor():
    img, h, _ = stones(33, [(0, 0, 16, 16), (16, 0, 16, 16), (0, 16, 16, 16), (16, 16, 16, 16)])
    def draw(d):
        d.ellipse([4, 4, 27, 27], outline=255); d.ellipse([10, 10, 21, 21], outline=255)
        d.polygon([(15, 6), (25, 15), (16, 25), (6, 16)], outline=255)
        d.rectangle([14, 14, 17, 17], fill=255)
        for a in range(8):
            x, y = 15.5 + 13.6 * math.cos(a * math.pi / 4), 15.5 + 13.6 * math.sin(a * math.pi / 4)
            d.rectangle([x - 1, y - 1, x, y], fill=255)
    return carve(img, h, mask_of(draw), BLOOD)

def frame():
    img, h, _ = stones(43, BRICK, base=4.2)
    img = mossify(img, 45, .62)
    top = grass_top(); edge = (noise(46, 8) * 8)[0]
    for x in range(S):
        for y in range(int(2 + edge[x])): img[y, x] = top[y, x]
    def draw(d):
        d.ellipse([9, 10, 22, 23], outline=255); d.line([(16, 7), (16, 26)], 255, 1)
        d.line([(10, 17), (22, 17)], 255, 1); d.polygon([(16, 13), (20, 17), (16, 21), (12, 17)], outline=255)
    return carve(img, h, mask_of(draw), TEAL)

def pillar_side():
    x = X % 8
    h = np.sin(np.clip(x - 1, 0, 6) / 6 * math.pi) * 5 + np.where(x < 1, -2, 0)
    h = h + fbm(35, 8) * 2
    for y0, y1 in ((0, 6), (26, 32)):
        band = (Y >= y0) & (Y < y1)
        v = Y - y0
        h = np.where(band, 6 + np.where((v == 0) | (v == y1 - y0 - 1), -3, 0) + ((X % 6 < 4) & (v > 1) & (v < 4)) * 2 + fbm(36, 8), h)
    img = paint(STONE, lit(h, 4.4, 1.2, .7, (noise(37, 32) - .5) * 1.2))
    for y in (6, 25):
        img[y] = paint(GOLD, 4 + np.sin(X * .8) * 1.5 + noise(38, 16) * 2)[y]
    return img

def pillar_top():
    d = np.maximum(abs(X - 15.5), abs(Y - 15.5))
    h = np.interp(d, [0, 3, 4, 8, 9, 12, 13, 15.5], [6, 6, 2, 4, 7, 7, 3, 5]) + fbm(39, 8) * 2
    img = paint(STONE, lit(h, 4.3, 1.1, .7))
    gem = d < 2
    return over(img, paint(BLOOD, lit(5 - d * 2, 6, 1.5, .5)), gem)

def altar_top():
    img, h, _ = stones(41, [(0, 0, 32, 32)], base=4.0)
    d = np.hypot(X - 15.5, Y - 15.5)
    bowl = np.where(d < 7, -(7 - d) * .7, 0) + np.where((d > 12) & (d < 14), 3, 0)
    img = paint(STONE, lit(h + bowl + fbm(42, 8) * 2, 4.2, 1.0, .7))
    img[0] = img[31] = (*STONE[8], 255); img[:, 0] = img[:, 31] = (*STONE[6], 255)
    def draw(dr):
        dr.ellipse([5, 5, 26, 26], outline=255); dr.ellipse([11, 11, 20, 20], outline=255)
        for a in range(6):
            p = [(15.5 + r * math.cos(a * math.tau / 6 + o), 15.5 + r * math.sin(a * math.tau / 6 + o)) for r, o in ((5, 0), (10, .25))]
            dr.line(p, 255)
        dr.rectangle([14, 14, 17, 17], fill=255)
        for c in ((2, 2), (28, 2), (2, 28), (28, 28)): dr.rectangle([c, (c[0] + 1, c[1] + 1)], fill=255)
    return carve(img, h, mask_of(draw), BLOOD)

# ---------------------------------------------------------------- растения и грибы
def vein_leaf(pal, seed):
    """Лист растения, растёт слева направо (для наклонных плоскостей модели)."""
    u = X / 31; prof = np.sin(np.clip(u, 0, 1) ** .7 * math.pi) * 11
    v = Y - 15.5 - np.sin(u * 3) * 2
    m = (np.abs(v) <= prof) & (X < 31)
    side = np.abs(((X - np.abs(v) * .9) % 6) - 3) < .6
    t = 4.2 + u * 3 + np.where(v < 0, 1.3, -.8) + side * 1.7
    t = np.where(np.abs(v) < .8, 9.5, t); t = np.where(np.abs(v) > prof - 1.2, t - 2.4, t)
    return paint(pal, t + noise(seed, 16) - .5, np.where(m, 255, 0))

def petal_frames(pal, shape, seed):
    """Лепесток от основания (слева) к кончику (справа)."""
    u = X / 31
    prof = {"point": np.sin(np.clip(u, 0, 1) ** .8 * math.pi) * 9 * (1 - u * .25),
            "round": np.sqrt(np.clip(1 - ((u - .55) / .46) ** 2, 0, 1)) * 12,
            "spike": (1 - u) * 6 + 1.2}[shape]
    v = Y - 15.5
    m = (np.abs(v) <= prof) & (X < 31)
    frames = []
    for f in range(8):
        pulse = np.sin(f * math.tau / 8 - u * 3)
        t = 3.6 + u * 6 + np.where(v < 0, .9, -.6) + pulse * .9
        t = np.where((np.abs(np.abs(v) - prof * .45) < .6) & (u < .75), t + 1.6, t)
        t = np.where(np.abs(v) > prof - 1.1, t - 2.0, t)
        frames.append(paint(pal, t + (noise(seed, 16) - .5), np.where(m, 255, 0)))
    return frames

def orb_frames(pal, seed, n=8):
    """Пульсирующая пыльца/сердцевина."""
    frames = []
    cells, gap, _ = voronoi(seed, 30)
    for f in range(n):
        ph = np.sin(f * math.tau / n + cells * 1.7)
        t = 7.0 + ph * 2.2 + np.minimum(gap, 2) - 1.6
        frames.append(paint(pal, t))
    return frames

def stalk(seed=50):
    h = np.sin(X * math.pi / 4) * 2 + noise(seed, 16, 4) * 2
    img = paint(MOSS, lit(h, 4.6, 1.4, .8))
    for x, y in ((3, 4), (12, 19), (21, 9), (27, 27), (8, 28)):
        img[y, x] = (*TEAL[11], 255); img[(y + 1) % S, x] = (*TEAL[7], 255)
    return img

# ---------------------------------------------------------------- кристаллы
def facet_frames(pal, seed=57, n=12, stretch=(.55, 1.6)):
    cells, gap, pts = voronoi(seed, 11, stretch)
    r = np.random.RandomState(seed); tone = r.uniform(3.6, 8.2, len(pts))[cells]; gx = r.uniform(-.22, .22, len(pts))[cells]
    ox = (X - pts[:, 0][cells] + 16) % 32 - 16
    grad = ox * gx
    frames = []
    for f in range(n):
        band = ((X + Y * .7 - f * 64 / n) % 64)
        sheen = np.where(band < 7, np.sin(band / 7 * math.pi) * 3.2, 0)
        t = tone + grad + sheen
        t = np.where(gap < .9, t + 2.4, t)
        frames.append(paint(pal, t))
    return frames

# ---------------------------------------------------------------- портал, предметы, GUI, небо, частицы
def portal_frames(n=48):
    dx, dy = (X - 15.5) / 16, (Y - 15.5) / 16
    a = noise(61, 4) * 3; b = noise(62, 8) * 2
    frames = []
    for f in range(n):
        p = f / n * math.tau
        u, v = X * math.tau / 32, Y * math.tau / 32
        w1 = np.sin(u + 1.6 * np.sin(v + p) + a); w2 = np.sin(2 * v - p + np.sin(u * 2 - p) + b); w3 = np.sin(u - v + p)
        t = (w1 + w2 + w3 + 3) / 6
        fil = np.abs(np.sin(t * 9 + p)) < .22
        teal = paint(TEAL, 2 + t * 8 + fil * 3); vio = paint(VIOLET, 2 + t * 8 + fil * 3)
        img = over(teal, vio, np.sin(u + v * 2 - p + w1) > 0)
        for i in range(12):
            sx = (i * 11 + 3) % 32; sy = (i * 7 - f * 32 * (1 + i % 2) // n) % 32
            img[sy, sx] = (255, 255, 255, 255); img[(sy + 1) % 32, sx] = (*CYAN[9], 255)
        img[..., 3] = np.clip(165 + t * 80 + fil * 30, 0, 255).astype(np.uint8)
        frames.append(img)
    return frames

def shard_frames():
    pts = [(17, 2), (23, 9), (22, 21), (15, 30), (9, 22), (10, 10)]
    body = mask_of(lambda d: d.polygon(pts, fill=255))
    facets = [([(17, 2), (16, 15), (10, 10)], 8.4), ([(17, 2), (23, 9), (16, 15)], 6.2), ([(10, 10), (16, 15), (9, 22)], 6.6),
              ([(23, 9), (22, 21), (16, 15)], 4.0), ([(9, 22), (16, 15), (15, 30)], 4.6), ([(16, 15), (22, 21), (15, 30)], 2.4)]
    tone = np.zeros((S, S)) + 4
    for poly, val in facets: tone[mask_of(lambda d: d.polygon(poly, fill=255))] = val
    edges = mask_of(lambda d: [d.line(p[:2], 255) for p, _ in facets] + [d.line([(16, 15), (15, 30)], 255)])
    outline = np.zeros_like(body)
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): outline |= np.roll(np.roll(body, a, 0), b, 1)
    outline &= ~body
    frames = []
    for f in range(10):
        beat = max(0, math.sin(f * math.tau / 10)) ** 2
        core = np.clip(1 - np.hypot(X - 16, (Y - 15) * .6) / 7, 0, 1)
        t = tone + core * (2 + beat * 4) + edges * 1.5 + (noise(63, 16) - .5)
        img = paint(BLOOD, t, np.where(body, 255, 0))
        img[outline] = (*BLOOD[1], 255)
        sp = [(12, 9), (20, 7), (13, 23)][f % 3]
        for d in (-1, 0, 1): img[sp[1], sp[0] + d] = img[sp[1] + d, sp[0]] = (*BLOOD[11], 255)
        frames.append(img)
    return frames

def book_item():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    d.polygon([(7, 4), (25, 2), (27, 27), (9, 30)], fill=c(STONE, 0))
    d.polygon([(9, 27), (26, 25), (27, 28), (10, 30)], fill=c(PALE, 9))
    for y in (28, 29): d.line([(11, y), (25, y - 2)], fill=c(PALE, 6))
    d.polygon([(7, 4), (24, 2), (26, 25), (9, 27)], fill=c(STONE, 3))
    d.polygon([(7, 4), (10, 4), (12, 27), (9, 27)], fill=c(STONE, 5))
    for y in (8, 15, 22): d.line([(8, y), (11, y)], fill=c(GOLD, 7))
    d.line([(12, 6), (22, 5), (23, 23), (13, 24), (12, 6)], fill=c(BLOOD, 5))
    for x, y in ((11, 5), (22, 3), (24, 24), (11, 25)):
        d.rectangle([x, y, x + 1, y + 1], fill=c(GOLD, 9))
    d.polygon([(17, 8), (21, 14), (18, 21), (14, 15)], fill=c(BLOOD, 4), outline=c(BLOOD, 7))
    d.line([(17, 10), (18, 19)], fill=c(BLOOD, 10)); d.point((16, 13), fill=c(BLOOD, 11))
    d.line([(24, 13), (29, 14)], fill=c(GOLD, 6), width=2)
    return np.array(img)

def book_gui():
    w, h = 192, 256; yy, xx = np.mgrid[0:h, 0:w]
    e = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy))
    n1 = noise(64, 12, 16, w, h); n2 = noise(65, 48, 64, w, h); n3 = noise(66, 96, 128, w, h)
    page = paint(ramp('150c14', '23141f', '33202c', '402a36'), 3 + n1 * 6 + n2 * 2.5 + n3 * 1.5
                 - np.clip((26 - e) / 4, 0, 5) - np.clip(1 - np.abs(xx - 14) / 9, 0, 1) * 2)
    leather = paint(STONE, 3 + n2 * 3 + n3 * 2 - (e < 2) * 4 + (e == 2) * 3)
    img = over(page, leather, e < 9)
    img = over(img, paint(GOLD, 4 + n2 * 5), (e == 4) | (e == 7))
    img = over(img, paint(BLOOD, 3 + n3 * 3), (e == 5) | (e == 6))
    img = over(img, paint(STONE, np.full((h, w), 0.0)), e == 9)
    pil = Image.fromarray(img, "RGBA"); d = ImageDraw.Draw(pil)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    for cx, cy, sx, sy in ((9, 9, 1, 1), (w - 10, 9, -1, 1), (9, h - 10, 1, -1), (w - 10, h - 10, -1, -1)):
        P = lambda a, b: (cx + a * sx, cy + b * sy)
        for k, col in ((0, c(GOLD, 9)), (2, c(GOLD, 5))):
            d.line([P(k, 24 - k * 2), P(k, k), P(24 - k * 2, k)], fill=col)
        d.line([P(3, 15), P(8, 12), P(8, 8), P(12, 8), P(15, 3)], fill=c(GOLD, 7))
        d.polygon([P(-4, 0), P(0, -4), P(4, 0), P(0, 4)], fill=c(BLOOD, 6), outline=c(GOLD, 9))
        d.point(P(-1, -1), fill=c(BLOOD, 11))
    mid = w // 2
    for yb, s in ((15, 1), (h - 16, -1)):
        d.line([(mid - 44, yb), (mid - 8, yb)], fill=c(GOLD, 6)); d.line([(mid + 8, yb), (mid + 44, yb)], fill=c(GOLD, 6))
        d.polygon([(mid, yb - 4), (mid + 5, yb), (mid, yb + 4), (mid - 5, yb)], fill=c(BLOOD, 5), outline=c(GOLD, 9))
        for k in (-52, 48): d.rectangle([mid + k, yb - 1, mid + k + 3, yb + 1], fill=c(GOLD, 4))
    return np.array(pil)

def blood_moon(s=128):
    yy, xx = np.mgrid[0:s, 0:s].astype(float); c = (s - 1) / 2; R = s * .34
    d = np.hypot(xx - c, yy - c)
    h = noise(71, 8, 8, s, s) * 4 + noise(72, 16, 16, s, s) * 2 + noise(73, 48, 48, s, s)
    r = random.Random(74)
    for _ in range(38):
        a, rr = r.random() * math.tau, math.sqrt(r.random()) * R * .95
        rad = r.choice((2, 2, 3, 3, 4, 5, 8))
        dd = np.hypot(xx - c - rr * math.cos(a), yy - c - rr * math.sin(a)) / rad
        h += np.where(dd < 1, -(1 - dd * dd) * rad * .45, 0) + np.exp(-((dd - 1.05) * 5) ** 2) * rad * .3
    dx = np.gradient(h, axis=1); dy = np.gradient(h, axis=0)
    z = np.sqrt(np.clip(1 - (d / R) ** 2, 0, 1))
    light = z * .55 + (-(xx - c) - (yy - c)) / R * .2 + (dx * .6 + dy * .7) * .28
    t = 3.6 + light * 5 + (noise(75, 5, 5, s, s) - .55) * 4
    img = paint(BLOOD, t, np.where(d <= R, 255, 0))
    glow = np.clip(1 - (d - R) / (s / 2 - R), 0, 1) ** 2.4
    halo = d > R
    img[halo, :3] = BLOOD[6]; img[halo, 3] = (glow[halo] * 190).astype(np.uint8)
    return img

def white(alpha):
    img = np.full(alpha.shape + (4,), 255, np.uint8); img[..., 3] = np.clip(alpha, 0, 255).astype(np.uint8); return img

def firefly_frames(s=16):
    yy, xx = np.mgrid[0:s, 0:s].astype(float); c = (s - 1) / 2
    dx, dy = xx - c, yy - c; d = np.hypot(dx, dy)
    out = []
    for f in range(8):
        p = math.sin(f * math.tau / 8) * .5 + .5
        core = np.clip(2.2 - d, 0, 1) * 255
        glow = np.clip(1 - d / (4.5 + 3 * p), 0, 1) ** 2 * 170
        ray = (np.clip(1 - np.abs(dy) * 1.4, 0, 1) * np.clip(1 - np.abs(dx) / (3 + 4.5 * p), 0, 1)
               + np.clip(1 - np.abs(dx) * 1.4, 0, 1) * np.clip(1 - np.abs(dy) / (3 + 4.5 * p), 0, 1)) * 230
        out.append(white(np.maximum(np.maximum(core, glow), ray)))
    return out

def mist(seed, s=64):
    yy, xx = np.mgrid[0:s, 0:s].astype(float); c = (s - 1) / 2
    wx = (noise(seed, 4, 4, s, s) - .5) * 26; wy = (noise(seed + 1, 4, 4, s, s) - .5) * 26
    d = np.hypot(xx - c + wx, (yy - c + wy) * 1.45) / (s * .48)
    body = np.clip(1 - d, 0, 1) ** 1.3
    wisps = noise(seed + 2, 6, 10, s, s) * .65 + noise(seed + 3, 14, 20, s, s) * .35
    border = np.clip(np.minimum(np.minimum(xx, s - 1 - xx), np.minimum(yy, s - 1 - yy)) / 8, 0, 1)
    return white(body * np.clip(wisps * 1.9 - .35, 0, 1) * border * 170)


# ================================================================ 3.0: бесшовные материалы
def dihedral(a):
    """Поле, одинаковое при любом повороте и отражении: такие края стыкуются всегда."""
    forms = [a, a[::-1], a[:, ::-1], a[::-1, ::-1], a.T, a.T[::-1], a.T[:, ::-1], a.T[::-1, ::-1]]
    return sum(forms) / 8

def seamless(seed, variants=4, contrast=1.0):
    """Варианты поля: плавная основа с общей узкой кромкой + своё зерно по всей площади."""
    def low(sd):
        f = noise(sd, 8) * .6 + noise(sd + 1, 5) * .4
        return f - f.mean()
    def grain(sd):
        f = noise(sd, 32) * .6 + noise(sd + 1, 16) * .4
        return f - f.mean()
    edge = dihedral(low(seed)) * 1.5
    d = np.minimum(np.minimum(X, 31 - X), np.minimum(Y, 31 - Y))
    w = np.clip(d / 5, 0, 1); w = w * w * (3 - 2 * w)
    return [(edge * (1 - w) + low(seed + 10 + 7 * v) * w) * .6 * contrast + grain(seed + 40 + 9 * v) * .75 * contrast
            for v in range(variants)]

GRAY = ramp('303030', '585858', '7c7c7c', '9c9c9c', 'bababa', 'd6d6d6', 'f2f2f2')
ASH = ramp('140f16', '261f29', '3a313d', '4f4453', '665a6a', '827585')
MIRE = ramp('05100f', '0b1d1b', '122c28', '1b3d35', '295346', '3d6c58')
MOONSTONE = ramp('1c1b33', '2f2e4e', '46466b', '626389', '8486a8', 'abadc8', 'd6d8ea')

def speckles(t, seed, count, amp, size=1):
    """Мелкие камешки и травинки строго внутри блока, чтобы не рвать края."""
    r = random.Random(seed)
    for _ in range(count):
        x, y = r.randrange(5, 26), r.randrange(5, 26)
        for k in range(size + r.randint(0, 1)):
            t[y, x + k] += amp
            t[y + 1, x + k] -= amp * .7
    return t

def terrain_set(name, pal, seed, base, contrast, count, amp, size=1):
    for v, field in enumerate(seamless(seed, 4, contrast)):
        t = speckles(base + field * 5, seed + v, count, amp, size)
        save(paint(pal, t), f"block/{name}_{v}.png")

def grass_sets():
    for v, field in enumerate(seamless(201, 4, 1.0)):
        r = random.Random(210 + v); t = 6.6 + field * 4.5
        for _ in range(95):                                  # травинки
            x, y = r.randrange(3, 29), r.randrange(4, 28); light = r.uniform(.6, 2.2)
            for k in range(r.randint(2, 3)): t[y - k, x] += light * (.5 + k * .35)
            t[y + 1, x] -= 1.3
        save(paint(GRAY, t), f"block/sylvaria_grass_top_{v}.png")
    # свес дёрна на боковой грани: прозрачный фон, красится цветом биома
    edge = (noise(26, 8) * 7 + noise(27, 16) * 5)[0]
    top = paint(GRAY, 6.8 + seamless(220, 1)[0] * 5 + (noise(221, 32, 8) - .5) * 3)
    for x in range(S):
        depth = int(4 + edge[x])
        top[depth:, x, 3] = 0
        top[max(0, depth - 2):depth, x, :3] = (top[max(0, depth - 2):depth, x, :3] * .7).astype(np.uint8)
    save(top, "block/sylvaria_grass_overlay.png")

def side_soil():
    field = seamless(230, 1, 1.0)[0]
    return paint(SOIL, speckles(3.4 + field * 5, 231, 7, 1.6, 2))

def gray_plant(seed, fern=False):
    img = np.zeros((S, S, 4), np.uint8); r = random.Random(seed)
    def dot(x, y, t):
        if 0 <= x < S and 0 <= y < S: img[int(y), int(x)] = (*GRAY[max(0, min(11, int(t)))], 255)
    if fern:
        for side, ln, bend in ((-1, 20, .9), (1, 22, .85), (-1, 26, .35), (1, 27, .3), (1, 14, 1.3), (-1, 13, 1.4)):
            for k in range(ln):
                u = k / ln; x = 16 + side * k * bend * .75; y = 31 - k * (1.25 - u * bend * .7)
                dot(x, y, 4 + u * 4)
                if k % 3 == 1:
                    leaf = int((1 - u) * 5) + 1
                    for j in range(1, leaf):
                        dot(x - j, y - j * .4 + 1, 7 + u * 3 - j * .3); dot(x + j, y - j * .4 + 1, 5 + u * 3 - j * .3)
    else:
        for _ in range(17):
            x = r.uniform(3, 28); ln = r.randint(9, 27); bend = r.uniform(-.55, .55); tone = r.uniform(3.5, 6)
            for k in range(ln):
                dot(x + bend * k * k / 15, 31 - k, tone + k * 5.5 / ln)
                if k < ln * .45: dot(x + bend * k * k / 15 + 1, 31 - k, tone - 1.5)
    return img

def bark_pale(seed, pal, veins):
    warp = (noise(seed, 3, 3) - .5) * 4
    u = (X + warp) % S
    ridge = np.abs(np.sin(u * math.pi * 4 / S + noise(seed + 1, 3, 2) * 2)) ** .6
    bands = (noise(seed + 2, 6, 20) > .7)
    h = ridge * 3 + noise(seed + 3, 16, 4) * 2 - bands * 1.5
    img = paint(pal, lit(h, 4.5 + ridge * 2.5 - bands * 2.2, 1.2, .8, (noise(seed + 4, 32, 8) - .5) * 1.4))
    if veins is not None:
        r = random.Random(seed)
        for _ in range(3):
            x, y = r.randrange(S), r.randrange(S)
            for k in range(r.randint(5, 10)):
                img[(y + k) % S, x] = (*veins[8 if 1 < k < 6 else 5], 255); x = (x + r.choice((-1, 0, 0, 1))) % S
    return img

SILVER = ramp('2b2640', '4a4460', '6d6784', '948ea9', 'bdb7cd', 'e8e4f2')
CHAR = ramp('2a2029', '463a48', '665766', '877685', 'aa99a6', 'cfc2cb')
BLOSSOM = ramp('3a1c4e', '6a3478', '9c519c', 'cb7ab8', 'eda8d2', 'ffd6ec', 'fff4fb')
MARSHLEAF = ramp('041a1c', '08302f', '0f4c45', '1c6c5c', '319274', '5dba8e', 'b6ecc0')

def foliage(name, pal, seed, spark, ln=(3.2, 4.6), wd=(1.3, 2.0), counts=(44, 40, 28)):
    r = random.Random(seed); canvas = np.full((S, S), -1.0); height = np.zeros((S, S))
    for layer, (count, tone) in enumerate(zip(counts, (1.6, 4.2, 6.4))):
        for _ in range(count):
            stamp_leaf(canvas, height, r.uniform(0, S), r.uniform(0, S), r.uniform(.3, 2.8),
                       r.uniform(*ln), r.uniform(*wd), tone + r.uniform(-.7, .7), layer + 1)
    holes = (canvas < 0) | ((height <= 1) & (noise(seed + 1, 8) > .55))
    pts = [(r.randrange(S), r.randrange(S), r.random()) for _ in range(12)]
    edge = np.hypot(X - 15.5, Y - 15.5) + (noise(13, 8) - .5) * 13 + (noise(14, 16) - .5) * 7
    frames, fringe = [], []
    for f in range(8):
        sway = np.sin((X + Y) * math.pi * 2 / S + f * math.tau / 8) * .45
        img = paint(pal, canvas + sway * (height > 1), np.where(holes, 0, 255))
        for x, y, ph in pts:
            b = math.sin(f * math.tau / 8 + ph * math.tau)
            if b > .25 and not holes[y, x]: img[y, x] = (*spark[9 + int(b * 2)], 255)
        frames.append(img); g = img.copy(); g[edge > 13.5, 3] = 0; fringe.append(g)
    save(frames, f"block/{name}.png", 5); save(fringe, f"block/{name}_fringe.png", 5)

def strand(tip):
    img = np.zeros((S, S, 4), np.uint8); r = random.Random(301)
    for x0, ph in ((10, 0), (16, 2), (22, 4)):
        end = r.randint(20, 30) if tip else S
        for y in range(end):
            x = int(round(x0 + math.sin(y * math.tau / 32 + ph) * 1.6))
            img[y, x] = (*MARSHLEAF[6], 255)
            if y % 4 == ph % 4:
                for s_ in (-1, 1):
                    for k in range(1, 4):
                        yy = min(S - 1, y + k)
                        img[yy, x + s_ * k] = (*MARSHLEAF[9 - k + (s_ < 0)], 255)
        if tip:
            for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)):
                img[min(31, end + dy), x + dx] = (*TEAL[10 if dx == 0 and dy == 0 else 8], 255)
    return img

def reeds(upper):
    img = np.zeros((S, S, 4), np.uint8); r = random.Random(311)
    for i in range(9):
        x = r.uniform(4, 27); total = r.randint(34, 62); bend = r.uniform(-.0022, .0022)
        for k in range(32 if upper else 0, min(total, 64 if upper else 32)):
            px = int(x + bend * k * k); y = 31 - (k - (32 if upper else 0))
            if 0 <= px < 31:
                img[y, px] = (*MOSS[5 + min(5, k // 11)], 255)
                if k < total * .6: img[y, px + 1] = (*MOSS[3 + min(4, k // 13)], 255)
                if upper and i % 2 == 0 and total - 9 < k < total - 2:       # початки
                    img[y, px - 1:px + 2] = (*SOIL[9], 255); img[y, px - 1] = (*SOIL[11], 255)
    return img

def tall_bloom(upper):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    if not upper:
        d.line([(16, 31), (15, 16), (16, 0)], fill=c(MOSS, 6), width=2)
        for side, y in ((-1, 27), (1, 22), (-1, 14), (1, 8)):
            d.polygon([(16, y), (16 + side * 7, y - 6), (16 + side * 13, y - 3), (16 + side * 6, y + 1)], fill=c(MOSS, 5), outline=c(MOSS, 3))
            d.line([(16, y), (16 + side * 11, y - 3)], fill=c(MOSS, 8))
    else:
        d.line([(16, 31), (17, 18), (15, 6)], fill=c(MOSS, 6), width=2)
        for x, y, sz in ((15, 7, 7), (23, 17, 5), (8, 20, 4), (21, 27, 3)):
            d.line([(16, y + 6), (x, y)], fill=c(MOSS, 5))
            for a in range(6):
                ang = a * math.tau / 6 - math.pi / 2
                px, py = x + math.cos(ang) * sz, y + math.sin(ang) * sz
                d.line([(x, y), (px, py)], fill=c(VIOLET, 7), width=3 if sz > 4 else 2)
                d.point((px, py), fill=c(VIOLET, 11))
            d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=c(GOLD, 9)); d.point((x - 1, y - 1), fill=c(GOLD, 11))
    return np.array(img)

def lily():
    d = np.hypot(X - 15.5, Y - 15.5); a = np.arctan2(Y - 15.5, X - 15.5)
    pad = (d < 13.5 + noise(321, 8) * 1.5) & ~((np.abs(a - .7) < .28) & (d > 2))
    vein = np.abs(np.sin(a * 6)) < .18
    img = paint(MOSS, 5.2 + noise(322, 8) * 2 + vein * 2 - (d > 11.5) * 1.8, np.where(pad, 255, 0))
    return img

def carpet_tex(pal, shape, seed, count, tones):
    img = np.zeros((S, S, 4), np.uint8); r = random.Random(seed)
    for _ in range(count):
        cx, cy, ang = r.uniform(3, 28), r.uniform(3, 28), r.random() * math.tau
        canvas = np.full((S, S), -1.0); h = np.zeros((S, S))
        stamp_leaf(canvas, h, cx, cy, ang, shape[0], shape[1], r.choice(tones), 1)
        m = canvas >= 0
        img[np.roll(np.roll(m, 1, 0), 1, 1) & (img[..., 3] > 0), :3] //= 2
        img[m] = paint(pal, canvas)[m]
    return img

def litter_particles():
    def small(pal, ang, seed):
        canvas = np.full((S, S), -1.0); h = np.zeros((S, S))
        stamp_leaf(canvas, h, 15.5, 15.5, ang, 13, 7, 6, 1)
        return paint(pal, canvas, np.where(canvas >= 0, 255, 0))[::4, ::4]
    for i in range(4):
        save(small(BLOSSOM, i * .8 + .3, i), f"particle/sylvaria_petal_{i}.png")
        save(small(LEAF, i * 1.1, i), f"particle/sylvaria_leaf_{i}.png")
    yy, xx = np.mgrid[0:16, 0:16].astype(float); dx, dy = xx - 7.5, yy - 7.5; d = np.hypot(dx, dy)
    star = np.maximum(np.clip(1 - np.abs(dx) / 1.2, 0, 1) * np.clip(1 - np.abs(dy) / 8, 0, 1),
                      np.clip(1 - np.abs(dy) / 1.2, 0, 1) * np.clip(1 - np.abs(dx) / 8, 0, 1))
    g = white(np.maximum(star, np.clip(1 - d / 4, 0, 1)) * 255); g[..., 0] = 170; g[..., 1] = 240
    save(g, "particle/sylvaria_glint_0.png")
    ash = white(np.clip(3.5 - d + noise(331, 8, 8, 16, 16) * 3, 0, 1) * 200); ash[..., :3] = (150, 130, 140)
    save(ash, "particle/sylvaria_ash_0.png")
    w = white(np.maximum(np.clip(2.5 - d, 0, 1) * 255, np.clip(1 - d / 8, 0, 1) ** 1.6 * 200))
    w[..., 0] = 150; w[..., 1] = 255; w[..., 2] = 215
    w[d < 2] = (255, 255, 255, 255)
    save(w, "particle/sylvaria_wisp_0.png")

def pale_moon(s=128):
    img = blood_moon(s)
    lum = img[..., :3].astype(float) @ np.array([.5, .35, .15])
    lum = np.clip((lum - 40) * 1.5 + 120, 0, 255)
    out = img.copy()
    out[..., 0] = (lum * .86).astype(np.uint8); out[..., 1] = (lum * .87).astype(np.uint8); out[..., 2] = np.clip(lum * 1.08, 0, 255).astype(np.uint8)
    halo = img[..., 3] < 255
    out[halo, :3] = (150, 140, 220); out[halo, 3] = (img[halo, 3] * .7).astype(np.uint8)
    return out

def nature():
    b = "block/"
    grass_sets()
    terrain_set("sylvaria_soil", SOIL, 240, 3.6, .9, 8, 1.5, 2)
    terrain_set("sylvaria_ash", ASH, 250, 5.0, .85, 14, 1.3)
    terrain_set("sylvaria_mire", MIRE, 260, 4.6, .9, 8, 1.6, 2)
    terrain_set("sylvaria_moonstone", MOONSTONE, 270, 5.6, .95, 6, 1.4, 3)
    moss = seamless(280, 4, 1.0)
    for v, field in enumerate(seamless(270, 4, .95)):
        img = paint(MOONSTONE, speckles(5.6 + field * 5, 270 + v, 6, 1.4, 3))
        green = moss[v] + noise(285 + v, 8) * .5 > .34
        img = over(img, paint(MOSS, 4.6 + field * 5 + (noise(290 + v, 32) - .5) * 3), green)
        save(img, b + f"sylvaria_mossy_moonstone_{v}.png")
    save(side_soil(), b + "sylvaria_grass_side.png")
    save(gray_plant(401), b + "sylvaria_short_grass.png")
    save(gray_plant(402, True), b + "sylvaria_fern.png")
    save(paint(GRAY, 6.4 + seamless(410, 1)[0] * 9), b + "sylvaria_moss_carpet.png")
    save(carpet_tex(BLOSSOM, (3.4, 2.0), 411, 34, (4, 5, 6, 7)), b + "sylvaria_petal_carpet.png")
    save(carpet_tex(LEAF, (4.2, 2.2), 412, 26, (2, 3, 4, 6)), b + "sylvaria_leaf_litter.png")
    moon = bark_pale(420, SILVER, VIOLET); char = bark_pale(430, CHAR, BLOOD)
    save(moon, b + "sylvaria_moon_log.png"); save(rings(SILVER, SILVER, 421), b + "sylvaria_moon_log_top.png")
    save(char, b + "sylvaria_withered_log.png"); save(rings(CHAR, CHAR, 431), b + "sylvaria_withered_log_top.png")
    foliage("sylvaria_blossom_leaves", BLOSSOM, 440, BLOSSOM, (2.6, 3.8), (1.5, 2.2))
    foliage("sylvaria_marsh_leaves", MARSHLEAF, 450, TEAL, (4.0, 6.0), (.9, 1.4))
    save(strand(False), b + "sylvaria_willow_strand.png"); save(strand(True), b + "sylvaria_willow_strand_tip.png")
    save(reeds(False), b + "sylvaria_reeds_bottom.png"); save(reeds(True), b + "sylvaria_reeds_top.png")
    save(tall_bloom(False), b + "sylvaria_tall_bloom_bottom.png"); save(tall_bloom(True), b + "sylvaria_tall_bloom_top.png")
    save(lily(), b + "sylvaria_lily.png")
    save(facet_frames(CYAN, 461, stretch=(.35, 2.6)), b + "sylvaria_crystal_spike.png", 3)
    save(facet_frames(VIOLET, 462, stretch=(.35, 2.6)), b + "sylvaria_violet_spike.png", 3)
    litter_particles()
    save(pale_moon(), "gui/moon.png")


# ================================================================ апельсиновое дерево
OBARK = ramp('160a1c', '2b1230', '47203f', '66324a', '8a4a54', 'ad6a5c')
OWOOD = ramp('2e0f2c', '5c1f38', '93382f', 'c25a26', 'e58428', 'ffb347', 'ffe0a0')
PEEL = ramp('5a1405', '98300a', 'd45608', 'f57f0c', 'ffa51c', 'ffc94a', 'fff0b0')
OLEAF = ramp('0b0822', '1b1644', '123e55', '12705f', '27a070', '6fd07a', 'e6fbae')
UNRIPE = ramp('10301c', '1f5a28', '3c8a30', '6cb83c', 'a8dc58', 'e4f8a0')

def citrus_slice(cx, cy, r, segments=8):
    """Маска и карта тонов дольки апельсина: цедра, белая подкорка, дольки с волокнами."""
    d = np.hypot(X - cx, Y - cy); a = np.arctan2(Y - cy, X - cx)
    seg = np.abs(((a / math.tau * segments) % 1) - .5) * 2            # 1 на перегородке
    pulp = 7.2 + noise(501, 32) * 2.6 - (d / r) * 1.6
    img = paint(PEEL, pulp)
    img = over(img, paint(PEEL, np.full((S, S), 11.0) - noise(502, 16) * 1.5), (seg > .84) | (d < r * .16))
    img = over(img, paint(PEEL, np.full((S, S), 10.4)), d > r * .74)
    img = over(img, paint(PEEL, 4.0 + noise(503, 32) * 3), d > r * .86)
    return img, d <= r

def orange_planks():
    board = (Y // 8).astype(int); local = Y % 8
    wav = noise(511, 4, 16) * 3.5 + noise(512, 2, 8) * 2
    grain = np.sin((local + wav + board * 3) * 2.2)
    h = np.where(local == 7, -4.0, 1.5) + np.where(local == 0, .8, 0) + (grain > .6) * -.7 + noise(513, 8, 32) * .7
    tone = np.choose(board % 4, [6.6, 5.6, 7.2, 6.1])
    for b, j in enumerate((21, 7, 27, 13)):
        h = np.where((board == b) & (X == j), -3.5, h)
    img = paint(OWOOD, lit(h, tone + (grain > .6) * -1.2, 1.0, .7))
    for x, y in ((3, 3), (24, 11), (10, 19), (29, 27)):
        img[y, x] = (*GOLD[10], 255); img[y + 1, x] = (*OWOOD[1], 255)
    return img

def orange_bark():
    warp = (noise(521, 4, 3) - .5) * 5; u = (X + warp) % S
    ridge = np.abs(np.sin(u * math.pi * 4 / S + noise(522, 3, 2) * 2.5)) ** .5
    img = paint(OBARK, lit(ridge * 5 + noise(523, 16, 4) * 2.2, ridge * 4 + 2, 1.4, .9, (noise(524, 32, 8) - .5) * 1.5))
    r = random.Random(525)
    for _ in range(4):                                               # янтарный сок в трещинах
        x, y = r.randrange(S), r.randrange(S)
        for k in range(r.randint(5, 11)):
            img[(y + k) % S, int(x - warp[y, x]) % S] = (*PEEL[9 if 1 < k < 6 else 6], 255)
    return img

def stripped_orange():
    fib = noise(531, 32, 3); warp = (noise(532, 3, 4) - .5) * 4
    u = (X + warp).astype(int) % S
    h = fib[Y.astype(int), u] * 2.6 + np.sin((X + warp) * math.pi * 4 / S) * 1.3 + noise(533, 16, 8) * .5
    return paint(OWOOD, lit(h, 7.6 + (fib > .62) * .9, 1.0, .7))

def orange_end(bark_side=True):
    """Торец бревна: годичные кольца складываются в дольку."""
    img = paint(OWOOD, 7.8 + (np.sin(np.hypot(X - 15.5, Y - 15.5) * 1.9) > .5) * -1.6 + noise(541, 16) * 1.2)
    sl, mask = citrus_slice(15.5, 15.5, 9.5)
    img = over(img, sl, mask)
    edge = np.maximum(abs(X - 15.5), abs(Y - 15.5)) > 12.6
    rim = paint(OBARK if bark_side else OWOOD, lit(noise(542, 16) * 4 + noise(543, 8) * 3, 4.5, 1.3, 1))
    return over(img, rim, edge)

def door(top):
    img = orange_planks().transpose(1, 0, 2).copy()                  # вертикальные доски
    pil = Image.fromarray(img, "RGBA"); d = ImageDraw.Draw(pil)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    d.rectangle([0, 0, 2, 31], fill=c(OBARK, 5)); d.rectangle([29, 0, 31, 31], fill=c(OBARK, 5))
    d.rectangle([3, 0, 3, 31], fill=c(OBARK, 2)); d.rectangle([28, 0, 28, 31], fill=c(OBARK, 8))
    if top:
        d.rectangle([3, 0, 28, 3], fill=c(OBARK, 6)); d.line([(3, 4), (28, 4)], fill=c(OBARK, 2))
        d.ellipse([6, 6, 25, 25], fill=c(OBARK, 3)); img = np.array(pil)
        sl, mask = citrus_slice(15.5, 15.5, 8.6)
        img = over(img, sl, mask)
        ring = (np.hypot(X - 15.5, Y - 15.5) > 8.6) & (np.hypot(X - 15.5, Y - 15.5) <= 9.8)
        img = over(img, paint(GOLD, 6 + (-(X - 15.5) - (Y - 15.5)) / 5), ring)
        # сквозные дольки-окошки через одну
        a = np.arctan2(Y - 15.5, X - 15.5); d_ = np.hypot(X - 15.5, Y - 15.5)
        hole = (d_ > 2.4) & (d_ < 6.2) & (((a / math.tau * 8) % 2) < 1) & (np.abs(((a / math.tau * 8) % 1) - .5) < .3)
        img[hole, 3] = 0
        for x, side in ((6, 1), (25, -1)):                           # листики по бокам
            for k in range(4): img[27 + k // 2, x + side * k] = (*OLEAF[8], 255)
        return img
    d.rectangle([3, 28, 28, 31], fill=c(OBARK, 6)); d.line([(3, 27), (28, 27)], fill=c(OBARK, 2))
    d.line([(15, 4), (13, 1), (9, 0)], fill=c(OLEAF, 6), width=2)
    for x, y, r_ in ((11, 14, 5), (20, 17, 5), (15, 8, 4)):          # резная гроздь апельсинов
        d.line([(15, 3), (x, y - r_)], fill=c(OBARK, 3))
        d.ellipse([x - r_, y - r_ + 1, x + r_ + 1, y + r_ + 2], fill=c(OBARK, 1))
        for k, t in enumerate((3, 5, 7, 9, 11)):
            rr = r_ - k; 
            if rr >= 0: d.ellipse([x - rr - k // 2, y - rr - k // 2, x + rr - k // 2, y + rr - k // 2], fill=c(PEEL, t))
        d.point((x, y - r_), fill=c(OLEAF, 9))
    for pts in ([(16, 5), (21, 2), (23, 6), (18, 8)], [(9, 5), (5, 6), (6, 10), (10, 8)]):
        d.polygon(pts, fill=c(OLEAF, 7), outline=c(OLEAF, 4))
    d.rectangle([23, 1, 26, 4], fill=c(GOLD, 8), outline=c(OBARK, 1)); d.point((24, 2), fill=c(GOLD, 11))
    return np.array(pil)

def trapdoor():
    img = orange_planks()
    frame_ = np.maximum(abs(X - 15.5), abs(Y - 15.5)) > 12
    img = over(img, paint(OBARK, lit(noise(551, 8) * 3, 5.5, 1.2, 1)), frame_)
    d = np.hypot(X - 15.5, Y - 15.5); a = np.arctan2(Y - 15.5, X - 15.5)
    sl, mask = citrus_slice(15.5, 15.5, 11.5)
    img = over(img, sl, mask)
    hole = (d > 3.0) & (d < 8.0) & (np.abs(((a / math.tau * 8) % 1) - .5) < .27)
    img[hole, 3] = 0
    for x, y in ((1, 1), (28, 1), (1, 28), (28, 28)):
        img[y:y + 3, x:x + 3] = (*GOLD[7], 255); img[y, x] = (*GOLD[11], 255)
    return img

def peel_tex(pal, seed, base):
    yy = (X - 11) * -.28 + (Y - 11) * -.22
    pores = (noise(seed, 32) > .68) * -1.4
    return paint(pal, base + yy * .55 + pores + (noise(seed + 1, 8) - .5) * 1.4)

def shaded_orange(img, cx, cy, r, seed=571):
    """Круглый апельсин с бликом, порами и тёмным контуром поверх картинки."""
    d = np.hypot(X - cx, Y - cy)
    z = np.sqrt(np.clip(1 - (d / r) ** 2, 0, 1))
    t = 2.4 + z * 4.6 + (-(X - cx) - (Y - cy)) / r * 2.4 + (noise(seed, 32) > .7) * -1.0
    img = over(img, paint(PEEL, np.full((S, S), 1.0)), (d > r) & (d <= r + .9))
    img = over(img, paint(PEEL, t), d <= r)
    hx, hy = int(cx - r * .45), int(cy - r * .45)
    img[hy, hx] = (*PEEL[11], 255); img[hy, hx + 1] = (*PEEL[10], 255)
    return img

def leaf_fruit(v, ripe):
    """Прозрачный слой с плодами или цветами, который ложится прямо на текстуру листвы."""
    img = np.zeros((S, S, 4), np.uint8)
    spots = [[(9, 10, 6), (23, 21, 6.5), (24, 6, 4)], [(21, 10, 6.5), (8, 22, 6), (25, 25, 4)],
             [(16, 17, 7), (6, 6, 4.5), (26, 9, 4.5)]][v]
    for x, y, r in spots:
        if ripe:
            img = shaded_orange(img, x, y, r, 571 + v)
            top = int(y - r)
            for dx, dy, t in ((0, 0, 3), (0, -1, 4), (1, -1, 8), (2, -2, 9), (3, -2, 8), (2, -1, 7), (-1, 0, 6), (-2, -1, 7)):
                yy, xx = top + dy + 1, x + dx
                if 0 <= yy < S and 0 <= xx < S: img[yy, xx] = (*OLEAF[t], 255)
        else:
            for dx, dy in ((0, -2), (-2, 0), (2, 0), (-1, 2), (1, 2), (0, -1), (-1, 0), (1, 0), (0, 1), (-1, -2), (2, -1)):
                img[y + dy, x + dx] = (*PALE[11 if abs(dx) + abs(dy) == 1 else 9], 255)
            img[y, x] = (*PEEL[9], 255)
    return img

def fruit_item(royal):
    img = shaded_orange(np.zeros((S, S, 4), np.uint8), 16, 17, 12)
    if royal:
        # та же текстура апельсина + золотая окантовка и рубины в центре
        d = np.hypot(X - 16, Y - 17)
        ring = (d > 10.6) & (d <= 13.4)
        img = over(img, paint(GOLD, 6.5 + (-(X - 16) - (Y - 17)) / 6 + (noise(575, 16) - .5) * 2), ring)
        img = over(img, paint(GOLD, np.full((S, S), 1.0)), (d > 13.4) & (d <= 14.3))
        for a in range(8):
            x = int(round(16 + 12 * math.cos(a * math.pi / 4))); y = int(round(17 + 12 * math.sin(a * math.pi / 4)))
            img[y, x] = (*GOLD[11], 255)
    pil = Image.fromarray(img, "RGBA"); dr = ImageDraw.Draw(pil)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    if royal:
        for cx, cy, r in ((16, 17, 4), (10, 17, 2), (22, 17, 2)):
            dr.polygon([(cx, cy - r - 1), (cx + r, cy), (cx, cy + r + 1), (cx - r, cy)], fill=c(ROSE, 4), outline=c(GOLD, 9))
            dr.line([(cx, cy - r + 1), (cx - r + 2, cy)], fill=c(ROSE, 9)); dr.point((cx - 1, cy - 1), fill=c(ROSE, 11))
    dr.line([(16, 6 if not royal else 4), (17, 1)], fill=c(OBARK, 6), width=2)
    dr.polygon([(18, 4), (23, 0), (28, 3), (22, 6)], fill=c(OLEAF, 8), outline=c(OLEAF, 4))
    dr.line([(19, 4), (26, 3)], fill=c(OLEAF, 10))
    return np.array(pil)

def juice_item():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    glass, edge = (214, 236, 245, 255), (112, 140, 168, 255)
    d.rectangle([13, 2, 18, 5], fill=c(OBARK, 9), outline=c(OBARK, 3))              # пробка
    d.polygon([(12, 6), (19, 6), (19, 11), (25, 17), (25, 27), (22, 30), (9, 30), (6, 27), (6, 17), (12, 11)], fill=glass, outline=edge)
    d.polygon([(8, 17), (23, 17), (23, 27), (21, 28), (10, 28), (8, 27)], fill=c(PEEL, 8))
    d.polygon([(8, 23), (23, 23), (23, 27), (21, 28), (10, 28), (8, 27)], fill=c(PEEL, 6))
    d.line([(8, 17), (23, 17)], fill=c(PEEL, 11))
    for x, y in ((12, 21), (19, 25), (16, 19)): d.point((x, y), fill=c(PEEL, 11))
    d.line([(9, 18), (9, 25)], fill=(255, 255, 255, 255)); d.line([(14, 7), (14, 11)], fill=(255, 255, 255, 255))
    sl, mask = citrus_slice(23.5, 8.5, 6.2)                                           # долька на горлышке
    return over(np.array(img), sl, mask)

def sign_item():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    c = lambda p, i: tuple(int(v) for v in p[i]) + (255,)
    d.rectangle([14, 20, 17, 30], fill=c(OBARK, 7), outline=c(OBARK, 2))
    d.rectangle([2, 4, 29, 20], fill=c(OWOOD, 8), outline=c(OBARK, 3))
    for y in (8, 12, 16): d.line([(3, y), (28, y)], fill=c(OWOOD, 4))
    sl, mask = citrus_slice(16, 12, 5)
    return over(np.array(img), sl, mask)

def blossoms(name):
    """Бело-золотые пятилепестковые цветки и фиолетовые прогалины в апельсиновой кроне."""
    for suffix in ("", "_fringe"):
        p = ROOT / f"block/{name}{suffix}.png"
        img = np.array(Image.open(p))
        for f in range(img.shape[0] // S):
            frame = img[f * S:(f + 1) * S]
            for i, (x, y) in enumerate(((6, 5), (23, 11), (12, 22), (27, 27))):
                if frame[y, x, 3] == 0: continue
                for dx, dy in ((0, -2), (-2, 0), (2, 0), (-1, 2), (1, 2), (0, -1), (-1, 0), (1, 0), (0, 1)):
                    frame[y + dy, x + dx] = (*PALE[11 if abs(dx) + abs(dy) == 1 else 9], 255)
                frame[y, x] = (*PEEL[10 if (f + i * 2) % 8 < 4 else 8], 255)
            for x, y in ((17, 8), (3, 17), (20, 30), (30, 3)):
                if frame[y, x, 3]:
                    frame[y, x] = (*VIOLET[8], 255); frame[y, (x + 1) % S] = (*VIOLET[6], 255)
        Image.fromarray(img, "RGBA").save(p)

def fairy_textures():
    """Фея 32x32: светящееся тельце, две пары крыльев в четырёх фазах взмаха; искра-звёздочка."""
    yy, xx = np.mgrid[0:32, 0:32].astype(float)
    dx, dy = xx - 15.5, yy - 15.5
    d = np.hypot(dx, dy)
    for f, lift in enumerate((1.0, .65, .25, .65)):
        alpha = np.clip(1 - d / 14, 0, 1) ** 2 * 110                       # ореол
        for side in (-1, 1):
            # верхние крылья длинные и поднятые, нижние маленькие; корень у плеч
            for ang, ln, wd in ((-1.05 * lift + .05, 15.0, 3.8), (.75 - .35 * lift, 8.0, 2.6)):
                px, py = (xx - 15.5) * side - 1.0, yy - 13.5
                u = px * math.cos(ang) + py * math.sin(ang)
                v = -px * math.sin(ang) + py * math.cos(ang)
                wing = ((u - ln / 2) / (ln / 2)) ** 2 + (v / (wd * (.55 + .45 * np.clip(u / ln, 0, 1)))) ** 2
                alpha = np.where(wing <= 1, np.maximum(alpha, 100), alpha)
                alpha = np.where((wing <= 1) & (wing > .6), np.maximum(alpha, 200), alpha)
                alpha = np.where((wing <= .8) & (np.abs(v) < .55), np.maximum(alpha, 165), alpha)
        head = np.hypot(dx, yy - 9.0) <= 2.7
        neck = (np.abs(dx) <= .6) & (yy >= 11) & (yy <= 12)
        dress = (yy >= 13) & (yy <= 21) & (np.abs(dx) <= .9 + np.clip(yy - 15, 0, 9) * .62)
        legs = (yy > 21) & (yy <= 25) & (np.abs(np.abs(dx) - 1.2) <= .6)
        arms = (np.abs(yy - (13.5 + (np.abs(dx) - 1) * .7)) <= .6) & (np.abs(dx) >= 1) & (np.abs(dx) <= 5)
        alpha = np.where(head | neck | dress | legs | arms, 255, alpha)
        img = white(alpha)
        img[alpha < 90, :3] = (255, 214, 120)
        img[dress, :3] = (255, 232, 150)
        save(img, f"particle/sylvaria_fairy_{f}.png")
    yy, xx = np.mgrid[0:16, 0:16].astype(float)
    dx, dy = np.abs(xx - 7.5), np.abs(yy - 7.5)
    star = np.maximum(np.clip(1 - dx / 1.1, 0, 1) * np.clip(1 - dy / 7, 0, 1),
                      np.clip(1 - dy / 1.1, 0, 1) * np.clip(1 - dx / 7, 0, 1))
    save(white(np.maximum(star, np.clip(1 - np.hypot(dx, dy) / 3.5, 0, 1)) * 255), "particle/sylvaria_fairy_dust_0.png")

def orange_wood_textures():
    fairy_textures()
    b = "block/"
    planks_ = orange_planks()
    save(orange_bark(), b + "sylvaria_orange_log.png"); save(orange_end(True), b + "sylvaria_orange_log_top.png")
    save(stripped_orange(), b + "sylvaria_stripped_orange_log.png"); save(orange_end(False), b + "sylvaria_stripped_orange_log_top.png")
    save(planks_, b + "sylvaria_orange_planks.png")
    save(door(True), b + "sylvaria_orange_door_top.png"); save(door(False), b + "sylvaria_orange_door_bottom.png")
    save(trapdoor(), b + "sylvaria_orange_trapdoor.png")
    foliage("sylvaria_orange_leaves", OLEAF, 580, PEEL, (3.2, 4.6), (1.3, 2.1))
    blossoms("sylvaria_orange_leaves")
    save(vein_leaf(ramp("0c2638", "176a4c", "2f9a5c", "6cc766", "d2f59a", "fff0b0"), 581), b + "sylvaria_orange_sapling_leaf.png")
    save(peel_tex(PEEL, 590, 6.6), b + "sylvaria_orange_peel.png")
    save(fruit_item(False), "item/orange.png"); save(fruit_item(True), "item/royal_orange.png")
    save(juice_item(), "item/orange_juice.png")
    for v in range(3):
        save(leaf_fruit(v, True), b + f"sylvaria_orange_leaves_ripe_{v}.png")
        save(leaf_fruit(v, False), b + f"sylvaria_orange_leaves_blossom_{v}.png")
    save(sign_item(), "item/sylvaria_orange_sign.png")
    door_icon = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    full_ = np.concatenate([door(True), door(False)], 0)
    door_icon.paste(Image.fromarray(full_, "RGBA").resize((16, 32), Image.NEAREST), (8, 0))
    save(np.array(door_icon), "item/sylvaria_orange_door.png")
    # развёртка таблички 64x32: доска и стойка из досок
    sheet = np.tile(planks_, (1, 2, 1)).copy()
    sheet[0:2, :] = (*OBARK[5], 255); sheet[12:14, 2:26] = (*OBARK[5], 255)
    sheet[14:30, 0:8] = orange_bark()[0:16, 0:8]
    sheet[-8:, 28:40] = planks_[0:8, 0:12]
    save(sheet, "entity/signs/orange.png")

# ----------------------------------------------------------------
def main():
    b = "block/"
    for old in ROOT.rglob("*"):
        if old.is_file(): old.unlink()
    log, _ = bark()
    save(log, b + "sylvaria_log.png")
    save(rings(PLANK, BARK, 5), b + "sylvaria_log_top.png")
    save(stripped(), b + "sylvaria_stripped_log.png")
    save(rings(PALE, PLANK, 6), b + "sylvaria_stripped_log_top.png")
    save(planks(), b + "sylvaria_planks.png")
    fr = leaf_frames(); save(fr, b + "sylvaria_leaves.png", 5)
    # бахрома кроны: тот же рисунок, но с рваным круглым краем, чтобы выступы не читались квадратами
    edge = np.hypot(X - 15.5, Y - 15.5) + (noise(13, 8) - .5) * 13 + (noise(14, 16) - .5) * 7
    fringe = []
    for f in fr:
        g = f.copy(); g[edge > 13.5, 3] = 0; fringe.append(g)
    save(fringe, b + "sylvaria_leaf_fringe.png", 5)
    for i in range(3): save(tuft(80 + i), b + f"sylvaria_tuft_{i}.png")
    save(stones(31, BRICK)[0], b + "sylvaria_dark_bricks.png")
    save(mossify(stones(32, BRICK)[0], 34, .68), b + "sylvaria_dark_bricks_mossy.png")
    save(stones(37, BRICK, cracked=True)[0], b + "sylvaria_temple_stone_cracked.png")
    for name, fn in (("sylvaria_dark_bricks_runed", runed), ("sylvaria_rune_floor", rune_floor), ("portal_frame", frame)):
        base, glow = fn(); save(base, b + name + ".png"); save(glow, b + name + "_glow.png", 4)
    save(pillar_side(), b + "sylvaria_temple_pillar.png"); save(pillar_top(), b + "sylvaria_temple_pillar_top.png")
    base, glow = altar_top(); save(base, b + "sylvaria_altar_top.png"); save(glow, b + "sylvaria_altar_top_glow.png", 3)
    save(stones(41, BRICK, base=3.8)[0], b + "sylvaria_altar_side.png")
    save(facet_frames(BLOOD, 58), b + "sylvaria_altar_crystal.png", 3)
    save(paint(GOLD, lit(np.sin(X * math.pi / 4) * 2 + noise(59, 16) * 2, 5.5, 1.6, .8)), b + "sylvaria_gold_trim.png")
    # растения
    save(stalk(), b + "sylvaria_stalk.png")
    save(vein_leaf(MOSS, 90), b + "sylvaria_plant_leaf.png")
    save(vein_leaf(ramp("2d0f64", "5d2f98", "8c49bd", "c377dc", "f0b8f4", "fde6ff"), 91), b + "sylvaria_sapling_leaf.png")
    for name, pal, shape in (("star", VIOLET, "point"), ("bell", CYAN, "round"), ("spiky", ROSE, "spike"), ("cluster", TEAL, "round")):
        save(petal_frames(pal, shape, 92), b + f"sylvaria_petal_{name}.png", 3)
        save(orb_frames({"star": GOLD, "bell": CYAN, "spiky": GOLD, "cluster": TEAL}[name], 93), b + f"sylvaria_core_{name}.png", 3)
        save(facet_frames(CYAN, 57), b + "sylvaria_glow_crystal.png", 3)
    save(facet_frames(CYAN, 67, stretch=(1, 1)), b + "sylvaria_crystal_block.png", 4)
    save(orb_frames(TEAL, 94), b + "sylvaria_pod_glow.png", 3)
    save(portal_frames(), b + "sylvaria_portal.png", 2)
    save(shard_frames(), "item/sylvaria_cursed_shard.png", 3)
    save(book_item(), "item/sylvaria_cursed_book.png")
    save(book_gui(), "gui/cursed_book_background.png")
    save(blood_moon(), "gui/blood_moon.png")
    for i, fr in enumerate(firefly_frames()): save(fr, f"particle/sylvaria_haze_{i}.png")
    for i in range(4): save(mist(100 + i * 5), f"particle/sylvaria_mist_{i}.png")
    nature()
    orange_wood_textures()
    import gear; gear.textures()
    import demon; demon.textures()
    import prison; prison.textures()
    import sounds; sounds.main()

if __name__ == "__main__":
    main()
