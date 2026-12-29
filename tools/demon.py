#!/usr/bin/env python3
"""Демон проклятого храма: геометрия, текстуры, Java-модель и предпросмотр из одного описания.
python3 tools/demon.py preview out.png"""
import json, math, random, subprocess, sys, tempfile
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

REPO = Path(__file__).resolve().parents[1]
TEX = REPO / "src/main/resources/assets/sylvaria/textures/entity"
W = 256          # логическая сторона развёртки; png в 2 раза подробнее

# имя, родитель, точка вращения, поворот покоя, коробки [(origin, size, материал)]
PARTS = []
def part(name, parent, pivot, rot=(0, 0, 0), boxes=()):
    PARTS.append((name, parent, pivot, rot, list(boxes)))

def claw(name, parent, pivot, first, size, curl, toward_front=False):
    """Изогнутый коготь из двух сужающихся звеньев."""
    w_, ln = size
    if toward_front:    # коготь лапы: растёт вперёд и загибается вниз
        part(name, parent, pivot, (first, 0, 0), [((-w_ / 2, -w_ / 2, -ln), (w_, w_, ln), "claw")])
        part(name + "t", name, (0, 0, -ln * .92), (curl, 0, 0), [((-w_ * .3, -w_ * .3, -ln * .85), (w_ * .6, w_ * .6, ln * .85), "claw")])
    else:               # коготь кисти: растёт вниз и загибается крючком
        part(name, parent, pivot, (first, 0, 0), [((-w_ / 2, 0, -w_ / 2), (w_, ln, w_), "claw")])
        part(name + "t", name, (0, ln * .92, 0), (curl, 0, 0), [((-w_ * .3, 0, -w_ * .3), (w_ * .6, ln * .9, w_ * .6), "claw")])

part("hips", None, (0, 4, 0), (0, 0, 0), [((-4.5, -3, -3.5), (9, 6, 8), "hide"), ((-5.5, -2, -2), (11, 3, 5), "bone")])
part("spine", "hips", (0, -2, 0), (.5, 0, 0), [((-4, -7, -2.5), (8, 8, 6), "flesh")]
     + [((-1, y, 3.2), (2, 2, 3), "bone") for y in (-6.5, -3)])
part("chest", "spine", (0, -6, 0), (.18, 0, 0), [
    ((-7, -10, -4), (14, 11, 9), "flesh"), ((-1.5, -7, -5.6), (3, 3, 1.4), "core"), ((-.8, -10, -5), (1.6, 10, 1), "bone")]
    + [((x, y, -5), (w_, 1.2, 1), "bone") for y, w_ in ((-8.6, 5.4), (-5.6, 4.6), (-2.6, 3.8)) for x in (-.8 - w_, .8)]
    + [((-1, y, 4.6), (2, 2, 3.4), "bone") for y in (-9.5, -6, -2.5)])
part("neck", "chest", (0, -9.5, -1.5), (.25, 0, 0), [((-3, -6, -3), (6, 7, 6), "hide"), ((-.8, -5, 2.6), (1.6, 1.8, 2.4), "bone")])
part("head", "neck", (0, -5.5, -.5), (-.82, 0, 0), [
    ((-4.5, -5.5, -5), (9, 8, 8), "flesh"), ((-3.2, -2.5, -12), (6.4, 4, 7), "flesh"),
    ((-4.8, -5.8, -5.8), (9.6, 2.4, 2), "bone"), ((-1.2, -3.4, -12.3), (2.4, 1.2, 5), "bone"),
    ((-4.2, -3.6, -5.5), (2.4, 1.5, .6), "eye"), ((1.8, -3.6, -5.5), (2.4, 1.5, .6), "eye")]
    + [((x, 1.4, z), (.9, h, .9), "tooth") for z, h in ((-11.8, 2.6), (-9.6, 1.6), (-7.6, 1.8)) for x in (-3, 2.1)]
    + [((-1.6, 1.4, -12), (.7, 1.2, .7), "tooth"), ((.9, 1.4, -12), (.7, 1.2, .7), "tooth")])
