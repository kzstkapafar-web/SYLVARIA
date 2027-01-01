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

# ================================================================ кристаллы и стручок
def disc(cx, y1, cz, r, h, tex, faces=ALL, glow=False):
    """Скруглённый диск из двух перекрещенных брусков и квадрата."""
    a, b = r, r * .62; c = r * .84
    return [box([cx - a, y1, cz - b], [cx + a, y1 + h, cz + b], tex, faces, glow=glow),
            box([cx - b, y1 + .01, cz - a], [cx + b, y1 + h - .01, cz + a], tex, faces, glow=glow),
            box([cx - c, y1 + .02, cz - c], [cx + c, y1 + h - .02, cz + c], tex, faces, glow=glow)]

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
        model(names[-1], {"c": T("sylvaria_glow_crystal"), "rock": T("sylvaria_soil_0")}, els)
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
    for block in ("sylvaria_leaves", "sylvaria_blossom_leaves", "sylvaria_marsh_leaves", "sylvaria_orange_leaves"):
        names = []
        for v in range(3):
            els = [box([0, 0, 0], [16, 16, 16], "#l", cull=True)]
            r = random.Random(30 + v)
            els += cross_planes("#f", -4, 20, -3)
            for axis in ("x", "z"):
                els.append(box([-3, 8, -3], [19, 8, 19], "#f", ("up", "down"),
                               rot=([8, 8, 8], axis, r.choice((22.5, -22.5))), uv=[0, 0, 16, 16], shade=False))
            names.append(block + (f"_{v}" if v else ""))
            fringe = block + "_fringe" if block != "sylvaria_leaves" else "sylvaria_leaf_fringe"
            model(names[-1], {"l": T(block), "f": T(fringe)}, els, T(block), ao=True)
        state(block, names); item(block)

# ---------- бесшовный грунт: общий край + случайная середина и поворот
def cube_variants(block, rotate=True):
    names = []
    for v in range(4):
        names.append(f"{block}_{v}")
        simple_cube(names[-1], {"all": T(names[-1])})
    state(block, names, spin=rotate); item(block, names[0])

def turf(name, top, y2, extra=None):
    """Дёрн: земля снизу и сбоку, поверх окрашиваемые биомом верх и свес."""
    f, t = [0, 0, 0], [16, y2, 16]
    side_uv = [0, 0, 16, y2]
    base = {"from": f, "to": t, "faces": {
        "down": {"texture": "#soil", "cullface": "down"},
        "up": {"texture": "#top", "tintindex": 0, **({"cullface": "up"} if y2 == 16 else {})},
        **{d: {"texture": "#side", "uv": side_uv, "cullface": d} for d in SIDES}}}
    fringe = {"from": f, "to": t, "faces": {
        d: {"texture": "#fringe", "uv": side_uv, "tintindex": 0, "cullface": d} for d in SIDES}}
    els = [base, fringe] + (extra or [])
    model(name, {"soil": T("sylvaria_soil_0"), "top": T(top), "side": T("sylvaria_grass_side"),
                 "fringe": T("sylvaria_grass_overlay")}, els, T("sylvaria_soil_0"), ao=True)

def ground():
    for block in ("sylvaria_soil", "sylvaria_ash", "sylvaria_mire", "sylvaria_moonstone", "sylvaria_mossy_moonstone"):
        cube_variants(block)
    grass, slab = [], []
    for v in range(4):
        grass.append(f"sylvaria_grass_block_{v}"); turf(grass[-1], f"sylvaria_grass_top_{v}", 16)
        slab.append(f"sylvaria_grass_slab_{v}"); turf(slab[-1], f"sylvaria_grass_top_{v}", 8)
        turf(f"sylvaria_grass_slab_top_{v}", f"sylvaria_grass_top_{v}", 16)
    state("sylvaria_grass_block", grass); item("sylvaria_grass_block", grass[0])
    variants = {}
    for kind, names in (("bottom", slab), ("top", [f"sylvaria_grass_slab_top_{v}" for v in range(4)]),
                        ("double", grass)):
        entries = [{"model": T(n), **({"y": y} if y else {})} for n in names for y in (0, 90, 180, 270)]
        for water in ("false", "true"):
            variants[f"type={kind},waterlogged={water}"] = entries
    w(A / "blockstates/sylvaria_grass_slab.json", {"variants": variants}); item("sylvaria_grass_slab", slab[0])

