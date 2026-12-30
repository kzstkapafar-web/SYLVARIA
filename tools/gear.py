#!/usr/bin/env python3
"""Руды и снаряжение Сильварии: текстуры, модели, Java-модель брони, данные и предпросмотр.
Вызывается из textures.py / models.py / resources.py / worldgen.py. Отдельно: python3 tools/gear.py armor|preview"""
import json, math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from textures import (ROOT as TEX, ramp, noise, paint, over, save, lit, X, Y, STONE, BLOOD, GOLD, CYAN, VIOLET, TEAL, OBARK)

REPO = Path(__file__).resolve().parents[1]
A = REPO / "src/main/resources/assets/sylvaria"
D = REPO / "src/main/resources/data/sylvaria"
MC = REPO / "src/main/resources/data/minecraft"

CURSED = ramp('020102', '080507', '100a0d', '1b1014', '2c181d', '4a272c')
BONE = ramp('1c1410', '3a2c22', '66523f', '99836a', 'c4b297', 'e6dcc4')
DIMGOLD = ramp('120b06', '2b1b0c', '4a2f12', '6e481b', '946528', 'bd8c40')
UMBRAL = ramp('100e22', '211d42', '373366', '55518c', '7f7cb4', 'b9b8e2')
SILVER = ramp('25304a', '46587a', '7289ab', 'a5bdd6', 'd6e9f4', 'ffffff')

ORES = {"umbrite": UMBRAL, "moonsilver": SILVER, "sanguine": BLOOD}
TOOLS = ("sword", "pickaxe", "axe", "shovel", "hoe")
ARMOR = ("helmet", "chestplate", "leggings", "boots")
SETS = ("umbrite", "cursed")
MATERIALS = ("raw_umbrite", "umbrite_ingot", "raw_moonsilver", "moonsilver_ingot", "sanguine_crystal", "cursed_ingot")
ARTIFACTS = ("cursed_scythe", "moon_charm", "blood_chalice", "shadow_orb")
ITEMS = list(MATERIALS) + [f"{s}_{p}" for s in SETS for p in TOOLS + ARMOR] + list(ARTIFACTS)

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

# ================================================================ рисование предметов
U = (X + (31 - Y)) / math.sqrt(2)       # вдоль диагонали от рукояти к острию
V = (X - (31 - Y)) / math.sqrt(2)       # поперёк

def poly(*pts):
    im = Image.new("L", (32, 32), 0); ImageDraw.Draw(im).polygon(list(pts), fill=255)
    return np.array(im) > 0

def disc(cx, cy, r): return np.hypot(X - cx, Y - cy) <= r

def grow(m):
    g = m.copy()
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s = np.roll(np.roll(m, a, 0), b, 1)
        if a == 1: s[0, :] = False
        if a == -1: s[-1, :] = False
        if b == 1: s[:, 0] = False
        if b == -1: s[:, -1] = False
        g |= s
    return g

def part(img, mask, pal, tone=2.8, seed=1, outline=True, bevel=True):
    """Объёмная деталь: светлая кромка сверху-слева, тёмная снизу-справа, зерно и контур."""
    up = np.roll(np.roll(mask, 1, 0), 1, 1); down = np.roll(np.roll(mask, -1, 0), -1, 1)
    t = tone * 2 + (noise(seed, 16) - .5) * 1.6 + (-(X - 16) - (Y - 16)) / 14
    if bevel:
        t = np.where(mask & ~up, t + 3.2, t); t = np.where(mask & ~down, t - 2.6, t)
    if outline:
        ring = grow(mask) & ~mask
        img = over(img, paint(pal, np.full((32, 32), .6)), ring)
    return over(img, paint(pal, t), mask)

def blank(): return np.zeros((32, 32, 4), np.uint8)

def handle(img, length, wrap, cursed):
    shaft = (np.abs(V) <= 1.3) & (U >= 3) & (U <= length)
    img = part(img, shaft, CURSED if cursed else OBARK, 2.2 if cursed else 2.6, 2)
    for k in range(wrap[0], wrap[1], 3):
        band = shaft & (np.abs(U - k - V * .5) < .7)
        img[band] = (*(BLOOD[5] if cursed else TEAL[6]), 255)
    return part(img, (np.abs(V) <= 1.8) & (U >= 1.5) & (U <= 4), GOLD if cursed else UMBRAL, 3, 3)

def runes(img, mask, cursed, seed):
    pal = BLOOD if cursed else TEAL
    r = random.Random(seed); pts = list(zip(*np.nonzero(mask)))
    inner = [(y, x) for y, x in pts if all(mask[min(31, y + a), min(31, x + b)] and mask[max(0, y - a), max(0, x - b)] for a, b in ((1, 0), (0, 1)))]
    for y, x in r.sample(inner, min(len(inner), 9)):
        img[y, x] = (*pal[9 if r.random() < .5 else 7], 255)
    return img

def gem(img, cx, cy, r, pal=BLOOD, rim=GOLD):
    img = part(img, disc(cx, cy, r + 1), rim, 3.4, 4)
    img = part(img, disc(cx, cy, r), pal, 3.2, 5, outline=False)
    img[int(cy - r / 2), int(cx - r / 2)] = (*pal[11], 255)
    return img

def sword(cursed):
    pal = CURSED if cursed else UMBRAL
    img = handle(blank(), 13, (5, 12), cursed)
    width = np.clip((43 - U) * .42, 0, 3.6 if cursed else 3.0)
    blade = (np.abs(V) <= width) & (U >= 14)
    if cursed:                                             # зазубрины на обухе
        for k in (21, 28, 35): blade |= (V > 0) & (V <= width + 2.2 - (U - k) * .8) & (U >= k) & (U <= k + 3)
    img = part(img, blade, pal, 3.0 if cursed else 3.3, 6)
    fuller = blade & (np.abs(V) <= .75) & (U <= 37)
    img[fuller] = (*(BLOOD[6] if cursed else TEAL[5]), 255)
    img[fuller & (((U.astype(int)) % 5) < 2)] = (*(BLOOD[9] if cursed else TEAL[8]), 255)
    img[blade & (V < -width + 1.1)] = (*pal[10], 255)
    guard = (U >= 11.5) & (U <= 14.8) & (np.abs(V) <= 6.5)
    guard |= (np.abs(np.abs(V) - 6.8) <= 1.1) & (U >= 13) & (U <= (19 if cursed else 17))
    img = part(img, guard, GOLD if cursed else pal, 2.8, 7)
    return gem(img, 9.5, 22.5, 1.6, BLOOD if cursed else TEAL, GOLD if cursed else UMBRAL)

def pickaxe(cursed):
    pal = CURSED if cursed else UMBRAL
    img = handle(blank(), 34, (5, 15), cursed)
    head = poly((5, 9), (11, 4), (18, 3), (25, 6), (29, 12), (30, 20), (28, 27), (26, 21), (23, 14), (19, 10), (13, 8), (8, 9))
    img = part(img, head, pal, 3.0, 8); img = runes(img, head, cursed, 11)
    if cursed:
        for spike in (poly((12, 4), (13, 0), (16, 4)), poly((28, 14), (31, 12), (30, 17))): img = part(img, spike, BLOOD, 3.2, 9)
    return gem(img, 21.5, 10.5, 2, BLOOD if cursed else TEAL, GOLD if cursed else UMBRAL)

def axe(cursed):
    pal = CURSED if cursed else UMBRAL
    img = handle(blank(), 34, (5, 15), cursed)
    head = poly((17, 9), (14, 3), (20, 1), (27, 3), (31, 9), (31, 16), (26, 21), (25, 15), (22, 14), (20, 12))
    back = poly((24, 6), (28, 2), (27, 9))
    img = part(img, head | back, pal, 3.0, 12)
    edge = head & ~grow(~head) ^ head
    img[edge & (X > 22)] = (*(BLOOD[8] if cursed else SILVER[8]), 255)
    img = runes(img, head, cursed, 13)
    return gem(img, 22.5, 9.5, 2, BLOOD if cursed else TEAL, GOLD if cursed else UMBRAL)

