#!/usr/bin/env python3
"""Все модели и блокстейты Sylvaria. Запуск: python3 tools/models.py"""
import json, math, random, shutil
from pathlib import Path

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/sylvaria"
GLOW = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
ALL = ("north", "south", "east", "west", "up", "down")
SIDES = ("north", "south", "east", "west")

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, separators=(",", ":")) + "\n", encoding="utf-8")

def T(n): return f"sylvaria:block/{n}"
def R(v): return round(v, 3)

def fit(a, b):
    """Отрезок UV той же длины внутри 0..16."""
    length = min(16.0, b - a); start = a % 16
    if start + length > 16: start = 16 - length
    return start, start + length

def auto_uv(face, f, t):
    x1, y1, z1, x2, y2, z2 = *f, *t
    u, v = {"north": ((16 - x2, 16 - x1), (16 - y2, 16 - y1)), "south": ((x1, x2), (16 - y2, 16 - y1)),
            "west": ((z1, z2), (16 - y2, 16 - y1)), "east": ((16 - z2, 16 - z1), (16 - y2, 16 - y1)),
            "up": ((x1, x2), (z1, z2)), "down": ((x1, x2), (16 - z2, 16 - z1))}[face]
    u1, u2 = fit(*u); v1, v2 = fit(*v)
    return [R(u1), R(v1), R(u2), R(v2)]

def box(f, t, tex, faces=ALL, glow=False, rot=None, uv=None, uvrot=None, shade=True, cull=False, rescale=False):
    """tex: '#key' или {грань: '#key', '*': '#key'}."""
    f = [R(c) for c in f]; t = [R(c) for c in t]
    el = {"from": f, "to": t, "faces": {}}
    for face in faces:
        d = {"texture": tex.get(face, tex.get("*")) if isinstance(tex, dict) else tex,
             "uv": uv or auto_uv(face, f, t)}
        if uvrot and face in uvrot: d["rotation"] = uvrot[face]
        if cull: d["cullface"] = face
        el["faces"][face] = d
    if rot:
        el["rotation"] = {"origin": [R(c) for c in rot[0]], "axis": rot[1], "angle": rot[2]}
        if rescale: el["rotation"]["rescale"] = True
    if glow: el["shade"] = False; el["forge_data"] = GLOW
    elif not shade: el["shade"] = False
    return el

def model(name, textures, elements, particle=None, render="minecraft:cutout", ao=False):
    textures = dict(textures); textures["particle"] = particle or next(iter(textures.values()))
    w(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": render,
                                        "ambientocclusion": ao, "textures": textures, "elements": elements})

def state(block, models, spin=True):
    """models: список имён или (имя, вес); spin добавляет 4 случайных поворота."""
    entries = []
    for m in models:
        name, weight = m if isinstance(m, tuple) else (m, 1)
        for y in ((0, 90, 180, 270) if spin else (0,)):
            e = {"model": T(name)}
            if y: e["y"] = y
            if weight > 1: e["weight"] = weight
            entries.append(e)
    w(A / f"blockstates/{block}.json", {"variants": {"": entries if len(entries) > 1 else entries[0]}})

def item(block, mdl=None): w(A / f"models/item/{block}.json", {"parent": T(mdl or block)})

# ================================================================ растения
def petal(cx, y, cz, direction, length, width, tex, tilt=0, glow=True, diagonal=False):
    """Лепесток-плоскость от центра наружу. direction: +x -x +z -z."""
    h = width / 2
    f, t, up, down = {
        "+x": ([cx, y, cz - h], [cx + length, y, cz + h], 0, 0),
        "-x": ([cx - length, y, cz - h], [cx, y, cz + h], 180, 180),
        "+z": ([cx - h, y, cz], [cx + h, y, cz + length], 90, 270),
        "-z": ([cx - h, y, cz - length], [cx + h, y, cz], 270, 90)}[direction]
    axis, sign = {"+x": ("z", 1), "-x": ("z", -1), "+z": ("x", -1), "-z": ("x", 1)}[direction]
    rot = ([cx, y, cz], "y", 45) if diagonal else (([cx, y, cz], axis, sign * tilt) if tilt else None)
    return box(f, t, tex, ("up", "down"), glow=glow, rot=rot, uv=[0, 0, 16, 16], uvrot={"up": up, "down": down}, shade=False)

DIRS = ("+x", "-x", "+z", "-z")

