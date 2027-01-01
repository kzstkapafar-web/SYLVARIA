#!/usr/bin/env python3
"""Темница демона-миньона: текстуры, модели, измерение и данные. Подключается из остальных генераторов."""
import json, math, random, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, str(Path(__file__).resolve().parent))
from textures import ramp, noise, paint, over, save, lit, stones, BRICK, mask_of, carve, X, Y, S

REPO = Path(__file__).resolve().parents[1]
A = REPO / "src/main/resources/assets/sylvaria"
D = REPO / "src/main/resources/data/sylvaria"

SLATE = ramp('08090d', '12141b', '1e212b', '2d313e', '414655', '5a6072', '7d8497')
RUST = ramp('140a07', '2b160d', '4a2815', '6e4023', '8d5c35', '6a6f7c')
IRON = ramp('08080a', '17181d', '292b33', '41444f', '60646f', '8a8f9b')
BLUE = ramp('030a2a', '0a2a6e', '1257b8', '1f8ef0', '5fc8ff', 'c9f2ff', 'ffffff')
FADED = ramp('140609', '2a0c10', '471417', '652023', '7e3030', '96504a')
BONEW = ramp('3a342c', '6b6253', '9c9280', 'c4bba8', 'e2dccb')

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def recolor(img, src_levels, pal, tone=0.0):
    lum = img[..., :3].astype(float).mean(2)
    t = (lum - lum.min()) / max(1.0, lum.max() - lum.min()) * src_levels + tone
    return paint(pal, t)

def weathered(seed, cracked=False, fungus=False):
    """Очень старая кладка: сколы, потёки, ржавые пятна."""
    img, h, stone = stones(seed, BRICK, cracked=cracked, base=4.4)
    img = recolor(img, 9.5, SLATE, 0.6)
    drip = (noise(seed + 30, 16, 3) > .66) & (noise(seed + 31, 4) > .45)
    img[drip] = (img[drip] * np.array([.72, .74, .8, 1])).astype(np.uint8)
    stain = (noise(seed + 32, 5) > .72) & (noise(seed + 33, 16) > .4)
    img = over(img, paint(RUST, lit(noise(seed + 34, 16) * 3, 1.8, 1.0, .6)), stain & stone)
    if fungus:
        m = noise(seed + 35, 4) * .6 + noise(seed + 36, 16) * .4 > .63
        img = over(img, paint(BLUE, 1.5 + noise(seed + 37, 32) * 3), m)
    return img

def tiles():
    img, h, _ = stones(131, [(0, 0, 16, 16), (16, 0, 16, 16), (0, 16, 16, 16), (16, 16, 16, 16)], cracked=True, base=4.0)
    img = recolor(img, 8.5, SLATE, .4)
    worn = noise(132, 4) > .6
    img[worn] = (img[worn] * np.array([1.12, 1.12, 1.14, 1])).clip(0, 255).astype(np.uint8)
    return img

def pillar_side():
    x = X % 16
    h = np.where((x < 2) | (x > 13), -2.0, np.sin((x - 2) / 12 * math.pi) * 2.5) + noise(140, 16) * 1.8
    h = np.where((Y % 16) < 2, -3.0, h)
    img = paint(SLATE, lit(h, 4.6, 1.2, .9, (noise(141, 32) - .5) * 1.8 + (noise(142, 4) - .5) * 2))
    img = over(img, paint(RUST, 2 + noise(143, 16) * 2), (noise(144, 4) > .76) & (noise(145, 32, 6) > .4))
    glyph = mask_of(lambda d: (d.line([(16, 4), (16, 27)], 255, 2), d.line([(10, 9), (16, 4), (22, 9)], 255),
                               d.line([(10, 17), (22, 23)], 255), d.line([(22, 17), (10, 23)], 255), d.ellipse([13, 11, 19, 17], outline=255)))
    return carve(img, h, glyph, BLUE, 12)