def stonework():
    tex = T("sylvaria_moonstone_0")
    three = {"bottom": tex, "top": tex, "side": tex}
    simple_cube("sylvaria_moonstone_slab", three, "minecraft:block/slab")
    simple_cube("sylvaria_moonstone_slab_top", three, "minecraft:block/slab_top")
    w(A / "blockstates/sylvaria_moonstone_slab.json", {"variants": {
        f"type={k},waterlogged={wl}": {"model": T(m)} for wl in ("false", "true") for k, m in
        (("bottom", "sylvaria_moonstone_slab"), ("top", "sylvaria_moonstone_slab_top"), ("double", "sylvaria_moonstone_0"))}})
    item("sylvaria_moonstone_slab")
    for suffix in ("stairs", "inner_stairs", "outer_stairs"):
        simple_cube(f"sylvaria_moonstone_{suffix}", three, f"minecraft:block/{suffix}")
    variants = {}
    base_y = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, fy in base_y.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = fy
                if shape.endswith("left") and half == "bottom": y += 270
                if shape.endswith("right") and half == "top": y += 90
                kind = "stairs" if shape == "straight" else shape.split("_")[0] + "_stairs"
                e = {"model": T(f"sylvaria_moonstone_{kind}")}
                if half == "top": e["x"] = 180
                if y % 360: e["y"] = y % 360
                if "x" in e or "y" in e: e["uvlock"] = True
                for wl in ("false", "true"):
                    variants[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = e
    w(A / "blockstates/sylvaria_moonstone_stairs.json", {"variants": variants}); item("sylvaria_moonstone_stairs")
    for suffix, parent in (("post", "template_wall_post"), ("side", "template_wall_side"),
                           ("side_tall", "template_wall_side_tall"), ("inventory", "wall_inventory")):
        simple_cube(f"sylvaria_moonstone_wall_{suffix}", {"wall": tex}, f"minecraft:block/{parent}")
    parts = [{"when": {"up": "true"}, "apply": {"model": T("sylvaria_moonstone_wall_post")}}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for value, m in (("low", "side"), ("tall", "side_tall")):
            parts.append({"when": {d: value}, "apply": {"model": T(f"sylvaria_moonstone_wall_{m}"), "uvlock": True, **({"y": y} if y else {})}})
    w(A / "blockstates/sylvaria_moonstone_wall.json", {"multipart": parts})
    item("sylvaria_moonstone_wall", "sylvaria_moonstone_wall_inventory")

def branches():
    for name, log in (("sylvaria_branch", "sylvaria_log"), ("sylvaria_moon_branch", "sylvaria_moon_log"),
                      ("sylvaria_withered_branch", "sylvaria_withered_log"),
                      ("sylvaria_orange_branch", "sylvaria_orange_log")):
        tex = {"b": T(log)}
        model(name + "_core", tex, [box([5, 5, 5], [11, 11, 11], "#b")], ao=True)
        model(name + "_arm", tex, [box([5.3, 5.3, 0], [10.7, 10.7, 5], "#b", ("north", "east", "west", "up", "down"))], ao=True)
        model(name + "_inventory", tex, [box([5, 0, 5], [11, 16, 11], "#b"), box([5.3, 8, 0], [10.7, 12, 5], "#b"),
                                         box([11, 3, 5.3], [16, 7, 10.7], "#b")])
        parts = [{"apply": {"model": T(name + "_core")}}]
        for d, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                       ("up", {"x": 270}), ("down", {"x": 90})):
            parts.append({"when": {d: "true"}, "apply": {"model": T(name + "_arm"), **rot}})
        w(A / f"blockstates/{name}.json", {"multipart": parts}); item(name, name + "_inventory")

# ---------- травы и покров
def crossed(name, tex, tint=False):
    els = cross_planes("#p", 0, 16, 0.8)
    if tint:
        for e in els:
            for face in e["faces"].values(): face["tintindex"] = 0
    model(name, {"p": T(tex)}, els)

def flat_item(block, tex): w(A / f"models/item/{block}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T(tex)}})

def plants():
    for name, tint in (("sylvaria_short_grass", True), ("sylvaria_fern", True)):
        crossed(name, name, tint); state(name, [name]); flat_item(name, name)
    for name in ("sylvaria_reeds", "sylvaria_tall_bloom"):
        for half in ("bottom", "top"): crossed(f"{name}_{half}", f"{name}_{half}")
        w(A / f"blockstates/{name}.json", {"variants": {"half=lower": {"model": T(name + "_bottom")},
                                                        "half=upper": {"model": T(name + "_top")}}})
        flat_item(name, name + "_top")
    crossed("sylvaria_willow_strand", "sylvaria_willow_strand"); crossed("sylvaria_willow_strand_tip", "sylvaria_willow_strand_tip")
    w(A / "blockstates/sylvaria_willow_strand.json", {"variants": {"tip=false": {"model": T("sylvaria_willow_strand")},
                                                                  "tip=true": {"model": T("sylvaria_willow_strand_tip")}}})
    flat_item("sylvaria_willow_strand", "sylvaria_willow_strand_tip")
    for name, tint in (("sylvaria_moss_carpet", True), ("sylvaria_petal_carpet", False), ("sylvaria_leaf_litter", False)):
        face = {"texture": "#c", "uv": [0, 0, 16, 16], **({"tintindex": 0} if tint else {})}
        el = {"from": [0, 0, 0], "to": [16, 1 if tint else 0.25, 16], "faces": {"up": dict(face), "down": dict(face, cullface="down")}}
        if tint:
            for d in SIDES: el["faces"][d] = dict(face, uv=[0, 15, 16, 16], cullface=d)
        model(name, {"c": T(name)}, [el], ao=True); state(name, [name]); item(name)
    model("sylvaria_lily", {"p": T("sylvaria_lily"), "f": T("sylvaria_petal_star"), "c": T("sylvaria_core_star")},
          [box([0, .25, 0], [16, .25, 16], "#p", ("up", "down"), uv=[0, 0, 16, 16])]
          + [petal(9, 1.0, 9, d, 4.5, 2.6, "#f", 22.5) for d in DIRS]
          + [petal(9, .8, 9, d, 4, 2.4, "#f", diagonal=True) for d in DIRS]
          + [box([8.2, .8, 8.2], [9.8, 2.2, 9.8], "#c", glow=True)])
    state("sylvaria_lily", ["sylvaria_lily"]); flat_item("sylvaria_lily", "sylvaria_lily")
    names = []
    for v in range(3):
        r = random.Random(60 + v); els = []
        for _ in range(4 + v):
            x, z, sx, sz = r.uniform(3, 13), r.uniform(3, 13), r.uniform(.9, 2.4), r.uniform(.9, 2.4)
            h = r.uniform(.8, 2.4)
            els.append(box([x - sx, 0, z - sz], [x + sx, h, z + sz], "#s", rot=([x, 0, z], "y", r.choice((0, 22.5, 45, -22.5)))))
            els.append(box([x - sx * .6, h, z - sz * .6], [x + sx * .6, h + .5, z + sz * .6], "#s", rot=([x, 0, z], "y", 45)))
        names.append("sylvaria_pebbles" + (f"_{v}" if v else ""))
        model(names[-1], {"s": T("sylvaria_moonstone_1")}, els, ao=True)
    state("sylvaria_pebbles", names); item("sylvaria_pebbles")

def spikes():
    for block in ("sylvaria_crystal_spike", "sylvaria_violet_spike"):
        tex = {"c": T(block)}
        def part(x1, y1, z1, x2, y2, z2, angle=0):
            return box([x1, y1, z1], [x2, y2, z2], "#c", glow=True, rot=([8, 8, 8], "y", angle) if angle else None)
        # гранёные сечения: брус и такой же, повёрнутый на 45 градусов
        def shaft(half, y1, y2): return [part(8 - half, y1, 8 - half, 8 + half, y2, 8 + half),
                                         part(8 - half * .82, y1 + .01, 8 - half * .82, 8 + half * .82, y2 - .01, 8 + half * .82, 45)]
        models = {0: shaft(2.8, 0, 7) + shaft(2.0, 7, 10.5) + shaft(1.2, 10.5, 13.5) + shaft(.5, 13.5, 16)
                     + prism(4, 11, .8, 4, "z", 22.5) + prism(12, 5, .7, 3, "z", -22.5),
                  1: shaft(4.3, 0, 8) + shaft(3.5, 8, 16),
                  2: shaft(6.0, 0, 8) + shaft(5.2, 8, 16) + prism(2.5, 3, 1.1, 8, "x", -22.5) + prism(13.5, 13, 1.0, 6, "x", 22.5)}
        for size, els in models.items(): model(f"{block}_{size}", tex, els)
        w(A / f"blockstates/{block}.json", {"variants": {f"size={k}": {"model": T(f"{block}_{k}")} for k in range(3)}})
        item(block, f"{block}_0")

def logs():
    for name, side, end in (("sylvaria_wood", "sylvaria_log", "sylvaria_log"),
                            ("sylvaria_moon_log", "sylvaria_moon_log", "sylvaria_moon_log_top"),
                            ("sylvaria_withered_log", "sylvaria_withered_log", "sylvaria_withered_log_top"),
                            ("sylvaria_log", "sylvaria_log", "sylvaria_log_top"),
                            ("sylvaria_stripped_log", "sylvaria_stripped_log", "sylvaria_stripped_log_top"),
                            ("sylvaria_temple_pillar", "sylvaria_temple_pillar", "sylvaria_temple_pillar_top")):
        tex = {"side": T(side), "end": T(end)}
        simple_cube(name, tex, "minecraft:block/cube_column")
        simple_cube(name + "_horizontal", tex, "minecraft:block/cube_column_horizontal")
        w(A / f"blockstates/{name}.json", {"variants": {
            "axis=y": {"model": T(name)},
            "axis=z": {"model": T(name + "_horizontal"), "x": 90},
            "axis=x": {"model": T(name + "_horizontal"), "x": 90, "y": 90}}})
        item(name)

def cubes():
    for name in ("sylvaria_planks", "sylvaria_crystal_block", "sylvaria_temple_stone_cracked"):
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
    for n, count in (("petal", 4), ("leaf", 4), ("glint", 1), ("ash", 1), ("wisp", 1), ("fairy", 4), ("fairy_dust", 1), ("demon_ember", 4), ("demon_ash", 4), ("demon_rune", 4), ("demon_spike", 1)):
        w(A / f"particles/sylvaria_{n}.json", {"textures": [f"sylvaria:sylvaria_{n}_{i}" for i in range(count)]})
    for n in ("sylvaria_cursed_shard", "sylvaria_cursed_book"):
        w(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{n}"}})
    w(A / "particles/sylvaria_haze.json", {"textures": [f"sylvaria:sylvaria_haze_{i}" for i in range(8)]})
    w(A / "particles/sylvaria_mist.json", {"textures": [f"sylvaria:sylvaria_mist_{i}" for i in range(4)]})


# ================================================================ апельсиновое дерево
def vanilla_child(name, parent, textures, render=None):
    m = {"parent": f"minecraft:block/{parent}", "textures": textures}
    if render: m["render_type"] = render
    w(A / f"models/block/{name}.json", m)

def state_file(block, variants): w(A / f"blockstates/{block}.json", {"variants": variants})

def rot(model_name, y=0, x=0, lock=False):
    e = {"model": T(model_name)}
    if x % 360: e["x"] = x % 360
    if y % 360: e["y"] = y % 360
    if lock: e["uvlock"] = True
    return e

def orange():
    O = "sylvaria_orange"
    for name, side, end in ((f"{O}_log", f"{O}_log", f"{O}_log_top"), (f"{O}_wood", f"{O}_log", f"{O}_log"),
                            ("sylvaria_stripped_orange_log", "sylvaria_stripped_orange_log", "sylvaria_stripped_orange_log_top"),
                            ("sylvaria_stripped_orange_wood", "sylvaria_stripped_orange_log", "sylvaria_stripped_orange_log")):
        tex = {"side": T(side), "end": T(end)}
        vanilla_child(name, "cube_column", tex); vanilla_child(name + "_horizontal", "cube_column_horizontal", tex)
        state_file(name, {"axis=y": rot(name), "axis=z": rot(name + "_horizontal", x=90),
                          "axis=x": rot(name + "_horizontal", x=90, y=90)})
        item(name)
    planks = T(f"{O}_planks"); three = {"bottom": planks, "top": planks, "side": planks}
    vanilla_child(f"{O}_planks", "cube_all", {"all": planks}); state_file(f"{O}_planks", {"": rot(f"{O}_planks")}); item(f"{O}_planks")
    vanilla_child(f"{O}_slab", "slab", three); vanilla_child(f"{O}_slab_top", "slab_top", three)
    state_file(f"{O}_slab", {f"type={k},waterlogged={wl}": rot(m) for wl in ("false", "true") for k, m in
               (("bottom", f"{O}_slab"), ("top", f"{O}_slab_top"), ("double", f"{O}_planks"))}); item(f"{O}_slab")
    for suffix in ("stairs", "inner_stairs", "outer_stairs"):
        vanilla_child(f"{O}_{suffix}", suffix, three)
    variants = {}
    for facing, fy in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = fy
                if shape.endswith("left") and half == "bottom": y += 270
                if shape.endswith("right") and half == "top": y += 90
                kind = "stairs" if shape == "straight" else shape.split("_")[0] + "_stairs"
                x = 180 if half == "top" else 0
                for wl in ("false", "true"):
                    variants[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = rot(f"{O}_{kind}", y, x, bool(x or y % 360))
    state_file(f"{O}_stairs", variants); item(f"{O}_stairs")

    for suffix, parent in (("post", "fence_post"), ("side", "fence_side"), ("inventory", "fence_inventory")):
        vanilla_child(f"{O}_fence_{suffix}", parent, {"texture": planks})
    parts = [{"apply": rot(f"{O}_fence_post")}]
    parts += [{"when": {d: "true"}, "apply": rot(f"{O}_fence_side", y, lock=True)}
              for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]
    w(A / f"blockstates/{O}_fence.json", {"multipart": parts}); item(f"{O}_fence", f"{O}_fence_inventory")

    for suffix, parent in (("", "template_fence_gate"), ("_open", "template_fence_gate_open"),
                           ("_wall", "template_fence_gate_wall"), ("_wall_open", "template_fence_gate_wall_open")):
        vanilla_child(f"{O}_fence_gate{suffix}", parent, {"texture": planks})
    state_file(f"{O}_fence_gate", {
        f"facing={f},in_wall={iw},open={op}": rot(f"{O}_fence_gate{'_wall' if iw == 'true' else ''}{'_open' if op == 'true' else ''}", y, lock=True)
        for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))
        for iw in ("false", "true") for op in ("false", "true")}); item(f"{O}_fence_gate")

    door_tex = {"bottom": T(f"{O}_door_bottom"), "top": T(f"{O}_door_top")}
    variants = {}
    for half, mh in (("lower", "bottom"), ("upper", "top")):
        for hinge in ("left", "right"):
            for opened in ("false", "true"):
                name = f"{O}_door_{mh}_{hinge}" + ("_open" if opened == "true" else "")
                vanilla_child(name, f"door_{mh}_{hinge}" + ("_open" if opened == "true" else ""), door_tex, "minecraft:cutout")
                for facing, fy in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                    y = fy + (0 if opened == "false" else 90 if hinge == "left" else 270)
                    variants[f"facing={facing},half={half},hinge={hinge},open={opened}"] = rot(name, y)
    state_file(f"{O}_door", variants)
    w(A / f"models/item/{O}_door.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{O}_door"}})

    for kind in ("bottom", "top", "open"):
        vanilla_child(f"{O}_trapdoor_{kind}", f"template_orientable_trapdoor_{kind}", {"texture": T(f"{O}_trapdoor")}, "minecraft:cutout")
    variants = {}
    for facing, fy in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for half in ("bottom", "top"):
            for opened in ("false", "true"):
                e = rot(f"{O}_trapdoor_" + ("open" if opened == "true" else half),
                        fy + (180 if opened == "true" and half == "top" else 0), 180 if opened == "true" and half == "top" else 0)
                variants[f"facing={facing},half={half},open={opened}"] = e
    state_file(f"{O}_trapdoor", variants); item(f"{O}_trapdoor", f"{O}_trapdoor_bottom")

    for suffix, parent in (("", "button"), ("_pressed", "button_pressed"), ("_inventory", "button_inventory")):
        vanilla_child(f"{O}_button{suffix}", parent, {"texture": planks})
    variants = {}
    for face, x, ys in (("floor", 0, (0, 90, 180, 270)), ("wall", 90, (0, 90, 180, 270)), ("ceiling", 180, (180, 270, 0, 90))):
        for facing, y in zip(("north", "east", "south", "west"), ys):
            for powered in ("false", "true"):
                variants[f"face={face},facing={facing},powered={powered}"] = rot(
                    f"{O}_button" + ("_pressed" if powered == "true" else ""), y, x, face == "wall")
    state_file(f"{O}_button", variants); item(f"{O}_button", f"{O}_button_inventory")

    for suffix, parent in (("", "pressure_plate_up"), ("_down", "pressure_plate_down")):
        vanilla_child(f"{O}_pressure_plate{suffix}", parent, {"texture": planks})
    state_file(f"{O}_pressure_plate", {"powered=false": rot(f"{O}_pressure_plate"), "powered=true": rot(f"{O}_pressure_plate_down")})
    item(f"{O}_pressure_plate")

    for block in (f"{O}_sign", f"{O}_wall_sign"):
        w(A / f"models/block/{block}.json", {"textures": {"particle": planks}}); state_file(block, {"": rot(block)})
    w(A / f"models/item/{O}_sign.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{O}_sign"}})
    orange_leaves()
    for n in ("orange", "orange_juice", "royal_orange"):
        w(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"sylvaria:item/{n}"}})

    els = stem(8, 8, 0, 8.5, 7.7, 9.5, 1.5, "#bark", 5) + disc(8, 0, 8, 1.7, .9, "#bark")
    for x, y, z, ln in ((8, 6, 8, 5), (8.3, 9, 7.8, 5.5), (8.5, 11, 7.7, 4)):
        for i, d in enumerate(DIRS):
            els.append(petal(x, y + i * .2, z, d, ln, ln * .75, "#leaf", 22.5 if y > 7 else 0, glow=False))
            els.append(petal(x, y - .7, z, d, ln * .8, ln * .6, "#leaf", diagonal=True, glow=False))
    els += disc(11, 6, 9.5, 1.5, 2.6, "#peel", glow=True) + disc(5.2, 8, 6, 1.1, 1.9, "#peel", glow=True)
    model(f"{O}_sapling", {"bark": T(f"{O}_log"), "leaf": T(f"{O}_sapling_leaf"), "peel": T("sylvaria_orange_peel")}, els,
          T(f"{O}_sapling_leaf"))
    state(f"{O}_sapling", [f"{O}_sapling"]); item(f"{O}_sapling")