def stem(x1, z1, y1, x2, z2, y2, w_=0.9, tex="#stalk", parts=4):
    """Изогнутый стебель из коротких сегментов."""
    out = []
    for i in range(parts):
        a, b = i / parts, (i + 1) / parts
        x = x1 + (x2 - x1) * ((a + b) / 2) ** 2; z = z1 + (z2 - z1) * ((a + b) / 2) ** 2
        out.append(box([x - w_ / 2, y1 + (y2 - y1) * a, z - w_ / 2], [x + w_ / 2, y1 + (y2 - y1) * b + .15, z + w_ / 2], tex))
    return out

def base_leaves(cx=8, cz=8, seed=0, tex="#leaf"):
    r = random.Random(seed); out = []
    for i, d in enumerate(DIRS):
        out.append(petal(cx, .8 + i * .25 + r.random() * .5, cz, d, r.uniform(5, 6.8), r.uniform(3.2, 4.4), tex, 22.5, glow=False))
    return out

def head(cx, y, cz, petals=6.5, width=3.6, outer_tilt=22.5):
    """Многоярусный цветок: внешние, диагональные и внутренние лепестки, пестики."""
    out = [box([cx - 1.3, y - .9, cz - 1.3], [cx + 1.3, y + .1, cz + 1.3], "#stalk")]
    for d in DIRS:
        out.append(petal(cx, y, cz, d, petals, width, "#petal", outer_tilt))
        out.append(petal(cx, y - .25, cz, d, petals * .86, width * .8, "#petal", diagonal=True))
        out.append(petal(cx, y + .5, cz, d, petals * .55, width * .65, "#petal", 45))
    out.append(box([cx - 1.1, y, cz - 1.1], [cx + 1.1, y + 1.6, cz + 1.1], "#core", glow=True))
    for dx, dz, h in ((-.8, -.5, 3.6), (.7, -.7, 3.0), (.2, .8, 4.1)):
        out.append(box([cx + dx - .15, y + 1.4, cz + dz - .15], [cx + dx + .15, y + h, cz + dz + .15], "#stalk"))
        out.append(box([cx + dx - .45, y + h, cz + dz - .45], [cx + dx + .45, y + h + .8, cz + dz + .45], "#core", glow=True))
    return out

def bell(cx, y, cz):
    """Висячий колокольчик: купол, расходящаяся юбка и язычок."""
    out = [box([cx - .9, y + 2.6, cz - .9], [cx + .9, y + 3.4, cz + .9], "#leaf"),
           box([cx - 1.6, y + 1.4, cz - 1.6], [cx + 1.6, y + 2.8, cz + 1.6], "#petal", glow=True, uv=[5, 5, 11, 11]),
           box([cx - 2.2, y - .4, cz - 2.2], [cx + 2.2, y + 1.6, cz + 2.2], "#petal", SIDES + ("up",), glow=True, uv=[4, 4, 13, 12])]
    for d in DIRS:
        out.append(petal(cx + {"+x": 2.1, "-x": -2.1}.get(d, 0), y - .4, cz + {"+z": 2.1, "-z": -2.1}.get(d, 0),
                         d, 1.9, 3.4, "#petal", -45))
    out += [box([cx - .15, y - 1.6, cz - .15], [cx + .15, y + .2, cz + .15], "#stalk"),
            box([cx - .55, y - 2.4, cz - .55], [cx + .55, y - 1.5, cz + .55], "#core", glow=True)]
    return out