def pillar_top():
    d = np.maximum(abs(X - 15.5), abs(Y - 15.5))
    h = np.interp(d, [0, 4, 5, 10, 11, 13, 14, 15.5], [2, 2, 5, 5, 1, 1, 6, 5]) + noise(146, 16) * 1.6
    return paint(SLATE, lit(h, 4.0, 1.0, .8))

def rune_block(faded=False):
    img = weathered(150)
    def draw(dr):
        dr.ellipse([5, 5, 26, 26], outline=255); dr.line([(16, 2), (16, 29)], 255); dr.line([(7, 16), (25, 16)], 255)
        dr.polygon([(16, 9), (23, 22), (9, 22)], outline=255); dr.rectangle([15, 17, 17, 19], fill=255)
    if faded:           # память о проклятом храме: выцветшая красная печать
        m = mask_of(draw) & (noise(151, 16) > .3)
        return over(img, paint(FADED, 3 + noise(152, 32) * 3), m), None
    return carve(img, noise(153, 8), mask_of(draw), BLUE, 12)

def bars():
    img = np.zeros((32, 32, 4), np.uint8)
    for x0 in (3, 13, 23):
        for x in range(4):
            col = IRON[(9, 7, 4, 2)[x]]
            img[:, x0 + x] = (*col, 255)
    for y0 in (3, 25):
        for y in range(3): img[y0 + y, :] = (*IRON[(8, 5, 2)[y]], 255)
    rust = (noise(160, 8) > .62) & (img[..., 3] > 0)
    img[rust] = paint(RUST, 2 + noise(161, 16) * 3)[rust]
    return img

def iron(seed=170):
    img = paint(IRON, lit(noise(seed, 16) * 2.5, 5.5, 1.3, .7, (noise(seed + 1, 32) - .5) * 2))
    return over(img, paint(RUST, 2 + noise(seed + 2, 16) * 3), noise(seed + 3, 6) > .66)

def blue_flame(frames=12):
    out = []
    for f in range(frames):
        ph = f * math.tau / frames
        u = (X - 15.5) / 13; v = (31 - Y) / 31
        wob = (np.sin(Y * .45 + ph) * .16 + np.sin(Y * .9 - ph * 2) * .09) * v
        width = (1 - v) ** .8 * (1 + .25 * np.sin(Y * .7 - ph * 3))
        body = 1 - np.abs(u + wob) / np.maximum(width, .05)
        heat = body * (1.25 - v) + (noise(180 + f, 8) - .5) * .35
        alpha = np.where(heat > .1, 255, 0).astype(np.uint8)
        out.append(paint(BLUE, 2 + heat * 9, alpha))
    return out

def seal(active):
    img = weathered(190)
    d = np.hypot(X - 15.5, Y - 15.5)
    img = over(img, paint(IRON, lit(np.where(d < 11, 5 - d * .1, 0), 5, 1.4, .8)), (d < 12) & (d > 8))
    core = d <= 8
    pal = BLUE if active else SLATE
    img = over(img, paint(pal, (9.5 - d * .6) if active else 1.6 + noise(191, 16) * 2), core)
    sign = mask_of(lambda dr: (dr.line([(16, 9), (16, 22)], 255, 2), dr.line([(11, 13), (20, 18)], 255, 2), dr.line([(20, 13), (11, 18)], 255, 2)))
    return over(img, paint(pal, np.full((32, 32), 11.0 if active else 6.0)), sign & core)

def gate():
    img, _ = rune_block(True)
    for x in (2, 3, 28, 29): img[:, x] = (*IRON[5 if x % 2 else 8], 255)
    for y in (4, 5, 26, 27): img[y, :] = (*IRON[4 if y % 2 else 7], 255)
    return over(img, paint(BLUE, np.full((32, 32), 7.0)), (np.hypot(X - 15.5, Y - 15.5) < 2.5))