def shovel(cursed):
    pal = CURSED if cursed else UMBRAL
    img = handle(blank(), 30, (5, 15), cursed)
    head = poly((19, 9), (22, 4), (28, 2), (30, 4), (28, 10), (23, 13))
    img = part(img, head, pal, 3.2, 14); img = runes(img, head, cursed, 15)
    return part(img, (np.abs(U - 29) <= 1.2) & (np.abs(V) <= 3), GOLD if cursed else pal, 3, 16)

def hoe(cursed):
    pal = CURSED if cursed else UMBRAL
    img = handle(blank(), 34, (5, 15), cursed)
    head = poly((13, 7), (16, 3), (24, 3), (30, 7), (26, 9), (22, 7), (18, 8), (15, 12))
    img = part(img, head, pal, 3.1, 17); img = runes(img, head, cursed, 18)
    return gem(img, 24, 7, 1.4, BLOOD if cursed else TEAL, GOLD if cursed else UMBRAL)

def scythe():
    img = handle(blank(), 38, (6, 24), True)
    blade = poly((27, 4), (20, 1), (12, 2), (6, 6), (2, 13), (1, 22), (4, 18), (8, 12), (13, 9), (19, 8), (24, 9))
    img = part(img, blade, CURSED, 3.0, 19)
    inner = blade & grow(~blade) & (Y > 5)
    img[inner] = (*BLOOD[7], 255)
    img[inner & (X % 3 == 0)] = (*BLOOD[10], 255)
    img = runes(img, blade, True, 20)
    for spike in (poly((18, 1), (19, -2), (22, 2)), poly((25, 3), (31, 0), (29, 8), (26, 7))): img = part(img, spike, CURSED, 2.4, 21)
    img = part(img, disc(25.5, 6.5, 3.6), GOLD, 2.8, 22)
    return gem(img, 25.5, 6.5, 2)

def armor_icon(piece, cursed):
    pal = CURSED if cursed else UMBRAL; acc = BLOOD if cursed else TEAL; trim = GOLD if cursed else SILVER
    img = blank()
    if piece == "helmet" and cursed:
        for h in (poly((9, 12), (3, 10), (1, 4), (4, 0), (4, 5), (7, 7), (11, 9)), poly((23, 12), (29, 10), (31, 4), (28, 0), (28, 5), (25, 7), (21, 9))):
            img = part(img, h, CURSED, 3.6, 30)
        img = part(img, poly((9, 10), (13, 6), (19, 6), (23, 10), (23, 20), (20, 24), (12, 24), (9, 20)), BONE, 3.4, 31)
        for eye in (poly((10, 13), (14, 15), (13, 18), (10, 17)), poly((22, 13), (18, 15), (19, 18), (22, 17))):
            img = over(img, paint(CURSED, np.full((32, 32), 0.0)), grow(eye)); img = over(img, paint(BLOOD, np.full((32, 32), 9.0)), eye)
        img[19:21, 15:17] = (*CURSED[0], 255)
        for x in (12, 14, 16, 18): img[23:27, x] = (*BONE[8], 255); img[23, x + 1] = (*CURSED[0], 255)
        return img
    if piece == "helmet":
        shell = poly((8, 12), (10, 8), (14, 6), (18, 6), (22, 8), (24, 12), (24, 26), (20, 26), (20, 19), (12, 19), (12, 26), (8, 26))
        if cursed:
            for h in (poly((9, 11), (4, 8), (2, 2), (6, 5), (11, 8)), poly((23, 11), (28, 8), (30, 2), (26, 5), (21, 8))):
                img = part(img, h, GOLD, 2.6, 30)
        img = part(img, shell, pal, 2.8, 31)
        img = part(img, poly((15, 6), (17, 6), (17, 18), (15, 18)), trim, 3, 32, outline=False)
        img[20:22, 14:18] = (*acc[8], 255)
        img[14, 10:14] = img[14, 18:22] = (*acc[9], 255)
        return gem(img, 16, 10, 1.6, acc, trim)
    if piece == "chestplate":
        body = poly((9, 6), (13, 6), (16, 9), (19, 6), (23, 6), (23, 27), (16, 30), (9, 27))
        arms = poly((2, 8), (9, 5), (9, 15), (4, 17)) | poly((30, 8), (23, 5), (23, 15), (28, 17))
        img = part(img, arms, pal, 2.4, 33); img = part(img, body, pal, 2.8, 34)
        img = part(img, poly((3, 8), (9, 5), (9, 8), (3, 11)) | poly((29, 8), (23, 5), (23, 8), (29, 11)), trim, 3, 35, outline=False)
        if cursed:
            for s in (poly((3, 8), (2, 2), (6, 7)), poly((29, 8), (30, 2), (26, 7))): img = part(img, s, GOLD, 3, 36)
        img = part(img, poly((9, 22), (23, 22), (23, 24), (9, 24)), trim, 2.6, 37, outline=False)
        img[26:29, 15:17] = (*acc[7], 255)
        if cursed:
            img[9:27, 15:17] = (*BONE[8], 255)
            for y, wd in ((10, 6), (14, 5), (18, 4)):
                img[y:y + 2, 15 - wd:15] = (*BONE[9], 255); img[y:y + 2, 17:17 + wd] = (*BONE[9], 255)
                img[y + 2, 15 - wd] = img[y + 2, 16 + wd] = (*BONE[5], 255)
        return gem(img, 16, 15, 2.6, acc, trim)
    if piece == "leggings":
        legs = poly((9, 5), (23, 5), (24, 29), (18, 29), (16, 14), (14, 29), (8, 29))
        img = part(img, legs, pal, 2.6, 38)
        img = part(img, poly((9, 5), (23, 5), (23, 8), (9, 8)), trim, 3, 39, outline=False)
        for x in (9, 19): img = part(img, poly((x, 17), (x + 4, 17), (x + 2, 21)), trim, 3, 40, outline=False)
        img[10:14, 15:17] = (*acc[8], 255); img[24:27, 11] = img[24:27, 21] = (*acc[7], 255)
        return gem(img, 16, 6.5, 1.2, acc, trim)
    for x, flip in ((4, 1), (18, -1)):
        boot = poly((x + 1, 8), (x + 9, 8), (x + 9, 26), (x + 10 if flip < 0 else x + 9, 28), (x, 28), (x if flip > 0 else x + 1, 20))
        img = part(img, boot, pal, 2.7, 41)
        img = part(img, poly((x + 1, 8), (x + 9, 8), (x + 9, 11), (x + 1, 11)), trim, 3, 42, outline=False)
        img = part(img, poly((x, 25), (x + 9, 25), (x + 9, 28), (x, 28)), trim, 2.4, 43, outline=False)
        img[15:19, x + 4:x + 6] = (*acc[8], 255)
    return img

