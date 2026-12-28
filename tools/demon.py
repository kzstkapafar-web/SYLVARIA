#!/usr/bin/env python3
"""Демон проклятого храма: геометрия, текстуры, Java-модель и предпросмотр из одного описания.
python3 tools/demon.py preview out.png"""
import math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

REPO = Path(__file__).resolve().parents[1]
TEX = REPO / "src/main/resources/assets/sylvaria/textures/entity"
W = 160          # логическая сторона развёртки; png в 2 раза подробнее

# имя, родитель, точка вращения, поворот покоя, коробки [(origin, size, материал)]
PARTS = []
def part(name, parent, pivot, rot=(0, 0, 0), boxes=()):
    PARTS.append((name, parent, pivot, rot, list(boxes)))

part("body", None, (0, 7, 0), (.22, 0, 0), [
    ((-4, -7, -2.5), (8, 8, 5), "flesh"), ((-7, -16, -4), (14, 9, 8), "flesh"),
    ((-6, -13.5, -4.8), (5, 1.2, 1), "bone"), ((1, -13.5, -4.8), (5, 1.2, 1), "bone"),
    ((-5, -11, -4.8), (4, 1.2, 1), "bone"), ((1, -11, -4.8), (4, 1.2, 1), "bone"),
    ((-1, -15, -5), (2, 9, 1), "bone"), ((-1.5, -13, -5.6), (3, 3, 1), "core")]
    + [((-1, y, 3.6), (2, 2, 3), "bone") for y in (-15, -11.5, -8, -4.5, -1)])
part("head", "body", (0, -16, -3), (-.22, 0, 0), [
    ((-4.5, -8, -5), (9, 8, 8), "flesh"), ((-4.6, -8.2, -5.8), (9.2, 4, 1.2), "bone"),
    ((-3.6, -4.6, -5.3), (2.4, 1.6, .5), "eye"), ((1.2, -4.6, -5.3), (2.4, 1.6, .5), "eye"),
    ((-3.5, -2, -5.6), (1, 2.6, 1), "tooth"), ((-1.6, -2, -5.6), (.8, 1.4, 1), "tooth"),
    ((.8, -2, -5.6), (.8, 1.4, 1), "tooth"), ((2.5, -2, -5.6), (1, 2.6, 1), "tooth"),
    ((-.5, -12, -1), (1, 4, 3), "horn")])
part("jaw", "head", (0, -1, 1), (.18, 0, 0), [
    ((-3.5, 0, -6.4), (7, 2.2, 6), "flesh"), ((-3.2, -1.6, -6.2), (1, 1.8, 1), "tooth"), ((2.2, -1.6, -6.2), (1, 1.8, 1), "tooth"),
    ((-1.4, -.9, -6.2), (.8, 1, 1), "tooth"), ((.6, -.9, -6.2), (.8, 1, 1), "tooth"), ((-2.6, -.3, -5), (5.2, .4, 4), "core")])
for s, side in ((-1, "right"), (1, "left")):
    def mx(x, wd): return x if s > 0 else -x - wd
    part(f"{side}_horn", "head", (s * 3.5, -7, 0), (0, 0, -s * .5), [((mx(0, 6), -2.2, -2.2), (6, 4.4, 4.4), "horn")])
    part(f"{side}_horn2", f"{side}_horn", (s * 5.6, 0, 0), (0, s * .25, -s * .75), [((mx(0, 6), -1.7, -1.7), (6, 3.4, 3.4), "horn")])
    part(f"{side}_horn3", f"{side}_horn2", (s * 5.6, 0, 0), (0, s * .5, -s * .6), [
        ((mx(0, 5), -1.1, -1.1), (5, 2.2, 2.2), "horn"), ((mx(4.6, 4), -.6, -.6), (4, 1.2, 1.2), "claw")])
    part(f"{side}_arm", "body", (s * 8.5, -13.5, 0), (-.12, 0, -s * .22), [
        ((-2.5, -2.5, -3), (5, 13, 6), "flesh"), ((-3.5, -4, -3.8), (7, 5, 7.6), "hide"),
        ((mx(2.6, 4), -5, -1), (4, 2, 2), "horn"), ((mx(2.2, 3), -2.4, -.8), (3, 1.6, 1.6), "horn")])
    part(f"{side}_forearm", f"{side}_arm", (0, 10, 0), (-.45, 0, s * .1), [
        ((-2.8, 0, -3), (5.6, 12, 6), "hide"), ((-3.2, 8.5, -3.4), (6.4, 4.5, 6.8), "flesh"),
        ((mx(2.4, 4), 2, -.5), (4, 1.2, 1), "claw")])
    part(f"{side}_claws", f"{side}_forearm", (0, 13, 0), (-.35, 0, 0), [
        box for x in (-2.6, -.6, 1.4) for box in (((x, -.5, -3), (1.2, 3.5, 1.4), "hide"), ((x + .1, 2.6, -3.6), (1, 4, 1), "claw"))]
        + [((mx(-3.8, 1.2), -2, -.5), (1.2, 4.5, 1.2), "claw")])
    part(f"{side}_wing", "body", (s * 3.5, -13, 4), (0, -s * .45, -s * .42), [
        ((mx(0, 15), -1, -.8), (15, 2, 1.6), "hide"), ((mx(.5, 14), 1, 0), (14, 13, 0), "membrane"),
        ((mx(14, 1.2), -5, -.6), (1.2, 5, 1.2), "claw")])
    part(f"{side}_wingtip", f"{side}_wing", (s * 14.5, 0, 0), (0, s * .5, s * .55), [
        ((mx(0, 17), -.7, -.6), (17, 1.4, 1.2), "hide"), ((mx(0, 16), .5, 0), (16, 16, 0), "membrane2")])
    part(f"{side}_leg", None, (s * 4, 8, 0), (-.55, 0, -s * .06), [((-2.8, -1, -3), (5.6, 10, 6), "flesh")])
    part(f"{side}_shin", f"{side}_leg", (0, 8.5, -.5), (1.15, 0, 0), [
        ((-2, 0, -2), (4, 8, 4), "hide"), ((-.5, -1, 1.8), (1, 3, 2), "horn")])
    part(f"{side}_hoof", f"{side}_shin", (0, 7.5, 0), (-.6, 0, 0), [
        ((-2, -.5, -1.8), (4, 4.5, 3.6), "hide"), ((-2.6, 3.6, -4), (5.2, 2.4, 6), "claw")])