def flowers():
    def tex(n): return {"stalk": T("sylvaria_stalk"), "leaf": T("sylvaria_plant_leaf"),
                        "petal": T(f"sylvaria_petal_{n}"), "core": T(f"sylvaria_core_{n}")}
    models = {}
    models["star"] = [base_leaves(seed=1) + stem(8, 8, 0, 9, 7, 10.5) + head(9, 11.2, 7)
                      + stem(8, 8, 0, 3.5, 11, 5.5, .6) + head(3.5, 6, 11, 2.6, 1.6),
                      base_leaves(seed=2) + stem(8, 8, 0, 7, 9, 8.5) + head(7, 9.2, 9, 6, 3.4)
                      + stem(8, 8, 0, 12.5, 4.5, 6, .6) + head(12.5, 6.5, 4.5, 2.8, 1.7)]
    bells = []
    for seed, flip in ((3, 1), (4, -1)):
        X = lambda v: 8 + (v - 8) * flip
        els = base_leaves(seed=seed) + stem(8, 8, 0, X(5.5), 8, 14, .9, parts=6)
        els += [box([min(X(5.5), X(12.5)), 14, 7.6], [max(X(5.5), X(12.5)), 14.8, 8.4], "#stalk")]
        for bx, top, by, bz in ((12.5, 14.4, 9.6, 8), (8.6, 14.4, 7.0, 10.4), (3.4, 10, 4.2, 5.2)):
            els += [box([X(bx) - .25, by + 3, bz - .25], [X(bx) + .25, top, bz + .25], "#stalk")] + bell(X(bx), by, bz)
        els += [box([X(8.6) - .3, 14, 8], [X(8.6) + .3, 14.6, 10.6], "#stalk"),
                box([min(X(3.4), X(6)), 9.6, 4.9], [max(X(3.4), X(6)), 10.2, 5.5], "#stalk"),
                box([X(6) - .3, 9.6, 5.2], [X(6) + .3, 10.2, 8], "#stalk")]
        bells.append(els)
    models["bell"] = bells
    spiky = []
    for seed, h in ((5, 9.0), (6, 7.0)):
        els = base_leaves(seed=seed) + stem(8, 8, 0, 8, 8, h, 1.2)
        for d in DIRS:
            els += [petal(8, h + .4, 8, d, 7.5, 3, "#petal"), petal(8, h + .8, 8, d, 6.8, 2.6, "#petal", 22.5),
                    petal(8, h + 1.2, 8, d, 6, 2.4, "#petal", 45), petal(8, h + .1, 8, d, 7, 2.6, "#petal", diagonal=True),
                    petal(8, h, 8, d, 5, 2, "#petal", -22.5)]
        for ang in (0, 45, -45, 22.5):
            els.append(box([6.6, h + 1, 8], [9.4, h + 7, 8], "#petal", ("north", "south"), glow=True,
                           rot=([8, h + 1, 8], "y", ang), uv=[0, 0, 16, 16], uvrot={"north": 270, "south": 270}))
        els.append(box([6.4, h, 6.4], [9.6, h + 2.4, 9.6], "#core", glow=True, rot=([8, h, 8], "y", 45)))
        spiky.append(els)
    models["spiky"] = spiky
    clusters = []
    for seed in (7, 8):
        r = random.Random(seed); els = base_leaves(seed=seed)
        for x, z, h in ((8, 8, 13), (4, 5, 9), (12, 6, 10.5), (5, 12, 7), (11.5, 11.5, 8)):
            x += r.uniform(-.6, .6); z += r.uniform(-.6, .6); h += r.uniform(-1, 1)
            els += stem(8, 8, 0, x, z, h, .55)
            els.append(box([x - 1, h, z - 1], [x + 1, h + 2, z + 1], "#core", glow=True, rot=([x, h, z], "y", 45)))
            els.append(box([x - .6, h + 2, z - .6], [x + .6, h + 2.7, z + .6], "#core", glow=True))
            for d in DIRS:
                els.append(petal(x, h + .1, z, d, 2.6, 2, "#petal", 22.5))
            for k in range(2):
                bx, bz, by = x + r.uniform(-1.8, 1.8), z + r.uniform(-1.8, 1.8), h - r.uniform(1.5, 4)
                els.append(box([bx - .55, by, bz - .55], [bx + .55, by + 1.1, bz + .55], "#core", glow=True))
        clusters.append(els)
    models["cluster"] = clusters
    for n, variants in models.items():
        names = []
        for i, els in enumerate(variants):
            names.append(f"sylvaria_flower_{n}" + (f"_{i}" if i else ""))
            model(names[-1], tex(n), els, T(f"sylvaria_petal_{n}"))
        state(f"sylvaria_flower_{n}", names); item(f"sylvaria_flower_{n}")

# ================================================================ грибы
def disc(cx, y1, cz, r, h, tex, faces=ALL, glow=False):
    """Скруглённый диск из двух перекрещенных брусков и квадрата."""
    a, b = r, r * .62; c = r * .84
    return [box([cx - a, y1, cz - b], [cx + a, y1 + h, cz + b], tex, faces, glow=glow),
            box([cx - b, y1 + .01, cz - a], [cx + b, y1 + h - .01, cz + a], tex, faces, glow=glow),
            box([cx - c, y1 + .02, cz - c], [cx + c, y1 + h - .02, cz + c], tex, faces, glow=glow)]