def material(name):
    img = blank()
    if name.startswith("raw_"):
        pal = UMBRAL if "umbrite" in name else SILVER
        for i, pts in enumerate((((6, 17), (11, 10), (18, 12), (19, 22), (11, 25)), ((15, 9), (23, 6), (27, 14), (20, 19)), ((16, 19), (25, 17), (26, 25), (18, 27)))):
            img = part(img, poly(*pts), pal, 2.6 + i * .3, 50 + i)
        return img
    if name.endswith("_ingot"):
        pal = {"umbrite_ingot": UMBRAL, "moonsilver_ingot": SILVER, "cursed_ingot": CURSED}[name]
        img = part(img, poly((3, 19), (18, 9), (29, 13), (14, 23)), pal, 3.6, 53)
        img = part(img, poly((3, 19), (14, 23), (14, 27), (3, 23)), pal, 2.0, 54)
        img = part(img, poly((14, 23), (29, 13), (29, 17), (14, 27)), pal, 2.4, 55)
        if name == "cursed_ingot":
            img = gem(img, 16, 16, 2.2)
            for x, y in ((8, 19), (10, 18), (22, 14), (24, 13)): img[y, x] = (*BLOOD[9], 255)
        return img
    for i, pts in enumerate((((10, 27), (7, 17), (11, 13), (15, 25)), ((13, 27), (13, 10), (17, 3), (21, 10), (19, 27)), ((18, 27), (22, 15), (26, 18), (23, 27)))):
        img = part(img, poly(*pts), BLOOD, 3.0 + (i == 1) * .5, 56 + i)
    img[6:20, 16] = (*BLOOD[10], 255)
    return img

def artifact(name):
    img = blank()
    if name == "moon_charm":
        ring = disc(16, 6, 4) & ~disc(16, 6, 2.2)
        img = part(img, ring, GOLD, 3, 60)
        moon = disc(16, 19, 10) & ~disc(21, 16, 8.5)
        img = part(img, moon, SILVER, 3.4, 61)
        return gem(img, 19, 22, 2, CYAN, SILVER)
    if name == "blood_chalice":
        cup = poly((7, 7), (25, 7), (23, 15), (18, 19), (14, 19), (9, 15))
        img = part(img, cup | poly((14, 19), (18, 19), (18, 25), (23, 28), (9, 28), (14, 25)), GOLD, 2.8, 62)
        img = part(img, poly((8, 7), (24, 7), (23, 9), (9, 9)), BLOOD, 3.4, 63, outline=False)
        img[10:14, 21] = img[10:12, 12] = (*BLOOD[7], 255)
        return gem(img, 16, 13.5, 2)
    orb = disc(16, 15, 10)
    img = part(img, orb, VIOLET, 2.4, 64)
    swirl = orb & (np.sin(np.arctan2(Y - 15, X - 16) * 3 + np.hypot(X - 16, Y - 15) * .9) > .55)
    img[swirl] = (*VIOLET[8], 255); img[swirl & disc(16, 15, 4)] = (*VIOLET[11], 255)
    img[9:11, 11:13] = (*SILVER[11], 255)
    for claw in (poly((5, 19), (9, 23), (12, 29), (6, 26)), poly((27, 19), (23, 23), (20, 29), (26, 26))):
        img = part(img, claw, CURSED, 2.8, 65)
    return part(img, poly((11, 27), (21, 27), (22, 30), (10, 30)), GOLD, 2.6, 66)

def item_texture(name):
    if name in MATERIALS: return material(name)
    if name == "cursed_scythe": return scythe()
    if name in ARTIFACTS: return artifact(name)
    kind, p = name.split("_", 1); cursed = kind == "cursed"
    return {"sword": sword, "pickaxe": pickaxe, "axe": axe, "shovel": shovel, "hoe": hoe}[p](cursed) if p in TOOLS else armor_icon(p, cursed)

# ---------------------------------------------------------------- блоки
def ore_overlay(ore, seed, glow_only=False):
    pal = ORES[ore]; img = blank(); r = random.Random(seed)
    for cx, cy in ((8, 8), (23, 11), (11, 23), (24, 24)):
        cx += r.randint(-2, 2); cy += r.randint(-2, 2)
        pieces = []
        for _ in range(3):
            x, y = cx + r.randint(-3, 3), cy + r.randint(-3, 3); h = r.randint(3, 5)
            pieces.append(poly((x - 2, y), (x, y - h), (x + 2, y), (x, y + 2)))
        halo = grow(grow(pieces[0] | pieces[1] | pieces[2]))
        if not glow_only: img = over(img, paint(STONE, np.full((32, 32), 3.0) + noise(seed, 16) * 2), halo)
        for i, m in enumerate(pieces):
            img = part(img, m, pal, 3.0 + i * .4 + (.9 if ore == "umbrite" else 0), seed + i, outline=not glow_only)
    return img

def storage(ore):
    pal = ORES[ore]
    img = paint(pal, lit(noise(70, 8) * 2, 5.5, 1.0, .5) + (noise(71, 32) - .5))
    for x0, y0 in ((0, 0), (16, 0), (0, 16), (16, 16)):
        m = (X >= x0 + 1) & (X <= x0 + 14) & (Y >= y0 + 1) & (Y <= y0 + 14)
        img = part(img, m, pal, 3.0, 72 + x0 + y0)
        inner = (X >= x0 + 5) & (X <= x0 + 10) & (Y >= y0 + 5) & (Y <= y0 + 10) & (np.abs(X - x0 - 7.5) + np.abs(Y - y0 - 7.5) <= 4)
        img = part(img, inner, pal, 4.2 if ore != "umbrite" else 3.8, 80)
    return img

# ================================================================ надеваемая броня
# Коробки модели: (часть тела, u, v, (x, y, z), (w, h, d), pivot, (rx, ry, rz), материал)
BASE = [("head", 0, 0, (-4, -8, -4), (8, 8, 8), None, None, "helm"), ("body", 16, 16, (-4, 0, -2), (8, 12, 4), None, None, "chest"),
        ("right_arm", 40, 16, (-3, -2, -2), (4, 12, 4), None, None, "arm"), ("left_arm", 40, 16, (-1, -2, -2), (4, 12, 4), None, None, "arm"),
        ("right_leg", 0, 16, (-2, 0, -2), (4, 12, 4), None, None, "boot"), ("left_leg", 0, 16, (-2, 0, -2), (4, 12, 4), None, None, "boot")]
PIVOTS = {"head": (0, 0, 0), "body": (0, 0, 0), "right_arm": (-5, 2, 0), "left_arm": (5, 2, 0), "right_leg": (-1.9, 12, 0), "left_leg": (1.9, 12, 0)}

def pack(boxes, width=128, top=32):
    """Раскладывает развёртки коробок полками ниже ванильной части текстуры."""
    x, y, row, out = 0, top, 0, []
    for part_, origin, size, pivot, rot, mat in boxes:
        wd, h, d = [int(math.ceil(c)) for c in size]
        fw, fh = 2 * (wd + d), d + h
        if x + fw > width: x, y, row = 0, y + row, 0
        out.append((part_, x, y, origin, size, pivot, rot, mat))
        x += fw; row = max(row, fh)
    assert y + row <= 128, "развёртка не помещается"
    return out