prev = "body"
for i in range(5):
    wd = 3.6 - i * .55
    part(f"tail{i}", prev, (0, 0, 2.6) if i == 0 else (0, 0, 5.4), (-.75 if i == 0 else .17 + i * .07, 0, 0),
         [((-wd / 2, -wd / 2, 0), (wd, wd, 6), "hide")] + ([((-.3, -wd / 2 - 1.4, 2), (.6, 1.6, 1.6), "horn")] if i < 4 else
         [((-2.4, -.4, 5), (4.8, .8, 2), "claw"), ((-1.2, -.4, 7), (2.4, .8, 3), "claw")]))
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

def textures():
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

def render(skin, yaw, pose, size=(620, 620), scale=9.5):
    place = layout(); info = {n: (par, pv, rt) for n, par, pv, rt, _ in PARTS}
    def world(name, p):
        while name:
            par, pv, rt = info[name]
            p = rot_zyx(p, [rt[k] + pose.get(name, (0, 0, 0))[k] for k in range(3)])
            p = [p[k] + pv[k] for k in range(3)]; name = par
        return p
    tex = Image.fromarray(skin, "RGBA"); quads = []
    for n, _, _, _, boxes in PARTS:
        for i, (o, s, mat) in enumerate(boxes):
            x1, y1, z1 = o; x2, y2, z2 = [o[k] + s[k] for k in range(3)]
            corners = {"front": ((x1, y1, z1), (x2, y1, z1), (x1, y2, z1), .95), "back": ((x2, y1, z2), (x1, y1, z2), (x2, y2, z2), .7),
                       "right": ((x1, y1, z2), (x1, y1, z1), (x1, y2, z2), .75), "left": ((x2, y1, z1), (x2, y1, z2), (x2, y2, z1), .75),
                       "top": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), 1.1), "bottom": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), .5)}
            for face, rect in faces(*place[n, i], s).items():
                a, b, c, sh = corners[face]; u0, v0, fw, fh = (q * 2 for q in rect)
                for ix in range(fw):
                    for iy in range(fh):
                        col = tex.getpixel((u0 + ix, v0 + iy))
                        if col[3] == 0: continue
                        pts = []
                        for di, dj in ((0, 0), (1, 0), (1, 1), (0, 1)):
                            px, py, pz = world(n, [a[k] + (b[k] - a[k]) * (ix + di) / fw + (c[k] - a[k]) * (iy + dj) / fh for k in range(3)])
                            qx, qz = px * math.cos(yaw) - pz * math.sin(yaw), px * math.sin(yaw) + pz * math.cos(yaw)
                            pts.append((size[0] / 2 + qx * scale, size[1] * .58 + (py + qz * .14) * scale, qz - py * .02))
                        lit = 1.0 if col[0] > 150 and col[0] > col[2] * 2 else sh
                        quads.append((sum(p[2] for p in pts) / 4, [(p[0], p[1]) for p in pts], tuple(min(255, int(q * lit)) for q in col[:3]) + (255,)))
    img = Image.new("RGBA", size, (48, 46, 66, 255)); d = ImageDraw.Draw(img)
    for _, pts, col in sorted(quads, key=lambda q: -q[0]): d.polygon(pts, fill=col, outline=col)
    return img

def preview(out):
    skin = textures()
    attack = {"right_arm": (-1.6, 0, .1), "right_forearm": (-.4, 0, 0), "jaw": (.55, 0, 0), "left_wing": (0, .25, -.25), "right_wing": (0, -.25, .25)}
    shots = [(0, {}), (.75, {}), (math.pi - .5, {}), (.55, attack)]
    sheet = Image.new("RGBA", (1240, 1240))
    for i, (yaw, pose) in enumerate(shots):
        sheet.paste(render(skin, yaw, pose), ((i % 2) * 620, (i // 2) * 620))
    sheet.save(out)

if __name__ == "__main__":
    if "preview" in sys.argv: preview(sys.argv[-1])