def shroom(cx, cz, h, r, lx=0.0, lz=0.0, seed=0):
    rnd = random.Random(seed); sw = max(1.0, r * .34)
    els = disc(cx, 0, cz, sw * 1.55, max(1, h * .14), "#stem")
    els += stem(cx, cz, max(1, h * .12), cx + lx, cz + lz, h + .2, sw * 1.5, "#stem", 5)
    x, z = cx + lx, cz + lz
    els += disc(x, h * .62, z, sw * 1.2, .5, "#gills", glow=True)            # юбочка на ножке
    els += disc(x, h - .35, z, r * .93, .4, "#gills", ("down",), glow=True)   # пластинки
    for ang in (0, 45, -45):                                                # радиальные рёбра
        els.append(box([x - r * .86, h - 1.2, z], [x + r * .86, h, z], "#gills", ("north", "south"), glow=True,
                       rot=([x, h, z], "y", ang)))
    y = h
    for scale, th in ((1.0, .9), (1.06, .9), (.93, .9), (.76, .85), (.55, .75), (.3, .55)):
        th *= max(.6, r / 6)
        els += disc(x, y, z, r * scale, th, "#cap"); y += th - .02
    for i in range(int(r * 2.2)):                                           # капли по краю
        a = i * math.tau / int(r * 2.2) + rnd.random() * .3
        dx, dz = math.cos(a) * r * .9, math.sin(a) * r * .9; ln = rnd.uniform(.5, 1.9)
        els.append(box([x + dx - .28, h - ln, z + dz - .28], [x + dx + .28, h + .3, z + dz + .28], "#cap"))
        els.append(box([x + dx - .4, h - ln - .6, z + dz - .4], [x + dx + .4, h - ln + .1, z + dz + .4], "#drop", glow=True))
    for i in range(int(r * 1.6)):                                           # светящиеся бородавки
        a = rnd.random() * math.tau; d = rnd.uniform(.15, .75) * r; s = rnd.uniform(.3, .7) * max(.7, r / 6)
        ty = y - (d / r) ** 2 * (y - h) * .8
        dx, dz = math.cos(a) * d, math.sin(a) * d
        els.append(box([x + dx - s, ty - .5, z + dz - s], [x + dx + s, ty + .35, z + dz + s], "#drop", glow=True))
    return els

def sprouts(points):
    out = []
    for x, z, h in points:
        out += [box([x - .35, 0, z - .35], [x + .35, h, z + .35], "#stem"),
                box([x - 1.1, h, z - 1.1], [x + 1.1, h + .7, z + 1.1], "#cap"),
                box([x - .65, h + .7, z - .65], [x + .65, h + 1.2, z + .65], "#cap"),
                box([x - 1, h - .05, z - 1], [x + 1, h, z + 1], "#gills", ("down",), glow=True)]
    return out

def mushrooms():
    tex = {"cap": T("sylvaria_mushroom_cap"), "gills": T("sylvaria_mushroom_gills"),
           "stem": T("sylvaria_mushroom_stem"), "drop": T("sylvaria_glow_crystal"), "moss": T("sylvaria_grass_top")}
    sets = {
        "sylvaria_glow_mushroom_small": [
            shroom(7.5, 8, 4.5, 3.2, .8, 0, 1) + sprouts([(12, 11, 1.6), (4, 4, 1.0)]),
            shroom(9, 9, 3.6, 2.8, -.6, -.6, 2) + shroom(4.5, 4.5, 2.4, 1.9, -.5, 0, 3)],
        "sylvaria_glow_mushroom": [
            shroom(6, 6, 8, 4.3, -1, -.6, 4) + shroom(11.5, 11.5, 4.5, 3, .8, .6, 5) + sprouts([(3.5, 12, 1.8), (13, 4, 1.2), (8, 13.5, .9)]),
            shroom(10, 6, 7, 4, 1, -.8, 6) + shroom(5, 10.5, 5.5, 3.2, -1, .4, 7) + sprouts([(12, 12.5, 2), (4, 3, 1.3)])],
        "sylvaria_glow_mushroom_big": [
            shroom(8, 8, 11, 7, 1, .5, 8) + shroom(2.8, 12.8, 3.6, 2.2, -.6, .3, 9) + sprouts([(13.5, 3, 2.2), (3, 3, 1.4)]),
            shroom(8, 8, 9.5, 7.4, -1.2, .4, 10) + shroom(13, 13, 3, 2, .4, .4, 11) + sprouts([(3, 4, 1.8)])],
    }
    for name, variants in sets.items():
        names = []
        for i, els in enumerate(variants):
            names.append(name + (f"_{i}" if i else ""))
            model(names[-1], tex, els, tex["cap"])
        state(name, names); item(name)