part("jaw", "head", (0, 2, -1), (.14, 0, 0), [((-3, 0, -10.6), (6, 2.2, 11), "hide"), ((-2.2, -.3, -9), (4.4, .4, 8), "core"), ((-.5, 1.8, -10.8), (1, 2, 1), "horn")]
    + [((x, -h, z), (.9, h + .2, .9), "tooth") for z, h in ((-10.4, 2.2), (-8.2, 1.5), (-6, 1.5)) for x in (-2.8, 1.9)])

for s, side in ((-1, "right"), (1, "left")):
    def mx(x, wd): return x if s > 0 else -x - wd
    part(f"{side}_horn", "head", (s * 3.6, -4.5, 0), (0, s * .15, -s * .45), [((mx(0, 5.5), -2.2, -2.2), (5.5, 4.4, 4.4), "horn")])
    part(f"{side}_horn2", f"{side}_horn", (s * 5, 0, 0), (0, s * .35, -s * .7), [((mx(0, 5.5), -1.7, -1.7), (5.5, 3.4, 3.4), "horn")])
    part(f"{side}_horn3", f"{side}_horn2", (s * 5, 0, 0), (0, s * .45, -s * .5), [((mx(0, 5), -1.2, -1.2), (5, 2.4, 2.4), "horn")])
    part(f"{side}_horn4", f"{side}_horn3", (s * 4.6, 0, 0), (0, s * .4, -s * .15), [((mx(0, 4), -.65, -.65), (4, 1.3, 1.3), "claw")])
    part(f"{side}_arm", "chest", (s * 8.2, -7.5, 0), (-.5, 0, -s * .28), [
        ((-2.2, -1, -2.6), (4.4, 10, 5.2), "flesh"), ((-3.2, -3, -3.4), (6.4, 4.4, 6.8), "hide"),
        ((mx(2.4, 3.6), -4, -.8), (3.6, 1.6, 1.6), "horn"), ((mx(2, 2.6), -1.4, -.7), (2.6, 1.4, 1.4), "horn")])
    part(f"{side}_forearm", f"{side}_arm", (0, 8.8, 0), (-.85, 0, s * .12), [
        ((-1.8, -.5, -2), (3.6, 10, 4), "hide"), ((-2.4, 5, -2.5), (4.8, 4.4, 5), "flesh"), ((-.5, -1, 1.6), (1, 2.4, 2.6), "horn")])
    part(f"{side}_hand", f"{side}_forearm", (0, 9.4, 0), (.25, 0, 0), [((-2.4, 0, -2), (4.8, 3.2, 4), "hide")])
    for f_, (x, z, spread) in enumerate(((-1.7, -1.2, .22), (0, -1.5, 0), (1.7, -1.2, -.22))):
        part(f"{side}_finger{f_}", f"{side}_hand", (x, 2.8, z), (-.55, 0, spread), [((-.65, 0, -.65), (1.3, 3, 1.3), "hide")])
        part(f"{side}_knuckle{f_}", f"{side}_finger{f_}", (0, 2.8, 0), (.25, 0, 0), [((-.55, 0, -.55), (1.1, 2.4, 1.1), "hide")])
        claw(f"{side}_claw{f_}", f"{side}_knuckle{f_}", (0, 2.2, 0), .35, (.95, 2.6), .75)
    part(f"{side}_thumb", f"{side}_hand", (-s * 2.2, .8, -.4), (-.45, 0, s * .8), [((-.65, 0, -.65), (1.3, 2.8, 1.3), "hide")])
    claw(f"{side}_thumbclaw", f"{side}_thumb", (0, 2.6, 0), .4, (.9, 2.4), .7)
    part(f"{side}_wing", "chest", (s * 3.5, -8.5, 4.5), (0, -s * .55, -s * .7), [
        ((mx(0, 17), -1.1, -1.1), (17, 2.2, 2.2), "hide"), ((mx(0, 17), .8, 0), (17, 15, 0), "membrane")])
    part(f"{side}_wing2", f"{side}_wing", (s * 16.5, 0, 0), (0, s * .5, s * 1.05), [
        ((mx(0, 19), -.9, -.9), (19, 1.8, 1.8), "hide"), ((mx(0, 19), .6, 0), (19, 18, 0), "membrane")])
    for f_, (roll, ln, drop) in enumerate(((-.35, 25, 17), (.45, 23, 16), (1.15, 18, 13))):
        part(f"{side}_wingf{f_}", f"{side}_wing2", (s * 18.5, 0, .1 * f_), (0, 0, s * roll), [
            ((mx(0, ln), -.5, -.5), (ln, 1, 1), "hide"), ((mx(0, ln), .3, 0), (ln, drop, 0), "membrane2")])
    claw(f"{side}_wingclaw", f"{side}_wing2", (s * 18.5, -1, 0), 2.6, (1.3, 3.4), .8)
    part(f"{side}_leg", "hips", (s * 5, 0, 0), (-.75, 0, -s * .07), [((-2.8, -2.5, -3.5), (5.6, 13, 7), "flesh")])
    part(f"{side}_shin", f"{side}_leg", (0, 9.5, -.5), (1.5, 0, 0), [((-1.9, -1, -2.2), (3.8, 11.5, 4.4), "hide"), ((-.5, -1.5, -3.4), (1, 3, 1.6), "horn")])
    part(f"{side}_meta", f"{side}_shin", (0, 10, 0), (-1.25, 0, 0), [((-1.4, -.5, -1.7), (2.8, 8.5, 3.4), "hide"), ((-.4, -.5, 1.4), (.8, 2.4, 2), "horn")])
    part(f"{side}_paw", f"{side}_meta", (0, 7.8, 0), (.5, 0, 0), [((-3, -1, -3.4), (6, 3, 5.6), "flesh")])
    for t_, (x, yaw) in enumerate(((-2.2, .3), (0, 0), (2.2, -.3))):
        part(f"{side}_toe{t_}", f"{side}_paw", (x, .6, -2.8), (0, yaw, 0), [((-1.05, -1.1, -3.6), (2.1, 2.3, 3.8), "hide")])
        claw(f"{side}_toeclaw{t_}", f"{side}_toe{t_}", (0, -.2, -3.4), .1, (1.2, 2.6), .7, toward_front=True)
    part(f"{side}_dew", f"{side}_paw", (-s * 2.6, -.4, 1.2), (0, s * 2.4, 0), [((-.6, -.6, -2), (1.2, 1.2, 2), "hide")])
    claw(f"{side}_dewclaw", f"{side}_dew", (0, 0, -1.8), .25, (.8, 1.8), .7, toward_front=True)