def textures():
    b = "block/"
    save(weathered(101), b + "sylvaria_prison_bricks.png")
    save(weathered(111, cracked=True), b + "sylvaria_prison_bricks_cracked.png")
    save(weathered(121, fungus=True), b + "sylvaria_prison_bricks_mossy.png")
    save(tiles(), b + "sylvaria_prison_tiles.png")
    side, glow = pillar_side(); save(side, b + "sylvaria_prison_pillar.png"); save(glow, b + "sylvaria_prison_pillar_glow.png", 4)
    save(pillar_top(), b + "sylvaria_prison_pillar_top.png")
    base, glow = rune_block(); save(base, b + "sylvaria_prison_rune.png"); save(glow, b + "sylvaria_prison_rune_glow.png", 4)
    save(bars(), b + "sylvaria_prison_bars.png"); save(iron(), b + "sylvaria_prison_iron.png")
    save(blue_flame(), b + "sylvaria_prison_flame.png", 2)
    save(seal(False), b + "sylvaria_prison_seal.png"); save(seal(True), b + "sylvaria_prison_seal_active.png")
    save(gate(), b + "sylvaria_prison_gate.png")

# ---------------------------------------------------------------- модели
ALL = ("north", "south", "east", "west", "up", "down")
def T(n): return f"sylvaria:block/sylvaria_prison_{n}"
GLOW = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}

def box(f, t, tex, faces=ALL, glow=False, rot=None, uv=None):
    el = {"from": f, "to": t, "faces": {d: ({"texture": tex, "uv": uv} if uv else {"texture": tex}) for d in faces}}
    if rot: el["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    if glow: el["shade"] = False; el["forge_data"] = GLOW
    return el

def model(name, textures, elements, particle="#a"):
    textures = {**textures}; textures["particle"] = textures.get("a") or next(iter(textures.values()))
    w(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                                        "textures": textures, "elements": elements})

def simple(name, mdl=None):
    w(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"sylvaria:block/{mdl or name}"}}})

def item(name, mdl=None): w(A / f"models/item/{name}.json", {"parent": f"sylvaria:block/{mdl or name}"})

def cube(name, tex):
    w(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}); simple(name); item(name)