# ================================================================ кристаллы и стручок
def prism(cx, cz, half, height, axis=None, angle=0, y=0, tex="#c"):
    rot = ([cx, y, cz], axis, angle) if axis else None
    els = [box([cx - half, y, cz - half], [cx + half, y + height, cz + half], tex, glow=True, rot=rot)]
    top = y + height
    for scale, th in ((.74, half * .75), (.45, half * .65), (.18, half * .55)):
        hh = half * scale
        els.append(box([cx - hh, top, cz - hh], [cx + hh, top + th, cz + hh], tex, glow=True, rot=rot)); top += th
    return els

def rubble(seed, tex="#rock"):
    r = random.Random(seed); els = []
    for _ in range(9):
        x, z, s, h = r.uniform(3, 13), r.uniform(3, 13), r.uniform(.8, 2.2), r.uniform(.5, 2)
        els.append(box([x - s, 0, z - s], [x + s, h, z + s], tex, rot=([x, 0, z], "y", r.choice((0, 22.5, -22.5, 45)))))
    return els

def crystals():
    names = []
    for v in range(3):
        r = random.Random(20 + v)
        els = rubble(v) + prism(8 + r.uniform(-1, 1), 8 + r.uniform(-1, 1), 1.9 - v * .15, 10 - v)
        for cx, cz, axis, ang in ((5, 8, "z", 22.5), (11, 8, "z", -22.5), (8, 5, "x", -22.5), (8, 11, "x", 22.5),
                                  (4.6, 4.6, "z", 45), (11.4, 11.4, "x", 45), (11.5, 4.5, "x", -22.5), (4.5, 11.5, "z", 22.5)):
            els += prism(cx + r.uniform(-.7, .7), cz + r.uniform(-.7, .7), r.uniform(.6, 1.2), r.uniform(3, 7), axis, ang)
        for _ in range(7):
            x, z = r.uniform(2, 14), r.uniform(2, 14)
            els += prism(x, z, r.uniform(.3, .55), r.uniform(.8, 2.4))[:3]
        names.append("sylvaria_glow_crystal" + (f"_{v}" if v else ""))
        model(names[-1], {"c": T("sylvaria_glow_crystal"), "rock": T("sylvaria_soil")}, els)
    state("sylvaria_glow_crystal", names); item("sylvaria_glow_crystal")

def pod():
    tex = {"g": T("sylvaria_pod_glow"), "v": T("sylvaria_stalk"), "leaf": T("sylvaria_sapling_leaf")}
    names = []
    for v, drop in enumerate((0, 1.6)):
        els = []
        x = 8
        for i, y in enumerate((14, 12, 10 - drop)):
            top = 16 if i == 0 else (14, 12)[i - 1]
            els.append(box([x - .4, y, 7.6], [x + .4, top + .1, 8.4], "#v")); x = 8 + (.5 if i == 0 else 0)
        b = 2.6 - drop                                                        # низ фонаря
        els += [box([6.6, b + 6.4, 6.6], [9.4, b + 7.6, 9.4], "#v")]
        els += disc(8, b + 5.4, 8, 2.3, 1.1, "#g", glow=True) + disc(8, b + 2.2, 8, 3.4, 3.3, "#g", glow=True)
        els += disc(8, b + 1.1, 8, 2.5, 1.2, "#g", glow=True) + disc(8, b, 8, 1.3, 1.2, "#g", glow=True)
        for d in DIRS:
            els.append(petal(8, b + 7.2, 8, d, 5.4, 4, "#leaf", -45, glow=False))
            els.append(petal(8, b + 6.9, 8, d, 4.2, 3, "#leaf", diagonal=True, glow=False))
            els.append(petal(8, 14.5, 8, d, 4.5, 3, "#leaf", -22.5, glow=False))
        for dx, dz in ((3.3, 0), (-3.3, 0), (0, 3.3), (0, -3.3)):               # прожилки клетки
            els.append(box([8 + dx - .25, b + 1.6, 8 + dz - .25], [8 + dx + .25, b + 6.4, 8 + dz + .25], "#v"))
        els += [box([7.75, b - 2.2, 7.75], [8.25, b, 8.25], "#v"), box([7.4, b - 3, 7.4], [8.6, b - 1.8, 8.6], "#g", glow=True)]
        names.append("sylvaria_glow_pod" + (f"_{v}" if v else ""))
        model(names[-1], tex, els)
    state("sylvaria_glow_pod", names); item("sylvaria_glow_pod")