prev = "hips"
for i in range(8):
    wd = 7 - i * .72
    spikes = [((-.35, -wd / 2 - 1.8 + i * .1, 1.6), (.7, 2.2 - i * .12, 2), "horn")] if i < 7 else [
        ((-2.8, -.5, 4.5), (5.6, 1, 2.4), "claw"), ((-1.6, -.5, 6.9), (3.2, 1, 3), "claw"), ((-.5, -.5, 9.9), (1, 1, 2.6), "claw")]
    part(f"tail{i}", prev, (0, -1, 4) if i == 0 else (0, 0, 5.6), ((-.42, -.12, 0, .06, .1, .12, .14, .16)[i], 0, 0),
         [((-wd / 2, -wd / 2, -.4), (wd, wd, 6.4), "hide" if i % 2 else "flesh")] + spikes)
    prev = f"tail{i}"

def layout():
    """Раскладка развёрток полками: {(часть, номер коробки): (u, v)}."""
    items = [((n, i), s) for n, _, _, _, boxes in PARTS for i, (o, s, m) in enumerate(boxes)]
    dims = lambda s: tuple(int(math.ceil(c)) for c in s)
    items.sort(key=lambda it: -(dims(it[1])[1] + dims(it[1])[2]))
    out, x, y, row = {}, 0, 0, 0
    for key, size in items:
        wd, h, d = dims(size); fw, fh = 2 * (wd + d), h + d
        if x + fw > W: x, y, row = 0, y + row, 0
        out[key] = (x, y); x += fw; row = max(row, fh)
    assert y + row <= W, f"развёртка не помещается: {y + row}"
    return out