def dread():
    """Проклятая броня: череп, бараньи рога, рёбра, позвоночник, когти и рваный плащ."""
    out = []
    def box(part_, origin, size, pivot=(0, 0, 0), rot=(0, 0, 0), mat="iron"):
        out.append((part_, origin, size, pivot, rot, mat))
    # лицевая кость черепа с провалами глазниц и клыками
    box("head", (-4, -8, -6), (8, 3, 1), mat="bone")
    box("head", (-4, -5, -6), (1.6, 3, 1), mat="bone"); box("head", (2.4, -5, -6), (1.6, 3, 1), mat="bone")
    box("head", (-.6, -5, -6), (1.2, 3, 1), mat="bone")
    box("head", (-3, -2, -6), (6, 1, 1), mat="bone")
    for x, h in ((-3, 2.6), (-1.6, 1.4), (.8, 1.4), (2.2, 2.6)):
        box("head", (x, -1.1, -5.9), (.8, h, .8), mat="bone")
    box("head", (-2.4, -4.4, -5.4), (1.6, 1.4, .4), mat="eye"); box("head", (.8, -4.4, -5.4), (1.6, 1.4, .4), mat="eye")
    for i, (x, h) in enumerate(((-3.5, 3), (-1.8, 2), (-.5, 5), (.8, 2), (2.5, 3))):
        box("head", (x, -9 - h, -3), (1, h, 1), mat="iron")
    for s, arm, leg in ((-1, "right_arm", "right_leg"), (1, "left_arm", "left_leg")):
        def mx(x, wd): return x if s > 0 else -x - wd
        # огромные рога: в стороны, вверх и остриями внутрь и вперёд
        box("head", (mx(0, 4), -2, -2), (4, 4, 4), (s * 3.4, -7, 0), (0, 0, -s * .45), "horn")
        box("head", (mx(0, 4), -1.6, -1.6), (4, 3, 3), (s * 6.6, -8.8, 0), (0, s * .2, -s * 1.05), "horn")
        box("head", (-1.2, -5, -1.2), (2.4, 5, 2.4), (s * 8.4, -11.8, -.4), (.2, 0, s * .12), "horn")
        box("head", (-.8, -4, -.8), (1.6, 4, 1.6), (s * 7.8, -16.4, -1.2), (.55, 0, -s * .55), "horn")
        box("head", (-.5, -3, -.5), (1, 3, 1), (s * 6.0, -19.2, -3), (.95, 0, -s * .7), "tip")
        # наплечник-череп с шипами
        box(arm, (mx(-1.6, 7), -4.4, -3.6), (7, 4, 7), (0, 0, 0), (0, 0, s * .14), "iron")
        box(arm, (mx(.2, 4), -3.8, -4.8), (4, 3, 1.4), (0, 0, 0), (0, 0, s * .14), "bone")
        box(arm, (mx(.8, 1), -3.1, -5.2), (1, 1, .6), (0, 0, 0), (0, 0, s * .14), "eye")
        box(arm, (mx(2.6, 1), -3.1, -5.2), (1, 1, .6), (0, 0, 0), (0, 0, s * .14), "eye")
        for k, (dx, h, a) in enumerate(((0, 6, .35), (2.4, 4, .75), (-1.6, 3, .1))):
            box(arm, (-.8, -h, -.8), (1.6, h, 1.6), (s * (3 + dx), -4.4, k - 1), (0, 0, s * a), "tip" if k == 0 else "iron")
        # когти на кисти
        # латная перчатка и три изогнутых когтя из трёх звеньев по передней кромке кисти
        box(arm, (mx(-2.6, 6.2), 7, -3.8), (6.2, 4.2, 7.6), mat="iron")
        for x in (-1.6, .4, 2.4):
            px, py, pz = s * x, 10.6, -3.0
            for length, thick, angle, mat in ((2.6, 1.3, -.95, "iron"), (2.4, 1.0, -.35, "claw"), (2.2, .6, .55, "claw")):
                box(arm, (-thick / 2, 0, -thick / 2), (thick, length, thick), (px, py, pz), (angle, 0, 0), mat)
                py += math.cos(angle) * length * .9; pz += math.sin(angle) * length * .9
        px, py, pz = -s * 1.2, 9.4, -3.6                        # большой палец
        for length, thick, angle in ((2.4, 1.1, -1.1), (2.2, .7, -.2)):
            box(arm, (-thick / 2, 0, -thick / 2), (thick, length, thick), (px, py, pz), (angle, 0, 0), "claw")
            py += math.cos(angle) * length * .85; pz += math.sin(angle) * length * .85; px -= s * .2
        # наколенник-шип и когти на сапогах
        box(leg, (-2, 5, -4.6), (4, 3, 2), mat="bone")
        box(leg, (-.6, 2, -4.8), (1.2, 3, 1.2), rot=(.25, 0, 0), pivot=(0, 0, 0), mat="claw")
        box(leg, (-3, 6.6, -3), (6, 1.4, 6), mat="iron")
        for x in (-2.2, -.5, 1.2):
            box(leg, (x, 10.6, -5.4), (1, 1.4, 2.6), mat="claw")
    # грудная клетка и чёрное сердце
    box("body", (-.8, .5, -4.2), (1.6, 8, 1), mat="bone")
    for y, wd in ((1.2, 4.4), (3.6, 4), (6, 3.2)):
        box("body", (-.8 - wd, y, -4.0), (wd, 1.1, .9), (0, 0, 0), (0, 0, 0), "bone")
        box("body", (.8, y, -4.0), (wd, 1.1, .9), (0, 0, 0), (0, 0, 0), "bone")
    box("body", (-1.1, 2.4, -4.7), (2.2, 2.2, .7), mat="eye")
    for y in (1, 4, 7, 10):
        box("body", (-1, -.8, 0), (2, 1.6, 3), (0, y, 2.8), (.35, 0, 0), "bone")
    box("body", (-6, -2, -3.4), (12, 2.6, 6.8), mat="iron")
    # рваный плащ из отдельных полос разной длины
    for x, h, a in ((-5.6, 17, .20), (-3.3, 21, .24), (-1, 15, .17), (1.3, 22, .26), (3.6, 18, .21)):
        box("body", (0, 0, 0), (2.2, h, .4), (x, .5, 3.4), (a, 0, 0), "cloak")
    return pack(out)

def extras(cursed):
    if cursed:
        return dread()
    out = []
    def box(part_, u, v, origin, size, pivot=(0, 0, 0), rot=(0, 0, 0), mat="gold"):
        out.append((part_, origin, size, pivot, rot, mat))
    for s, arm in ((-1, "right_arm"), (1, "left_arm")):
        def mx(x, wd): return x if s > 0 else -x - wd          # зеркалим по X
        # рога: три всё более тонких сегмента, загибающихся вверх
        box("head", 0, 32, (mx(0, 4), -1.5, -1.5), (4, 3, 3), (s * 4.4, -6, 0), (0, 0, -s * .35), "horn")
        box("head", 14, 32, (mx(0, 4), -1, -1), (4, 2, 2), (s * 7.8, -7.2, 0), (0, 0, -s * 1.0), "horn")
        if cursed:
            box("head", 26, 32, (mx(0, 4), -.5, -.5), (4, 1, 1), (s * 9.6, -10.2, 0), (0, 0, -s * 1.5), "tip")
        # наплечник в два яруса с шипом
        box(arm, 0, 40, (mx(-1.8, 7), -4.6, -3.5), (7, 4, 7), (0, 0, 0), (0, 0, s * .12), "pauldron")
        box(arm, 28, 40, (mx(.8, 5), -1.2, -3.2), (5, 2, 6), (0, 0, 0), (0, 0, s * .2), "trim")
        if cursed:
            box(arm, 50, 40, (mx(-.5, 2), -4, -1), (2, 4, 2), (s * 3, -4.4, 0), (0, 0, s * .55), "tip")
            box(arm, 58, 40, (mx(-.5, 1), -3, -.5), (1, 3, 1), (s * .6, -4.6, 1.5), (0, 0, s * .25), "tip")
        leg = "right_leg" if s < 0 else "left_leg"
        box(leg, 0, 52, (-3, 6.2, -3), (6, 2, 6), mat="trim")
        box(leg, 24, 52, (-2, 10, -4.4), (4, 3, 2), mat="pauldron")
        if cursed: box(leg, 36, 52, (mx(0, 2), -1, -.5), (2, 1, 1), (s * 3, 7, 0), (0, 0, -s * .5), "tip")
    box("head", 40, 32, (-1.5, -7.6, -5.8), (3, 3, 1), mat="gem")
    for i, (x, h) in enumerate(((-4, 2), (-2.2, 3), (-.5, 4), (1.2, 3), (3, 2))):
        if cursed or i == 2:
            box("head", 48 + (i % 3) * 4, 32, (x, -9 - h, -4.8), (1, h, 1), mat="gold")
    box("body", 40, 52, (-2, 2.4, -4.2), (4, 4, 1), mat="gem")
    box("body", 50, 52, (-3, -.8, -3.6), (6, 2, 1), mat="trim")
    if cursed:
        for i, y in enumerate((1.5, 4.5, 7.5)):
            box("body", 30, 56, (-.5, -.5, 0), (1, 1, 4), (0, y + .5, 2.8), (.5, 0, 0), "tip")
    return pack(out)