def orange_leaves():
    """Три состояния листвы: обычная, в цвету и с апельсинами (плоды нарисованы прямо на листве)."""
    block = "sylvaria_orange_leaves"
    plain = [block, block + "_1", block + "_2"]
    variants = {"fruit=0": [{"model": T(n), **({"y": y} if y else {})} for n in plain for y in (0, 90, 180, 270)]}
    for fruit, kind in ((1, "blossom"), (2, "ripe")):
        names = []
        for v in range(3):
            base = json.loads((A / f"models/block/{plain[v]}.json").read_text())
            over = box([-.12, -.12, -.12], [16.12, 16.12, 16.12], "#fruit", uv=[0, 0, 16, 16],
                       glow=kind == "ripe")
            base["elements"].append(over)
            base["textures"]["fruit"] = T(f"{block}_{kind}_{v}")
            names.append(f"{block}_{kind}_{v}")
            w(A / f"models/block/{names[-1]}.json", base)
        variants[f"fruit={fruit}"] = [{"model": T(n), **({"y": y} if y else {})} for n in names for y in (0, 90, 180, 270)]
    state_file(block, variants)

if __name__ == "__main__":
    for d in ("models", "blockstates"):
        shutil.rmtree(A / d, ignore_errors=True)
    flowers(); crystals(); pod(); sapling(); leaves(); ground(); stonework(); branches(); plants(); spikes(); logs(); cubes()
    glowing_cubes(); altar(); portal(); items_and_particles(); orange()
    import gear; gear.models()
    import prison; prison.models()