def faces(u, v, size):
    wd, h, d = (int(math.ceil(c)) for c in size)
    return {"top": (u + d, v, wd, d), "bottom": (u + d + wd, v, wd, d), "right": (u, v + d, d, h), "front": (u + d, v + d, wd, h),
            "left": (u + d + wd, v + d, d, h), "back": (u + 2 * d + wd, v + d, wd, h)}

# ---------------------------------------------------------------- текстуры
def ramp(*c): 
    a = np.array([[int(h[i:i + 2], 16) for i in (0, 2, 4)] for h in c], float); t = np.linspace(0, len(a) - 1, 12)
    i = np.minimum(t.astype(int), len(a) - 2); f = (t - i)[:, None]
    return [tuple(int(q) for q in row) for row in (a[i] * (1 - f) + a[i + 1] * f)]
FLESH = ramp("050203", "110608", "210b0e", "391216", "561c1e", "7a2c2a")
HIDE = ramp("030203", "0b0709", "150d11", "22151a", "352228", "4d333a")
BONE = ramp("1c1410", "3a2c22", "66523f", "99836a", "c4b297", "e6dcc4")
HORN = ramp("040303", "0f0b0b", "1f1716", "352927", "56433d", "7d675c")
MEMB = ramp("0a0204", "1c060a", "330b10", "4f1117", "701a1f", "93282a")
FIRE = ramp("3a0504", "7a0c06", "c22408", "f25a10", "ffa324", "ffe58a")

def effects():
    """Частицы, ритуальный круг и лента рун для превращения - всё своё."""
    tex = TEX.parent / "particle"
    def save(a, path): Image.fromarray(a, "RGBA").save(path)
    r = random.Random(5)
    for i in range(4):                                   # угольки и пепел
        ember = np.zeros((8, 8, 4), np.uint8)
        for y in range(8):
            for x in range(8):
                d = abs(x - 3.5) + abs(y - 3.5)
                if d <= 3 - i * .5: ember[y, x] = (*FIRE[int(max(3, 11 - d * 2.5))], 255)
        save(ember, tex / f"sylvaria_demon_ember_{i}.png")
        ash = np.zeros((16, 16, 4), np.uint8)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5) + r.random() * 3.5
                if d < 8 - i: ash[y, x] = (*HIDE[1 + int(r.random() * 3)], 200 - i * 30)
        save(ash, tex / f"sylvaria_demon_ash_{i}.png")
        rune = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(rune)
        pts = [(r.randrange(3, 13), r.randrange(2, 14)) for _ in range(5)]
        d.line(pts, fill=(*FIRE[8], 255)); d.line([(8, 1), (8, 14)], fill=(*FIRE[10], 255))
        rune.save(tex / f"sylvaria_demon_rune_{i}.png")
    spike = Image.new("RGBA", (16, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(spike)     # костяной шип из земли
    d.polygon([(3, 63), (6, 30), (8, 0), (10, 30), (13, 63)], fill=(*HORN[2], 255), outline=(*HORN[0], 255))
    d.line([(8, 2), (7, 34), (6, 63)], fill=(*BONE[8], 255), width=2)
    for y in range(36, 62, 6): d.line([(5, y), (9, y - 3)], fill=(*FIRE[7], 255))
    spike.resize((64, 64), Image.NEAREST).crop((0, 0, 64, 64))
    square = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); square.paste(spike, (24, 0)); square.save(tex / "sylvaria_demon_spike_0.png")

    # круг призыва: плоская коробка 48x0x48, верх и низ в развёртке 192x48
    size = 192; circle = Image.new("RGBA", (size, size), (0, 0, 0, 0)); d = ImageDraw.Draw(circle)
    c = size / 2
    for rad, col, wd in ((94, FIRE[5], 3), (86, FIRE[8], 1), (60, FIRE[6], 2), (26, FIRE[9], 2)):
        d.ellipse([c - rad, c - rad, c + rad, c + rad], outline=(*col, 255), width=wd)
    star = [(c + 60 * math.cos(-math.pi / 2 + i * 4 * math.pi / 5), c + 60 * math.sin(-math.pi / 2 + i * 4 * math.pi / 5)) for i in range(6)]
    d.line(star, fill=(*FIRE[8], 255), width=2)
    for i in range(16):
        a = i * math.tau / 16; x, y = c + 73 * math.cos(a), c + 73 * math.sin(a)
        pts = [(x + r.randint(-6, 6), y + r.randint(-6, 6)) for _ in range(4)]
        d.line(pts, fill=(*FIRE[9], 255), width=2); d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=(*FIRE[11], 255))
    sheet = Image.new("RGBA", (size * 4, size), (0, 0, 0, 0))
    sheet.paste(circle, (size, 0)); sheet.paste(circle, (size * 2, 0))
    sheet.save(TEX / "demon_circle.png")

    strip = np.zeros((96, 32, 4), np.uint8)                # вихрь крови и огня
    for y in range(96):
        for x in range(32):
            wave = math.sin(x * .5 + y * .16) + math.sin(y * .37 - x * .9)
            edge = 1 - abs(x - 15.5) / 16
            a = max(0, wave) * edge * (y / 96) ** .7
            if a > .18: strip[y, x] = (*FIRE[int(min(11, 2 + a * 7))], int(min(255, a * 260)))
    save(strip, TEX / "demon_vortex.png")