SLOT_PARTS = {"helmet": ("head",), "chestplate": ("body", "right_arm", "left_arm"), "boots": ("right_leg", "left_leg")}

def faces(u, v, wd, h, d):
    wd, h, d = [int(math.ceil(c)) for c in (wd, h, d)]
    return {"top": (u + d, v, wd, d), "bottom": (u + d + wd, v, wd, d), "right": (u, v + d, d, h), "front": (u + d, v + d, wd, h),
            "left": (u + d + wd, v + d, d, h), "back": (u + 2 * d + wd, v + d, wd, h)}

def special(put, mat, wd, h, r, cursed, face):
    """Кость, когти, рога, ткань плаща, горящие глаза и чёрное железо."""
    for y in range(h):
        for x in range(wd):
            n = r.random()
            if mat == "bone":
                t = 7.6 - y / max(1, h) * 3 + (n - .5) * 2.4 - (3.5 if n > .93 else 0) - (2 if x in (0, wd - 1) or y == h - 1 else 0)
                put(x, y, BONE[max(0, min(11, int(t)))])
            elif mat in ("claw", "horn"):
                t = 2.2 + (y / max(1, h) * 6 if mat == "claw" else (wd - x) / max(1, wd) * 2.5) + (2.4 if mat == "horn" and x % 3 == 0 else 0) + (n - .5) * 1.5
                put(x, y, (BONE if mat == "claw" else CURSED if cursed else SILVER)[max(0, min(11, int(t + (2 if mat == "horn" else 0))))])
            elif mat == "cloak":
                if y > h * .72 and (n < (y / h - .72) * 3 or (x % 3 == 0 and y > h * .82)): continue
                if 8 < y < h * .7 and n > .985: continue
                put(x, y, (BLOOD if x % 4 == 1 else CURSED)[max(0, int((2 if x % 4 == 1 else 3.5) - y / h * 2 + n))])
            elif mat == "eye":
                edge = x in (0, wd - 1) or y in (0, h - 1)
                put(x, y, BLOOD[8] if edge and wd > 2 and h > 2 else (255, 150 + int(n * 60), 60))
            else:
                t = 4.2 + (n - .5) * 2 - y / max(1, h) * 1.8 + (3.4 if x == 0 or y == 0 else 0) - (2 if y == h - 1 else 0)
                col = (CURSED if cursed else UMBRAL)[max(0, min(11, int(t)))]
                if cursed and (x * 7 + y * 13) % 53 == 0: col = BLOOD[7]
                put(x, y, col)