def sapling():
    els = stem(8, 8, 0, 8.6, 7.6, 11, 1.6, "#bark", 5) + disc(8, 0, 8, 1.8, .9, "#bark")
    for d in DIRS:
        els.append(petal(8, .5, 8, d, 4.5, 1.2, "#bark", glow=False, diagonal=True))
    for x, y, z, ln in ((8, 6, 8, 5), (8.2, 8.5, 7.9, 4.5), (8.6, 11, 7.6, 5.5), (8.6, 12.5, 7.6, 4)):
        for i, d in enumerate(DIRS):
            els.append(petal(x, y + i * .2, z, d, ln, ln * .75, "#leaf", 22.5 if y > 7 else 0, glow=False))
            els.append(petal(x, y - .6, z, d, ln * .8, ln * .6, "#leaf", diagonal=True, glow=False))
    els.append(box([8, 11.5, 7], [9.2, 14, 8.2], "#leaf", rot=([8.6, 12, 7.6], "y", 45)))
    model("sylvaria_sapling", {"bark": T("sylvaria_log"), "leaf": T("sylvaria_sapling_leaf")}, els, T("sylvaria_sapling_leaf"))
    state("sylvaria_sapling", ["sylvaria_sapling"]); item("sylvaria_sapling")

# ================================================================ блоки
def full(tex): return box([0, 0, 0], [16, 16, 16], tex, cull=True)

def simple_cube(name, textures, parent="minecraft:block/cube_all", render=None):
    m = {"parent": parent, "textures": textures}
    if render: m["render_type"] = render
    w(A / f"models/block/{name}.json", m)

def cross_planes(tex, y1, y2, inset, angles=(45, -45)):
    return [box([inset, y1, 8], [16 - inset, y2, 8], tex, ("north", "south"), rot=([8, 8, 8], "y", a),
                uv=[0, 0, 16, 16], shade=False, rescale=True) for a in angles]

def leaves():
    names = []
    for v in range(3):
        els = [box([0, 0, 0], [16, 16, 16], "#l", cull=True)]
        r = random.Random(30 + v)
        els += cross_planes("#f", -4, 20, -3)
        for axis in ("x", "z"):
            f, t, faces = ([-3, 8, -3], [19, 8, 19], ("up", "down"))
            els.append(box(f, t, "#f", faces, rot=([8, 8, 8], axis, r.choice((22.5, -22.5))), uv=[0, 0, 16, 16], shade=False))
        names.append("sylvaria_leaves" + (f"_{v}" if v else ""))
        model(names[-1], {"l": T("sylvaria_leaves"), "f": T("sylvaria_leaf_fringe")}, els, T("sylvaria_leaves"), ao=True)
    state("sylvaria_leaves", names); item("sylvaria_leaves")

def ground():
    simple_cube("sylvaria_soil", {"all": T("sylvaria_soil")})
    state("sylvaria_soil", ["sylvaria_soil"]); item("sylvaria_soil")
    tex = {"top": T("sylvaria_grass_top"), "side": T("sylvaria_grass_side"), "bottom": T("sylvaria_soil")}
    simple_cube("sylvaria_grass_block", tex, "minecraft:block/cube_bottom_top")
    names = [("sylvaria_grass_block", 9)]
    for i in range(3):
        r = random.Random(40 + i)
        els = [box([0, 0, 0], [16, 16, 16], {"up": "#top", "down": "#bottom", "*": "#side"}, cull=True)]
        for _ in range(3):
            x, z = r.uniform(3, 13), r.uniform(3, 13); h = r.uniform(4, 8); a = r.choice((45, -45, 22.5))
            for ang in (a, a - 45 if a > 0 else a + 45):
                els.append(box([x - 3.5, 16, z], [x + 3.5, 16 + h, z], "#tuft", ("north", "south"),
                               rot=([x, 16, z], "y", ang), uv=[0, 0, 16, 16], shade=False))
        model(f"sylvaria_grass_block_tuft_{i}", {**tex, "tuft": T(f"sylvaria_tuft_{i}")}, els, tex["bottom"], ao=True)
        names.append(f"sylvaria_grass_block_tuft_{i}")
    state("sylvaria_grass_block", names); item("sylvaria_grass_block")