def textures():
    """Возвращает развёртку демона и пишет её вместе со слоем свечения."""
    skin = np.zeros((W * 2, W * 2, 4), np.uint8); glow = np.zeros_like(skin)
    place = layout()
    for n, _, _, _, boxes in PARTS:
        for i, (o, size, mat) in enumerate(boxes):
            for face, rect in faces(*place[n, i], size).items():
                x0, y0, wd, h = (c * 2 for c in rect)
                if wd == 0 or h == 0: continue
                r = random.Random(f"{n}{i}{face}")
                cracks = set()
                if mat == "flesh" and wd > 5:
                    for _ in range(max(1, wd * h // 90)):
                        cx, cy = r.randrange(wd), r.randrange(h)
                        for _ in range(r.randint(4, 9)):
                            cracks.add((cx, cy)); cx += r.choice((-1, 0, 1)); cy += r.choice((0, 1))
                def put(x, y, col, emit=False):
                    skin[y0 + y, x0 + x] = (*col, 255)
                    if emit: glow[y0 + y, x0 + x] = (*col, 255)
                for y in range(h):
                    for x in range(wd):
                        q = r.random(); shade = (2.6 if x == 0 or y == 0 else 0) - (2 if x == wd - 1 or y == h - 1 else 0) - y / h * 2
                        t = lambda base, noise_=2.4: max(0, min(11, int(base + shade + (q - .5) * noise_)))
                        if mat in ("membrane", "membrane2"):
                            u = x / max(1, wd - 1); vv = y / max(1, h - 1)
                            if face not in ("front", "back"): continue
                            if face == "back": u = 1 - u
                            if n.startswith("right"): u = 1 - u                     # корень крыла у тела
                            limit = (1 - u * (.35 if mat == "membrane" else .85)) * (.72 + .28 * abs(math.sin(u * math.pi * 3)))
                            if vv > limit or (q > .985 and vv > .3): continue       # рваный край и дыры
                            vein = any(abs(u - vv * k - off) < .025 for k, off in ((.1, .28), (.25, .55), (.4, .82)))
                            put(x, y, HIDE[7] if vein else MEMB[t(7 - vv * 3)])
                        elif mat == "flesh":
                            if (x, y) in cracks: put(x, y, FIRE[t(7, 4)], True)
                            else: put(x, y, FLESH[t(5.5 + (1.5 if (x // 3 + y // 4) % 2 else 0))])
                        elif mat == "hide": put(x, y, HIDE[t(6 + (1.6 if (x + y * 2) % 7 == 0 else 0))])
                        elif mat == "bone": put(x, y, BONE[t(7.5, 3)] if q < .94 else BONE[3])
                        elif mat == "tooth": put(x, y, BONE[t(9.5, 2)])
                        elif mat == "horn": put(x, y, HORN[t(5 + (3 if (x + y // 3) % 4 == 0 else 0))])
                        elif mat == "claw": put(x, y, HORN[t(3 + 6 * y / h)])
                        elif mat == "eye":
                            put(x, y, FIRE[11] if 0 < x < wd - 1 and 0 < y < h - 1 else FIRE[8], True)
                        else: put(x, y, FIRE[max(3, min(11, int(10 - math.hypot(x - wd / 2, y - h / 2) * 1.6 + q * 2)))], True)
    TEX.mkdir(parents=True, exist_ok=True)
    eyes = np.zeros((16, 16, 4), np.uint8); eyes[:, :] = (255, 90, 30, 255); eyes[1, :] = (255, 190, 90, 255)
    Image.fromarray(eyes, "RGBA").save(TEX / "eyes.png")
    effects()
    Image.fromarray(skin, "RGBA").save(TEX / "demon.png"); Image.fromarray(glow, "RGBA").save(TEX / "demon_glow.png")
    return skin

# ---------------------------------------------------------------- Java
def java():
    f = lambda v: f"{round(float(v), 3)}F"
    place = layout(); body = []
    var = {None: "root"}
    for n, parent, pivot, rot, boxes in PARTS:
        cubes = "".join(f"\n                .texOffs({place[n, i][0]}, {place[n, i][1]}).addBox({', '.join(map(f, o))}, {', '.join(map(f, s))})"
                        for i, (o, s, m) in enumerate(boxes))
        body.append(f'        PartDefinition {n} = {var[parent]}.addOrReplaceChild("{n}", CubeListBuilder.create(){cubes},\n'
                    f'                PartPose.offsetAndRotation({", ".join(map(f, pivot))}, {", ".join(map(f, rot))}));')
        var[n] = n
    src = f'''package net.sylvariamod.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Геометрия демона. ФАЙЛ СГЕНЕРИРОВАН tools/demon.py - правьте там. */
public final class DemonMesh {{

    private DemonMesh() {{
    }}

    public static ModelPart bake() {{
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
{chr(10).join(body)}
        return LayerDefinition.create(mesh, {W}, {W}).bakeRoot();
    }}
}}
'''
    p = REPO / "src/main/java/net/sylvariamod/client/model/DemonMesh.java"
    p.parent.mkdir(parents=True, exist_ok=True); p.write_text(src, encoding="utf-8")

# ---------------------------------------------------------------- предпросмотр
def rot_zyx(p, r):
    x, y, z = p; rx, ry, rz = r
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return [x, y, z]

def animate(states):
    """Запускает НАСТОЯЩИЙ DemonAnimator на заглушках и возвращает позы {кость: (xRot, yRot, zRot, x, y, z)}."""
    d = Path(tempfile.gettempdir()) / "demon_anim"; (d / "stub/net/minecraft/util").mkdir(parents=True, exist_ok=True)
    (d / "stub/net/minecraft/client/model/geom").mkdir(parents=True, exist_ok=True)
    mth = d / "stub/net/minecraft/util/Mth.java"; mp = d / "stub/net/minecraft/client/model/geom/ModelPart.java"
    mth.write_text("""package net.minecraft.util; public class Mth {
  public static final float PI=(float)Math.PI, TWO_PI=PI*2, DEG_TO_RAD=PI/180, HALF_PI=PI/2;
  public static float sin(float a){return (float)Math.sin(a);} public static float cos(float a){return (float)Math.cos(a);}
  public static float sqrt(float a){return (float)Math.sqrt(a);} public static float abs(float a){return Math.abs(a);}
  public static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
  public static float lerp(float t,float a,float b){return a+t*(b-a);} }""")
    mp.write_text("""package net.minecraft.client.model.geom; import java.util.*;
public class ModelPart { public float x,y,z,xRot,yRot,zRot; public float[] rest; public final Map<String,ModelPart> kids=new LinkedHashMap<>();
  public ModelPart getChild(String n){ModelPart p=kids.get(n); if(p==null)throw new RuntimeException("нет кости "+n); return p;}
  public void resetPose(){x=rest[0];y=rest[1];z=rest[2];xRot=rest[3];yRot=rest[4];zRot=rest[5];}
  public java.util.stream.Stream<ModelPart> getAllParts(){return java.util.stream.Stream.concat(java.util.stream.Stream.of(this),kids.values().stream().flatMap(ModelPart::getAllParts));} }""")
    build = [f'add(m,root,"{n}",{json.dumps(parent) if parent else "null"},new float[]{{{",".join(f"{v}f" for v in (*pv, *rt))}}});'
             for n, parent, pv, rt, _ in PARTS]
    shots = []
    for i, state in enumerate(states):
        assign = "".join(f"s.{k}={str(v).lower() if isinstance(v, bool) else str(float(v)) + 'f'};" for k, v in state.items())
        shots.append(f"{{DemonAnimator.State s=new DemonAnimator.State();{assign}DemonAnimator.animate(root,s);dump({i},m);}}")
    (d / "Main.java").write_text("import java.util.*; import net.minecraft.client.model.geom.ModelPart; import net.sylvariamod.client.demon.DemonAnimator;\n"
        "public class Main{static void add(Map<String,ModelPart> m,ModelPart root,String n,String p,float[] r){ModelPart c=new ModelPart();c.rest=r;c.resetPose();"
        "(p==null?root:m.get(p)).kids.put(n,c);m.put(n,c);}\n"
        'static void dump(int i,Map<String,ModelPart> m){m.forEach((n,p)->System.out.println(i+" "+n+" "+p.xRot+" "+p.yRot+" "+p.zRot+" "+p.x+" "+p.y+" "+p.z));}\n'
        "static void build(Map<String,ModelPart> m,ModelPart root){" + "".join(build) + "}\n"
        "public static void main(String[] a){ModelPart root=new ModelPart();root.rest=new float[6];Map<String,ModelPart> m=new HashMap<>();build(m,root);"
        + "".join(shots) + "}}")
    subprocess.run(["javac", "-nowarn", "-encoding", "utf-8", "-d", d / "bin", d / "Main.java",
                    REPO / "src/main/java/net/sylvariamod/client/demon/DemonAnimator.java", mth, mp], check=True)
    out = subprocess.run(["java", "-cp", d / "bin", "Main"], check=True, capture_output=True, text=True).stdout
    poses = [dict() for _ in states]
    for line in out.splitlines():
        a = line.split(); poses[int(a[0])][a[1]] = tuple(map(float, a[2:]))
    return poses

def matrices(pose):
    out = {}
    for n, parent, pv, rt, _ in PARTS:
        rx, ry, rz, x, y, z = pose.get(n, (*rt, *pv))
        cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
        R = (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
             @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))
        t = np.array([x, y, z])
        if parent: PR, Pt = out[parent]; R, t = PR @ R, PR @ t + Pt
        out[n] = (R, t)
    return out

def floor_of(pose):
    m = matrices(pose)
    return max((m[n][0] @ np.array([o[k] + (s[k] if i >> k & 1 else 0) for k in range(3)]) + m[n][1])[1]
               for n, _, _, _, boxes in PARTS if "wing" not in n for o, s, _m in boxes for i in range(8))

def render(skin, yaw, pose, floor, size=(620, 520), scale=5.0):
    place = layout(); m = matrices(pose); tex = np.array(skin).tolist(); quads = []
    ca, sa = math.cos(yaw), math.sin(yaw)
    for n, _, _, _, boxes in PARTS:
        R, t = m[n]
        for i, (o, s, mat) in enumerate(boxes):
            x1, y1, z1 = o; x2, y2, z2 = [o[k] + s[k] for k in range(3)]
            corners = {"front": ((x1, y1, z1), (x2, y1, z1), (x1, y2, z1), .95), "back": ((x2, y1, z2), (x1, y1, z2), (x2, y2, z2), .7),
                       "right": ((x1, y1, z2), (x1, y1, z1), (x1, y2, z2), .75), "left": ((x2, y1, z1), (x2, y1, z2), (x2, y2, z1), .75),
                       "top": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), 1.1), "bottom": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), .5)}
            for face, rect in faces(*place[n, i], s).items():
                a, b, c, sh = corners[face]; a, b, c = (np.array(v, float) for v in (a, b, c))
                u0, v0, fw, fh = (q * 2 for q in rect)
                if fw == 0 or fh == 0: continue
                A0 = R @ a + t; du = R @ (b - a) / fw; dv = R @ (c - a) / fh
                for ix in range(fw):
                    for iy in range(fh):
                        col = tex[v0 + iy][u0 + ix]
                        if col[3] == 0: continue
                        pts = []
                        for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            px, py, pz = A0 + du * (ix + di) + dv * (iy + dj)
                            qx, qz = px * ca - pz * sa, px * sa + pz * ca
                            pts.append((size[0] / 2 + qx * scale, size[1] * .84 + (py - floor + qz * .12) * scale, qz - py * .02))
                        lit = 1.0 if col[0] > 150 and col[0] > col[2] * 2 else sh
                        quads.append((sum(p[2] for p in pts) / 4, [(p[0], p[1]) for p in pts], tuple(min(255, int(q * lit)) for q in col[:3]) + (255,)))
    img = Image.new("RGBA", size, (70, 68, 94, 255)); d = ImageDraw.Draw(img)
    d.rectangle([0, size[1] * .84, size[0], size[1]], fill=(46, 44, 62, 255))
    for _, pts, col in sorted(quads, key=lambda q: -q[0]): d.polygon(pts, fill=col, outline=col)
    return img

def preview(out, mode):
    skin = textures(); side = -math.pi / 2
    shots = {"stand": [({}, 0), ({}, side), ({}, -.75), ({}, math.pi + .6)],
             "walk": [({"walk": i * (2 * math.pi / .45) / 6, "amount": 1, "time": i * 2}, side) for i in range(6)],
             "fly": [({"flight": 1, "time": 0}, side), ({"flight": 1, "time": 9}, -.8), ({"flight": 1, "time": 14}, side)],
             "acts": [({"swing": .2}, -.8), ({"swing": .55}, -.8), ({"roar": .45}, -.6), ({"spikes": .38}, -.8),
                      ({"spikes": .6}, side), ({"transform": .15}, -.6)]}[mode]
    poses = animate([s for s, _ in shots]); floor = floor_of(animate([{}])[0])
    print("низ модели в покое:", round(floor, 2))
    cols = 2 if mode == "stand" else 3
    sheet = Image.new("RGBA", (620 * cols, 520 * ((len(poses) + cols - 1) // cols)))
    for i, (pose, (_, yaw)) in enumerate(zip(poses, shots)):
        sheet.paste(render(skin, yaw, pose, floor, scale=3.9 if mode == "fly" else 4.6), ((i % cols) * 620, (i // cols) * 520))
    sheet.save(out)

if __name__ == "__main__":
    if "preview" in sys.argv:
        k = sys.argv.index("preview"); preview(sys.argv[k + 1], sys.argv[k + 2])