def models():
    P = "sylvaria_prison_"
    for n in ("bricks_cracked", "bricks_mossy", "tiles", "gate"): cube(P + n, T(n))
    cube(P + "bricks", T("bricks"))
    # колонна и рунный блок со светящимся слоем
    def overlay(tex, sides):
        el = box([-.02, -.02, -.02], [16.02, 16.02, 16.02], tex, sides, glow=True, uv=[0, 0, 16, 16]); return el
    full = box([0, 0, 0], [16, 16, 16], "#a")
    for d, f in full["faces"].items(): f["cullface"] = d
    column = json.loads(json.dumps(full))
    column["faces"]["up"]["texture"] = column["faces"]["down"]["texture"] = "#end"
    model(P + "pillar", {"a": T("pillar"), "end": T("pillar_top"), "g": T("pillar_glow")}, [column, overlay("#g", ("north", "south", "east", "west"))])
    w(A / f"blockstates/{P}pillar.json", {"variants": {"axis=y": {"model": f"sylvaria:block/{P}pillar"},
        "axis=x": {"model": f"sylvaria:block/{P}pillar", "x": 90, "y": 90}, "axis=z": {"model": f"sylvaria:block/{P}pillar", "x": 90}}})
    item(P + "pillar")
    model(P + "rune", {"a": T("rune"), "g": T("rune_glow")}, [full, overlay("#g", ALL)]); simple(P + "rune"); item(P + "rune")
    # лестницы и плиты
    brick = T("bricks"); three = {"bottom": brick, "top": brick, "side": brick}
    for suffix, parent in (("slab", "slab"), ("slab_top", "slab_top"), ("stairs", "stairs"), ("inner_stairs", "inner_stairs"), ("outer_stairs", "outer_stairs")):
        w(A / f"models/block/{P}brick_{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": three})
    w(A / f"blockstates/{P}brick_slab.json", {"variants": {f"type={k},waterlogged={wl}": {"model": f"sylvaria:block/{m}"}
        for wl in ("false", "true") for k, m in (("bottom", P + "brick_slab"), ("top", P + "brick_slab_top"), ("double", P + "bricks"))}})
    variants = {}
    for facing, fy in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = fy + (270 if shape.endswith("left") and half == "bottom" else 0) + (90 if shape.endswith("right") and half == "top" else 0)
                kind = "stairs" if shape == "straight" else shape.split("_")[0] + "_stairs"
                e = {"model": f"sylvaria:block/{P}brick_{kind}"}
                if half == "top": e["x"] = 180
                if y % 360: e["y"] = y % 360
                if len(e) > 1: e["uvlock"] = True
                for wl in ("false", "true"): variants[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = e
    w(A / f"blockstates/{P}brick_stairs.json", {"variants": variants})
    item(P + "brick_slab"); item(P + "brick_stairs")
    # решётка
    tex = {"a": T("bars")}
    model(P + "bars_post", tex, [box([7, 0, 7], [9, 16, 9], "#a")])
    model(P + "bars_side", tex, [box([8, 0, 0], [8, 16, 8], "#a", ("east", "west"), uv=[0, 0, 8, 16])])
    parts = [{"apply": {"model": f"sylvaria:block/{P}bars_post"}}]
    parts += [{"when": {d: "true"}, "apply": {"model": f"sylvaria:block/{P}bars_side", **({"y": y} if y else {})}}
              for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]
    w(A / f"blockstates/{P}bars.json", {"multipart": parts})
    w(A / f"models/item/{P}bars.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T("bars")}})
    # массивная цепь: звенья чередуются в двух плоскостях
    tex = {"a": T("iron")}
    def link(y0, y1, flat):
        if flat: return [box([3, y0, 6.5], [5.6, y1, 9.5], "#a"), box([10.4, y0, 6.5], [13, y1, 9.5], "#a"),
                         box([5.6, y0, 6.5], [10.4, y0 + 2.4, 9.5], "#a"), box([5.6, y1 - 2.4, 6.5], [10.4, y1, 9.5], "#a")]
        return [box([6.5, y0, 3], [9.5, y1, 5.6], "#a"), box([6.5, y0, 10.4], [9.5, y1, 13], "#a"),
                box([6.5, y0, 5.6], [9.5, y0 + 2.4, 10.4], "#a"), box([6.5, y1 - 2.4, 5.6], [9.5, y1, 10.4], "#a")]
    model(P + "chain", tex, link(-1.2, 9.2, True) + link(6.8, 17.2, False))
    w(A / f"blockstates/{P}chain.json", {"variants": {f"axis={a},waterlogged={wl}": {"model": f"sylvaria:block/{P}chain",
        **({"x": 90} if a == "z" else {"x": 90, "y": 90} if a == "x" else {})} for a in "xyz" for wl in ("false", "true")}})
    item(P + "chain")
    # кандалы: толстое кольцо с шипами
    els = [box([1, 2, 5], [4, 14, 11], "#a"), box([12, 2, 5], [15, 14, 11], "#a"), box([4, 1, 5], [12, 4, 11], "#a"), box([4, 12, 5], [12, 15, 11], "#a"),
           box([6, 6, 6], [10, 10, 10], "#g", glow=True, rot=([8, 8, 8], "z", 45))]
    for x, y in ((0, 0), (14, 0), (0, 14), (14, 14)): els.append(box([x, y, 6], [x + 2, y + 2, 10], "#a"))
    model(P + "shackle", {"a": T("iron"), "g": T("rune_glow")}, els); simple(P + "shackle"); item(P + "shackle")
    # жаровня с синим огнём
    els = [box([3, 0, 3], [13, 2, 13], "#a"), box([6, 2, 6], [10, 8, 10], "#a"), box([2, 8, 2], [14, 10, 14], "#a"),
           box([2, 10, 2], [14, 13, 4], "#a"), box([2, 10, 12], [14, 13, 14], "#a"), box([2, 10, 4], [4, 13, 12], "#a"), box([12, 10, 4], [14, 13, 12], "#a")]
    for angle in (45, -45):
        els.append(box([1, 10, 8], [15, 26, 8], "#f", ("north", "south"), glow=True, rot=([8, 10, 8], "y", angle), uv=[0, 0, 16, 16]))
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): els.append(box([x, 13, z], [x + 2, 17, z + 2], "#a"))
    model(P + "brazier", {"a": T("iron"), "f": T("flame")}, els); simple(P + "brazier"); item(P + "brazier")
    # печать
    for n in ("seal", "seal_active"):
        w(A / f"models/block/{P}{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}})
    w(A / f"blockstates/{P}seal.json", {"variants": {"active=false": {"model": f"sylvaria:block/{P}seal"},
                                                  "active=true": {"model": f"sylvaria:block/{P}seal_active"}}})
    item(P + "seal")

# ---------------------------------------------------------------- измерение и строки
NAMES = {"bricks": ("Ancient Prison Bricks", "Кирпичи древней темницы"), "bricks_cracked": ("Cracked Prison Bricks", "Треснувшие кирпичи темницы"),
         "bricks_mossy": ("Overgrown Prison Bricks", "Заросшие кирпичи темницы"), "tiles": ("Prison Flagstones", "Плиты пола темницы"),
         "pillar": ("Binding Pillar", "Колонна оков"), "rune": ("Binding Rune", "Руна оков"), "brick_stairs": ("Prison Brick Stairs", "Ступени темницы"),
         "brick_slab": ("Prison Brick Slab", "Плита темницы"), "bars": ("Rusted Bars", "Ржавая решётка"), "chain": ("Giant Chain", "Исполинская цепь"),
         "shackle": ("Demon Shackle", "Кандалы демона"), "brazier": ("Cold Fire Brazier", "Жаровня холодного огня"),
         "seal": ("Prison Seal", "Печать темницы"), "gate": ("Sealed Gate", "Запечатанные врата")}

def data():
    w(D / "dimension_type/prison.json", {"ultrawarm": False, "natural": False, "piglin_safe": False, "respawn_anchor_works": False,
        "bed_works": False, "has_raids": False, "has_skylight": False, "has_ceiling": True, "coordinate_scale": 1.0,
        "ambient_light": 0.06, "fixed_time": 18000, "logical_height": 256, "min_y": 0, "height": 256,
        "infiniburn": "#minecraft:infiniburn_overworld", "effects": "sylvaria:prison",
        "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0})
    w(D / "dimension/prison.json", {"type": "sylvaria:prison", "generator": {"type": "minecraft:flat", "settings": {
        "biome": "sylvaria:prison", "features": False, "lakes": False, "layers": [], "structure_overrides": []}}})
    for i, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"; lang = json.loads(p.read_text(encoding="utf-8"))
        for k, v in NAMES.items(): lang[f"block.sylvaria.sylvaria_prison_{k}"] = v[i]
        lang["biome.sylvaria.prison"] = ("Demon Prison", "Темница демона")[i]
        for k, v in {"arrive": ("Something ancient stirs behind the chains...", "Что-то древнее шевелится за цепями..."),
                     "seal": ("A seal gives way. One remains.", "Печать поддалась. Осталась ещё одна."),
                     "open": ("The gate to Sylvaria is open.", "Врата в Сильварию открыты."),
                     "sealed": ("The seal is already broken.", "Эта печать уже сломана.")}.items():
            lang[f"prison.sylvaria.{k}"] = v[i]
        w(p, lang)

def biome():
    """Вызывается из worldgen.py после того, как он пересоздал папку биомов."""
    w(D / "worldgen/biome/prison.json", {"temperature": 0.5, "downfall": 0.0, "has_precipitation": False,
        "effects": {"sky_color": 0, "fog_color": 0x04060d, "water_color": 0x1257b8, "water_fog_color": 0x030a2a,
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 2400, "block_search_extent": 8, "offset": 2.0}},
        "carvers": {}, "features": [], "spawners": {}, "spawn_costs": {}})