def logs():
    for name, side, end in (("sylvaria_log", "sylvaria_log", "sylvaria_log_top"),
                            ("sylvaria_stripped_log", "sylvaria_stripped_log", "sylvaria_stripped_log_top"),
                            ("sylvaria_temple_pillar", "sylvaria_temple_pillar", "sylvaria_temple_pillar_top"),
                            ("sylvaria_mushroom_stem", "sylvaria_mushroom_stem", "sylvaria_mushroom_gills")):
        tex = {"side": T(side), "end": T(end)}
        simple_cube(name, tex, "minecraft:block/cube_column")
        simple_cube(name + "_horizontal", tex, "minecraft:block/cube_column_horizontal")
        w(A / f"blockstates/{name}.json", {"variants": {
            "axis=y": {"model": T(name)},
            "axis=z": {"model": T(name + "_horizontal"), "x": 90},
            "axis=x": {"model": T(name + "_horizontal"), "x": 90, "y": 90}}})
        item(name)

def cubes():
    for name in ("sylvaria_planks", "sylvaria_crystal_block", "sylvaria_mushroom_cap", "sylvaria_temple_stone_cracked"):
        simple_cube(name, {"all": T(name)})
        state(name, [name], spin=False); item(name)
    simple_cube("sylvaria_dark_bricks", {"all": T("sylvaria_dark_bricks")})
    simple_cube("sylvaria_dark_bricks_mossy", {"all": T("sylvaria_dark_bricks_mossy")})
    state("sylvaria_dark_bricks", [("sylvaria_dark_bricks", 7), "sylvaria_dark_bricks_mossy"], spin=False)
    item("sylvaria_dark_bricks")

def overlay(tex="#glow"):
    e = box([-.02, -.02, -.02], [16.02, 16.02, 16.02], tex, glow=True, uv=[0, 0, 16, 16])
    for f, d in e["faces"].items(): d["cullface"] = f
    return e

def glowing_cubes():
    for name in ("sylvaria_dark_bricks_runed", "sylvaria_rune_floor", "portal_frame"):
        els = [full("#base"), overlay()]
        textures = {"base": T(name), "glow": T(name + "_glow")}
        if name == "portal_frame":                      # золотые заклёпки по углам граней
            textures["gold"] = T("sylvaria_gold_trim")
            for x in (-.35, 13.85):
                for y in (-.35, 13.85):
                    for z in (-.35, 13.85):
                        els.append(box([x, y, z], [x + 2.5, y + 2.5, z + 2.5], "#gold"))
        model(name, textures, els, textures["base"], ao=True)
        state(name, [name], spin=False); item(name)