def paint_face(img, rect, mat, face, cursed, seed):
    """rect в логических пикселях; текстура 128x128 - вдвое подробнее."""
    x0, y0, wd, h = [c * 2 for c in rect]
    pal = CURSED if cursed else UMBRAL; acc = BLOOD if cursed else TEAL; trim = GOLD if cursed else SILVER
    r = random.Random(seed)
    def put(x, y, col, a=255):
        if 0 <= x < wd and 0 <= y < h: img[y0 + y, x0 + x] = (*col, a)
    if cursed: trim = DIMGOLD
    if mat in ("bone", "claw", "horn", "cloak", "eye", "iron"):
        special(put, mat, wd, h, r, cursed, face)
        return
    base = {"gold": trim, "trim": trim, "gem": acc, "horn": CURSED if cursed else SILVER, "tip": acc}.get(mat, pal)
    for y in range(h):
        for x in range(wd):
            t = 5 + (r.random() - .5) * 1.6 - y / max(1, h) * 1.6
            if x == 0 or y == 0: t += 2.2
            if x == wd - 1 or y == h - 1: t -= 2.4
            if mat == "horn": t = 3 + (wd - x) / wd * 2 + (2.2 if x % 3 == 0 else 0) - y / max(1, h) * 2
            if mat == "gem": t = 9 - math.hypot(x - wd / 2 + 1, y - h / 2 + 1) * 1.5
            put(x, y, base[max(0, min(11, int(round(t))))])
    if mat == "gem":
        for x in range(wd): put(x, 0, trim[9]); put(x, h - 1, trim[5])
        for y in range(h): put(0, y, trim[9]); put(wd - 1, y, trim[5])
        put(2, 2, (255, 235, 220))
        return
    def band(y, col_i):
        col_i = col_i - 2 if cursed else col_i
        for x in range(wd):
            if cursed and (x * 5 + y) % 11 == 0: continue          # выщербленная кромка
            put(x, y, trim[col_i]); put(x, y + 1, trim[max(0, col_i - 4)])
    def rune(cx, cy):
        for dx, dy in ((0, -3), (0, -2), (0, -1), (0, 0), (0, 1), (0, 2), (0, 3), (-2, -1), (-1, -2), (1, -2), (2, -1), (-2, 1), (-1, 2), (1, 2), (2, 1)):
            put(cx + dx, cy + dy, acc[9 if dx == 0 else 7])
    if mat == "pauldron":
        band(h - 2, 9); 
        if wd >= 10 and h >= 6: rune(wd // 2, h // 2 - 1)
        if face == "top":
            for i in range(2, wd - 2, 4): put(i, h // 2, trim[10])
    elif mat == "helm" and cursed:
        if face == "front":
            for y in range(h):
                for x in range(wd): put(x, y, (4, 0, 0))                  # тьма под черепом
        else:
            for y in range(2, h - 2, 4):
                for x in range(1, wd - 1):
                    if (x + y) % 5 == 0: put(x, y, BLOOD[7]); put(x, y + 1, BLOOD[5])
    elif mat == "helm":
        if face == "front":
            band(0, 9)
            for y in range(h):
                for x in range(wd):
                    eyes = 6 <= y <= 9 and 2 <= x <= wd - 3
                    mouth = y >= 10 and 5 <= x <= wd - 6
                    if eyes or mouth: put(x, y, (0, 0, 0), 0)               # прорезь для лица
            for x in range(2, wd - 2): put(x, 5, trim[8]); put(x, 10 if x < 5 or x > wd - 6 else 5, trim[6])
            for y in range(1, 10): put(wd // 2 - 1, y, trim[9]); put(wd // 2, y, trim[6])
            for x in (3, 4, wd - 5, wd - 4): put(x, 3, acc[9])
        elif face in ("left", "right"):
            band(0, 9); rune(wd // 2, h // 2)
        elif face == "back":
            band(0, 9); band(h - 3, 7); rune(wd // 2, h // 2 - 1)
        elif face == "top":
            for y in range(h): put(wd // 2 - 1, y, trim[9]); put(wd // 2, y, trim[6])
    elif mat == "chest":
        if face in ("front", "back"):
            band(0, 9); band(h - 8, 8); band(h - 2, 7)
            for y in range(2, h - 8):
                put(2 + y // 3, y, trim[8]); put(wd - 3 - y // 3, y, trim[8])
            if face == "back": rune(wd // 2, 8)
            for x in range(1, wd - 1, 3): put(x, h - 5, acc[7]); put(x, h - 4, acc[5])
        elif face in ("left", "right"):
            band(h - 8, 8); band(h - 2, 7)
    elif mat == "arm":
        band(0, 9); band(h - 8, 8); band(h - 2, 7)
        if face in ("front", "left", "right"): rune(wd // 2, h - 14)
        if face == "bottom":
            for y in range(h):
                for x in range(wd): put(x, y, pal[2])
    elif mat == "boot":
        if face in ("front", "back", "left", "right"):
            for y in range(12):                                   # верх ноги не закрыт
                for x in range(wd): put(x, y, (0, 0, 0), 0)
            band(12, 9); band(h - 3, 7); rune(wd // 2, 17)
        elif face == "top":
            for y in range(h):
                for x in range(wd): put(x, y, (0, 0, 0), 0)

def armor_layer_1(kind):
    cursed = kind == "cursed"
    img = np.zeros((256, 256, 4), np.uint8)
    for i, (part_, u, v, origin, size, pivot, rot, mat) in enumerate(BASE + extras(cursed)):
        for face, rect in faces(u, v, *size).items():
            paint_face(img, rect, mat, face, cursed, i * 17 + len(face))
    return img

def armor_layer_2(kind):
    """Поножи рисуются обычной ванильной моделью: развёртка 64x32 (текстура 128x64)."""
    cursed = kind == "cursed"; pal = CURSED if cursed else UMBRAL; acc = BLOOD if cursed else TEAL; trim = GOLD if cursed else SILVER
    img = np.zeros((64, 128, 4), np.uint8)
    def fill(rect, fn):
        x0, y0, wd, h = [c * 2 for c in rect]
        r = random.Random(x0 * 31 + y0)
        for y in range(h):
            for x in range(wd):
                c = fn(x, y, wd, h, r)
                if c is not None: img[y0 + y, x0 + x] = (*c, 255)
    def leg(x, y, wd, h, r):
        if y in (9, 10): return trim[8 - (y - 9) * 3]
        if y in (h - 7, h - 6): return trim[7 - (y - h + 7) * 3]
        if x == wd // 2 and 12 <= y < h - 8: return acc[8 if y % 4 < 2 else 6]
        t = 5 + (r.random() - .5) * 1.6 + (2 if x == 0 else 0) - (2 if x == wd - 1 else 0)
        return pal[int(t)]
    def belt(x, y, wd, h, r):
        if y < h - 10: return None
        if y in (h - 10, h - 9, h - 2): return trim[8]
        if y in (h - 6, h - 5) and wd // 2 - 2 <= x <= wd // 2 + 1: return acc[9]
        return pal[int(4 + r.random() * 2)]
    for face, rect in faces(0, 16, 4, 12, 4).items():
        if face != "bottom": fill(rect, leg)
    for face, rect in faces(16, 16, 8, 12, 4).items():
        if face not in ("top", "bottom"): fill(rect, belt)
    return img

def textures():
    for n in ITEMS: save(item_texture(n), f"item/{n}.png")
    for i, ore in enumerate(ORES):
        save(ore_overlay(ore, 90 + i * 5), f"block/{ore}_ore.png")
        save(ore_overlay(ore, 90 + i * 5, True), f"block/{ore}_ore_glow.png")
        save(storage(ore), f"block/{ore}_block.png")
    for kind in SETS:
        save(armor_layer_1(kind), f"models/armor/{kind}_layer_1.png")
        save(armor_layer_2(kind), f"models/armor/{kind}_layer_2.png")

# ================================================================ модели блоков и предметов
def models():
    all_faces = ("north", "south", "east", "west", "up", "down")
    for ore in ORES:
        for deep, stone in ((False, "minecraft:block/stone"), (True, "minecraft:block/deepslate")):
            name = f"sylvaria_{'deepslate_' if deep else ''}{ore}_ore"
            def cube(f, t, tex, extra=None):
                el = {"from": [f] * 3, "to": [t] * 3, "faces": {d: {"texture": tex, "uv": [0, 0, 16, 16], "cullface": d} for d in all_faces}}
                el.update(extra or {}); return el
            els = [cube(0, 16, "#stone"), cube(-.02, 16.02, "#ore")]
            if ore != "umbrite":
                els.append(cube(-.04, 16.04, "#glow", {"shade": False, "forge_data": {"block_light": 12, "sky_light": 12, "ambient_occlusion": False}}))
            tex = {"stone": stone, "ore": f"sylvaria:block/{ore}_ore", "glow": f"sylvaria:block/{ore}_ore_glow", "particle": stone}
            w(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": els})
            w(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"sylvaria:block/{name}"}}})
            w(A / f"models/item/{name}.json", {"parent": f"sylvaria:block/{name}"})
        name = f"sylvaria_{ore}_block"
        w(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"sylvaria:block/{ore}_block"}})
        w(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"sylvaria:block/{name}"}}})
        w(A / f"models/item/{name}.json", {"parent": f"sylvaria:block/{name}"})
    for n in ITEMS:
        tool = any(n.endswith("_" + t) for t in TOOLS) or n == "cursed_scythe"
        m = {"parent": "minecraft:item/handheld" if tool else "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{n}"}}
        if n == "cursed_scythe":      # коса крупнее обычного инструмента
            m["display"] = {
                "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 7, 1], "scale": [1.5, 1.5, 1.0]},
                "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 7, 1], "scale": [1.5, 1.5, 1.0]},
                "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.1, 4.5, 1.1], "scale": [1.05, 1.05, 1.0]},
                "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.1, 4.5, 1.1], "scale": [1.05, 1.05, 1.0]}}
        w(A / f"models/item/{n}.json", m)

# ================================================================ Java-модель брони
def armor_java():
    def f(v): return f"{round(float(v), 3)}F"
    lines = []
    for kind in SETS:
        for slot, parts in SLOT_PARTS.items():
            lines.append(f"    private static void {kind}{slot.capitalize()}(PartDefinition root) {{")
            for i, (part_, u, v, origin, size, pivot, rot, mat) in enumerate(extras(kind == "cursed")):
                if part_ not in parts: continue
                lines.append(f'        add(root, "{part_}", "x{i}", {u}, {v}, {", ".join(map(f, origin))}, {", ".join(map(f, size))},\n'
                             f'                {", ".join(map(f, pivot))}, {", ".join(map(f, rot))});')
            lines.append("    }\n")
    cases = "\n".join(f'            case "{k}_{s}" -> {k}{s.capitalize()}(root);' for k in SETS for s in SLOT_PARTS)
    java = f'''package net.sylvariamod.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Объёмные модели брони: рога, наплечники, шипы и самоцветы поверх обычной формы.
 * ФАЙЛ СГЕНЕРИРОВАН tools/gear.py - правьте геометрию там.
 */
public final class SylvariaArmorModels {{

    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();

    private SylvariaArmorModels() {{
    }}

    /** key: набор и слот, например cursed_helmet. */
    public static HumanoidModel<LivingEntity> get(String key) {{
        return CACHE.computeIfAbsent(key, SylvariaArmorModels::build);
    }}

    private static HumanoidModel<LivingEntity> build(String key) {{
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(1.0F), 0.0F);
        PartDefinition root = mesh.getRoot();
        switch (key) {{
{cases}
            default -> {{
            }}
        }}
        return new HumanoidModel<>(LayerDefinition.create(mesh, 128, 128).bakeRoot());
    }}

    private static void add(PartDefinition root, String part, String name, int u, int v,
                            float x, float y, float z, float w, float h, float d,
                            float px, float py, float pz, float rx, float ry, float rz) {{
        root.getChild(part).addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }}

''' + "\n".join(lines).rstrip() + "\n}\n"
    p = REPO / "src/main/java/net/sylvariamod/client/model/SylvariaArmorModels.java"
    p.parent.mkdir(parents=True, exist_ok=True); p.write_text(java, encoding="utf-8")

# ================================================================ данные
def sy(n): return f"sylvaria:{n}"

def data():
    armor_java()
    import demon; demon.java()
    blocks = []
    def block_loot(name, entry_children):
        w(D / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry_children]}]})
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    drops = {"umbrite": "raw_umbrite", "moonsilver": "raw_moonsilver", "sanguine": "sanguine_crystal"}
    for ore, drop in drops.items():
        for deep in ("", "deepslate_"):
            name = f"sylvaria_{deep}{ore}_ore"; blocks.append(name)
            block_loot(name, {"type": "minecraft:alternatives", "children": [
                {"type": "minecraft:item", "name": sy(name), "conditions": [silk]},
                {"type": "minecraft:item", "name": sy(drop), "functions": [
                    {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                    {"function": "minecraft:explosion_decay"}]}]})
        block_loot(f"sylvaria_{ore}_block", {"type": "minecraft:item", "name": sy(f"sylvaria_{ore}_block")})

    def tag(path, values):
        old = json.loads(path.read_text())["values"] if path.exists() else []
        w(path, {"replace": False, "values": old + [v for v in values if v not in old]})
    b = MC / "tags/block"
    ores = [sy(n) for n in blocks]; stores = [sy(f"sylvaria_{o}_block") for o in ORES]
    tag(b / "mineable/pickaxe.json", ores + stores)
    tag(b / "needs_stone_tool.json", [v for v in ores + stores if "umbrite" in v])
    tag(b / "needs_iron_tool.json", [v for v in ores + stores if "umbrite" not in v])
    i = MC / "tags/item"
    for t, p in (("swords", "sword"), ("pickaxes", "pickaxe"), ("axes", "axe"), ("shovels", "shovel"), ("hoes", "hoe"),
                 ("head_armor", "helmet"), ("chest_armor", "chestplate"), ("leg_armor", "leggings"), ("foot_armor", "boots")):
        tag(i / f"{t}.json", [sy(f"{s}_{p}") for s in SETS] + ([sy("cursed_scythe")] if t == "swords" else []))

    def shaped(result, pattern, key, count=1):
        w(D / f"recipe/{result}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
            "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": sy(result), "count": count}})
    def shapeless(name, result, ingredients, count=1):
        w(D / f"recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [{"item": v} for v in ingredients], "result": {"id": sy(result), "count": count}})
    for raw, ingot in (("raw_umbrite", "umbrite_ingot"), ("raw_moonsilver", "moonsilver_ingot")):
        ore = raw[4:]
        for suffix, source in (("", [sy(raw)]), ("_from_ore", [sy(f"sylvaria_{ore}_ore"), sy(f"sylvaria_deepslate_{ore}_ore")])):
            for kind, time in (("smelting", 200), ("blasting", 100)):
                w(D / f"recipe/{ingot}{suffix}_{kind}.json", {"type": f"minecraft:{kind}", "category": "misc",
                    "ingredient": [{"item": s} for s in source], "result": {"id": sy(ingot)}, "experience": .7, "cookingtime": time})
    for ore, unit in (("umbrite", "umbrite_ingot"), ("moonsilver", "moonsilver_ingot"), ("sanguine", "sanguine_crystal")):
        shaped(f"sylvaria_{ore}_block", ["###", "###", "###"], {"#": sy(unit)})
        shapeless(f"{unit}_from_block", unit, [sy(f"sylvaria_{ore}_block")], 9)
    shapeless("cursed_ingot", "cursed_ingot", [sy("umbrite_ingot"), sy("sanguine_crystal"), sy("sanguine_crystal"), "minecraft:gold_ingot"])
    patterns = {"sword": ["#", "#", "s"], "pickaxe": ["###", " s ", " s "], "axe": ["##", "#s", " s"], "shovel": ["#", "s", "s"],
                "hoe": ["##", " s", " s"], "helmet": ["###", "# #"], "chestplate": ["# #", "###", "###"],
                "leggings": ["###", "# #", "# #"], "boots": ["# #", "# #"]}
    for s in SETS:
        mat = sy("umbrite_ingot" if s == "umbrite" else "cursed_ingot")
        for p, pattern in patterns.items():
            key = {"#": mat}
            if p in TOOLS: key["s"] = "minecraft:stick"
            shaped(f"{s}_{p}", pattern, key)
    shaped("cursed_scythe", ["###", " cs", " s "], {"#": sy("cursed_ingot"), "c": sy("sanguine_crystal"), "s": "minecraft:stick"})
    shaped("moon_charm", [" g ", "m m", " m "], {"g": "minecraft:gold_ingot", "m": sy("moonsilver_ingot")})
    shaped("blood_chalice", ["gcg", " g ", "ggg"], {"g": "minecraft:gold_ingot", "c": sy("sanguine_crystal")})
    shaped("shadow_orb", [" u ", "uec", " u "], {"u": sy("umbrite_ingot"), "e": "minecraft:ender_pearl", "c": sy("sanguine_crystal")})

    # редкая добыча в сокровищницах пирамиды
    for chest in ("temple_shard", "temple_book"):
        p = D / f"loot_table/chests/{chest}.json"; table = json.loads(p.read_text())
        entries = [{"type": "minecraft:item", "name": sy(n), "weight": wt} for n, wt in
                   (("sanguine_crystal", 8), ("cursed_ingot", 4), ("cursed_sword", 1), ("cursed_helmet", 1), ("cursed_boots", 1), ("shadow_orb", 1))]
        entries.append({"type": "minecraft:empty", "weight": 6})
        table["pools"] = table["pools"][:2] + [{"rolls": 2, "entries": entries}]
        w(p, table)

    ru = {"raw_umbrite": ("Raw Umbrite", "Сырое теневое железо"), "umbrite_ingot": ("Umbrite Ingot", "Слиток теневого железа"),
          "raw_moonsilver": ("Raw Moonsilver", "Сырое лунное серебро"), "moonsilver_ingot": ("Moonsilver Ingot", "Слиток лунного серебра"),
          "sanguine_crystal": ("Sanguine Crystal", "Кровавый кристалл"), "cursed_ingot": ("Cursed Ingot", "Проклятый слиток"),
          "cursed_scythe": ("Reaper of the Cursed Temple", "Жнец проклятого храма"), "moon_charm": ("Moon Charm", "Лунный оберег"),
          "blood_chalice": ("Blood Chalice", "Кровавая чаша"), "shadow_orb": ("Shadow Step Orb", "Сфера теневого шага")}
    parts = {"sword": ("Sword", "меч"), "pickaxe": ("Pickaxe", "кирка"), "axe": ("Axe", "топор"), "shovel": ("Shovel", "лопата"), "hoe": ("Hoe", "мотыга"),
             "helmet": ("Helmet", "шлем"), "chestplate": ("Chestplate", "нагрудник"), "leggings": ("Leggings", "поножи"), "boots": ("Boots", "сапоги")}
    cursed_ru = {"sword": "Проклятый меч", "pickaxe": "Проклятая кирка", "axe": "Проклятый топор", "shovel": "Проклятая лопата", "hoe": "Проклятая мотыга",
                 "helmet": "Рогатый шлем храма", "chestplate": "Нагрудник храма", "leggings": "Поножи храма", "boots": "Сапоги храма"}
    for p, (en, rus) in parts.items():
        ru[f"umbrite_{p}"] = (f"Umbrite {en}", f"Теневой {rus}" if p in ("sword", "axe", "helmet", "chestplate") else
                              {"pickaxe": "Теневая кирка", "shovel": "Теневая лопата", "hoe": "Теневая мотыга", "leggings": "Теневые поножи", "boots": "Теневые сапоги"}[p])
        ru[f"cursed_{p}"] = (f"Temple {en}", cursed_ru[p])
    tips = {"cursed_sword": ("Heals you on hit", "Возвращает здоровье при ударе"),
            "cursed_scythe": ("Strikes every foe around the target", "Бьёт всех врагов вокруг цели"),
            "cursed_pickaxe": ("Mining grants haste", "Копание ускоряет вас"),
            "cursed_axe": ("Hits slow the target", "Удар замедляет цель"),
            "cursed_set": ("Full set: immune to the temple curse; rage at low health", "Полный комплект: проклятие храма не действует; ярость при низком здоровье"),
            "moon_charm": ("In inventory: the curse builds up twice as slowly", "В инвентаре: проклятие копится вдвое медленнее"),
            "blood_chalice": ("Trade 3 hearts for strength and speed", "Отдайте 3 сердца за силу и скорость"),
            "shadow_orb": ("Step through shadow, up to 10 blocks", "Шаг сквозь тень до 10 блоков")}
    demon_text = {
        "key.categories.sylvaria": ("Sylvaria", "Сильвария"), "key.sylvaria.demon": ("Demon form", "Облик демона"),
        "key.sylvaria.demon_roar": ("Demon: dread roar", "Демон: рёв ужаса"),
        "key.sylvaria.demon_dash": ("Demon: infernal dash", "Демон: адский рывок"),
        "key.sylvaria.demon_fangs": ("Demon: underworld fangs", "Демон: клыки преисподней"),
        "demon.sylvaria.need_set": ("The temple answers only to the full cursed set", "Храм отвечает лишь полному проклятому комплекту"),
        "demon.sylvaria.cooldown": ("Not ready: %s s", "Ещё не готово: %s с"),
        "tooltip.sylvaria.cursed_demon": ("G: demon form (R, V, B: powers; jump in air: wings)", "G: облик демона (R, V, B: силы; прыжок в воздухе: крылья)")}
    for name, en, rus in (("transform", "Demon awakens", "Пробуждение демона"), ("revert", "Demon recedes", "Демон отступает"),
                          ("roar", "Demon roars", "Рёв демона"), ("flap", "Wings beat", "Взмах крыльев"), ("dash", "Demon charges", "Рывок демона"),
                          ("spikes", "Bone spikes erupt", "Шипы вырываются из земли"), ("step", "Heavy footstep", "Тяжёлый шаг"),
                          ("heartbeat", "Dark heartbeat", "Тёмное сердцебиение"), ("claw", "Claws rip", "Удар когтей")):
        demon_text[f"subtitles.sylvaria.demon.{name}"] = (en, rus)
    for idx, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"; lang = json.loads(p.read_text(encoding="utf-8"))
        for k, v in demon_text.items(): lang[k] = v[idx]
        w(p, lang)
    block_names = {"umbrite": ("Umbrite", "теневого железа"), "moonsilver": ("Moonsilver", "лунного серебра"), "sanguine": ("Sanguine", "кровавого кристалла")}
    for idx, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"; lang = json.loads(p.read_text(encoding="utf-8"))
        for k, v in ru.items(): lang[f"item.sylvaria.{k}"] = v[idx]
        for k, v in tips.items(): lang[f"tooltip.sylvaria.{k}"] = v[idx]
        for o, (en, rus) in block_names.items():
            lang[f"block.sylvaria.sylvaria_{o}_ore"] = (f"{en} Ore", f"Руда {rus}")[idx]
            lang[f"block.sylvaria.sylvaria_deepslate_{o}_ore"] = (f"Deepslate {en} Ore", f"Глубинная руда {rus}")[idx]
            lang[f"block.sylvaria.sylvaria_{o}_block"] = (f"{en} Block", f"Блок {rus}")[idx]
        w(p, lang)

# ================================================================ генерация руд
def worldgen(cf, pf):
    """Возвращает id расстановок в порядке добавления в шаг руд биомов."""
    ids = []
    for ore, size, count, lo, hi in (("umbrite", 9, 12, -40, 72), ("moonsilver", 6, 6, -10, 100), ("sanguine", 5, 5, -60, 24)):
        cf(f"{ore}_ore", {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": [
            {"target": {"predicate_type": "minecraft:tag_match", "tag": f"minecraft:{rock}_ore_replaceables"},
             "state": {"Name": sy(f"sylvaria_{deep}{ore}_ore")}} for rock, deep in (("stone", ""), ("deepslate", "deepslate_"))]}})
        pf(f"{ore}_ore", f"{ore}_ore", [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}},
            {"type": "minecraft:biome"}])
        ids.append(sy(f"{ore}_ore"))
    return ids