def altar():
    tex = {"side": T("sylvaria_altar_side"), "top": T("sylvaria_altar_top"), "glow": T("sylvaria_altar_top_glow"),
           "col": T("sylvaria_temple_pillar"), "c": T("sylvaria_altar_crystal"), "gold": T("sylvaria_gold_trim"),
           "rune": T("sylvaria_dark_bricks_runed"), "runeglow": T("sylvaria_dark_bricks_runed_glow")}
    els = [box([0, 0, 0], [16, 1.6, 16], "#side"), box([1, 1.6, 1], [15, 3, 15], "#side"),
           box([2.2, 3, 2.2], [13.8, 4, 13.8], "#gold"),
           box([4.5, 4, 4.5], [11.5, 9.5, 11.5], "#col", SIDES)]
    for x in (3.2, 10.8):                                        # четыре контрфорса
        for z in (3.2, 10.8):
            els += [box([x, 4, z], [x + 2, 8, z + 2], "#col"), box([x + .3, 8, z + .3], [x + 1.7, 9.5, z + 1.7], "#col")]
    for f, t, face in (([5.5, 4.5, 4.45], [10.5, 9.5, 4.45], "north"), ([5.5, 4.5, 11.55], [10.5, 9.5, 11.55], "south"),
                       ([4.45, 4.5, 5.5], [4.45, 9.5, 10.5], "west"), ([11.55, 4.5, 5.5], [11.55, 9.5, 10.5], "east")):
        els.append(box(f, t, "#runeglow", (face,), glow=True, uv=[2, 2, 14, 14]))
    els += [box([2.5, 9.5, 2.5], [13.5, 10.5, 13.5], "#gold"), box([1.2, 10.5, 1.2], [14.8, 12, 14.8], "#side"),
            box([0, 12, 0], [16, 13.6, 16], {"*": "#side", "up": "#top"}),
            box([0, 13.62, 0], [16, 13.62, 16], "#glow", ("up",), glow=True, uv=[0, 0, 16, 16])]
    for x, z, w_, d in ((0, 0, 16, 1), (0, 15, 16, 1), (0, 1, 1, 14), (15, 1, 1, 14)):      # золотой бортик
        els.append(box([x, 13.6, z], [x + w_, 14.3, z + d], "#gold"))
    for x in (.2, 13.4):                                          # угловые обелиски
        for z in (.2, 13.4):
            cx, cz = x + 1.2, z + 1.2
            els += [box([x, 13.6, z], [x + 2.4, 15, z + 2.4], "#side"), box([x + .4, 15, z + .4], [x + 2, 20, z + 2], "#col"),
                    box([x + .1, 20, z + .1], [x + 2.3, 20.8, z + 2.3], "#gold")]
            els += prism(cx, cz, .65, 1.6, y=20.8, tex="#c")
    for x, z in ((.9, 8), (15.1, 8), (8, .9), (8, 15.1)):              # свисающие цепи с подвесками
        for i in range(4):
            y = 11.3 - i * 1.3; a, b = (.45, .15) if i % 2 else (.15, .45)
            ox = -.9 if x < 8 and z == 8 else (.9 if x > 8 and z == 8 else 0)
            oz = -.9 if z < 8 and x == 8 else (.9 if z > 8 and x == 8 else 0)
            els.append(box([x + ox - a, y, z + oz - b], [x + ox + a, y + 1.6, z + oz + b], "#gold"))
        els.append(box([x + ox - .7, 5.2, z + oz - .7], [x + ox + .7, 6.6, z + oz + .7], "#c", glow=True, rot=([x + ox, 6, z + oz], "y", 45)))
    # парящий кристалл: двойная пирамида и кольцо осколков
    els += [box([5.9, 19.4, 5.9], [10.1, 22.4, 10.1], "#c", glow=True, rot=([8, 21, 8], "y", 45))]
    for r_, y, h in ((1.6, 22.4, 1.6), (1.0, 24, 1.3), (.45, 25.3, 1.1), (1.6, 18, 1.4), (1.0, 16.9, 1.1), (.45, 16, .9)):
        els.append(box([8 - r_, y, 8 - r_], [8 + r_, y + h, 8 + r_], "#c", glow=True, rot=([8, 21, 8], "y", 45)))
    for i in range(8):
        a = i * math.tau / 8
        x, z = 8 + math.cos(a) * 5.4, 8 + math.sin(a) * 5.4; y = 19.8 + (i % 2) * 2
        els.append(box([x - .5, y, z - .5], [x + .5, y + 1.8, z + .5], "#c", glow=True, rot=([x, y, z], "y", 45)))
    model("sylvaria_altar", tex, els, tex["side"])
    state("sylvaria_altar", ["sylvaria_altar"], spin=False); item("sylvaria_altar")

def portal():
    for suffix, f, t, faces in (("ns", [0, 0, 6], [16, 16, 10], ("north", "south")), ("ew", [6, 0, 0], [10, 16, 16], ("east", "west"))):
        model(f"sylvaria_portal_{suffix}", {"p": T("sylvaria_portal")}, [box(f, t, "#p", faces, glow=True)],
              render="minecraft:translucent")
    w(A / "blockstates/sylvaria_portal.json", {"variants": {"axis=x": {"model": T("sylvaria_portal_ns")},
                                                           "axis=z": {"model": T("sylvaria_portal_ew")}}})
    item("sylvaria_portal", "sylvaria_portal_ns")

def items_and_particles():
    for n in ("sylvaria_cursed_shard", "sylvaria_cursed_book"):
        w(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{n}"}})
    w(A / "particles/sylvaria_haze.json", {"textures": [f"sylvaria:sylvaria_haze_{i}" for i in range(8)]})
    w(A / "particles/sylvaria_mist.json", {"textures": [f"sylvaria:sylvaria_mist_{i}" for i in range(4)]})

if __name__ == "__main__":
    for d in ("models", "blockstates"):
        shutil.rmtree(A / d, ignore_errors=True)
    flowers(); mushrooms(); crystals(); pod(); sapling(); leaves(); ground(); logs(); cubes()
    glowing_cubes(); altar(); portal(); items_and_particles()