# ================================================================ предпросмотр
def preview(out):
    """Манекен в броне (по тем же коробкам, что и Java-модель) и все значки предметов."""
    def rotate(p, rot):
        x, y, z = p; rx, ry, rz = rot
        y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
        x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
        x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
        return x, y, z
    def figure(kind, yaw, size=(420, 560), scale=12):
        img = Image.new("RGBA", size, (48, 46, 66, 255)); quads = []
        layer = Image.fromarray(armor_layer_1(kind), "RGBA"); legs = Image.fromarray(armor_layer_2(kind), "RGBA")
        cursed = kind == "cursed"
        boxes = [(p, u, v, o, s, pv, rt, "skin", 0.0, None) for p, u, v, o, s, pv, rt, m in BASE]
        boxes += [(p, u, v, o, s, pv, rt, m, 1.0, layer) for p, u, v, o, s, pv, rt, m in BASE]
        boxes += [(p, u, v, o, s, pv, rt, m, 0.0, layer) for p, u, v, o, s, pv, rt, m in extras(cursed)]
        boxes += [(p, u, v, o, s, pv, rt, m, .5, legs) for p, u, v, o, s, pv, rt, m in BASE if p in ("body", "right_leg", "left_leg")]
        for part_, u, v, o, s, pivot, rot, mat, grow_, tex in boxes:
            x1, y1, z1 = [o[k] - grow_ for k in range(3)]; x2, y2, z2 = [o[k] + s[k] + grow_ for k in range(3)]
            corners = {"front": ((x1, y1, z1), (x2, y1, z1), (x1, y2, z1), .95), "back": ((x2, y1, z2), (x1, y1, z2), (x2, y2, z2), .7),
                       "right": ((x1, y1, z2), (x1, y1, z1), (x1, y2, z2), .75), "left": ((x2, y1, z1), (x2, y1, z2), (x2, y2, z1), .75),
                       "top": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), 1.1), "bottom": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), .5)}
            for face, rect in faces(u, v, *s).items():
                a, b, c, shade = corners[face]
                u0, v0, fw, fh = [q * 2 for q in rect]
                for i in range(fw):
                    for j in range(fh):
                        col = (196, 150, 120, 255) if tex is None else tex.getpixel((u0 + i, v0 + j))
                        if col[3] == 0: continue
                        pts = []
                        for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            p = [a[k] + (b[k] - a[k]) * (i + di) / fw + (c[k] - a[k]) * (j + dj) / fh for k in range(3)]
                            if pivot is not None:
                                p = rotate(p, rot); p = [p[k] + pivot[k] for k in range(3)]
                            p = [p[k] + PIVOTS[part_][k] for k in range(3)]
                            px, py, pz = p
                            qx, qz = px * math.cos(yaw) - pz * math.sin(yaw), px * math.sin(yaw) + pz * math.cos(yaw)
                            pts.append((size[0] / 2 + qx * scale, 255 + (py + qz * .12) * scale, qz - py * .02))
                        quads.append((sum(p[2] for p in pts) / 4, [(p[0], p[1]) for p in pts], tuple(min(255, int(q * shade)) for q in col[:3]) + (255,)))
        dr = ImageDraw.Draw(img)
        for _, pts, col in sorted(quads, key=lambda q: -q[0]): dr.polygon(pts, fill=col, outline=col)
        return img
    sheet = Image.new("RGBA", (1680, 560 + 4 * 150), (48, 46, 66, 255))
    for i, (kind, yaw) in enumerate((("cursed", .5), ("cursed", math.pi - .6), ("umbrite", .5), ("umbrite", math.pi - .6))):
        sheet.paste(figure(kind, yaw), (i * 420, 0))
    for i, n in enumerate(ITEMS):
        im = Image.fromarray(item_texture(n), "RGBA").resize((128, 128), Image.NEAREST)
        sheet.alpha_composite(im, ((i % 9) * 185 + 20, 570 + (i // 9) * 150))
    sheet.save(out)

if __name__ == "__main__":
    if "preview" in sys.argv: preview(sys.argv[-1])
