#!/usr/bin/env python3
"""Модели, блокстейты, лут, теги, рецепты, локализация. Запуск: python3 tools/resources.py"""
import json
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D = RES / "assets/sylvaria", RES / "data/sylvaria"
MC = RES / "data/minecraft"

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def t(name): return f"sylvaria:block/{name}"
def sy(name): return f"sylvaria:{name}"

GLOW = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
ALL = ("north", "south", "east", "west", "up", "down")

def el(f, to, tex, faces=ALL, glow=False, rot=None, uv=None, cull=False):
    """tex: '#key' или dict {грань: '#key'}."""
    out = {"from": f, "to": to, "faces": {}}
    for face in faces:
        d = {"texture": tex.get(face, tex.get("*")) if isinstance(tex, dict) else tex}
        if uv: d["uv"] = uv
        if cull: d["cullface"] = face
        out["faces"][face] = d
    if rot: out["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    if glow: out["shade"] = False; out["forge_data"] = GLOW
    return out

def model(name, textures, elements, particle, render="minecraft:cutout", display=True):
    m = {"parent": "minecraft:block/block", "render_type": render, "ambientocclusion": False,
         "textures": {**textures, "particle": particle}, "elements": elements}
    w(A / f"models/block/{name}.json", m)

def simple_state(name, mdl=None):
    w(A / f"blockstates/{name}.json", {"variants": {"": {"model": t(mdl or name)}}})

def item_block(name, mdl=None): w(A / f"models/item/{name}.json", {"parent": t(mdl or name)})
def item_flat(name, tex): w(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})

# ---------- растения-кресты со светящимся слоем
def cross(name, glow):
    els = []
    full = [0, 0, 16, 16]
    for angle in (45, -45):
        rot = ([8, 8, 8], "y", angle)
        e = el([0.8, 0, 8], [15.2, 16, 8], "#plant", ("north", "south"), rot=rot, uv=full)
        e["rotation"]["rescale"] = True; e["shade"] = False; els.append(e)
        if glow:
            g = el([0.8, 0, 7.98], [15.2, 16, 8.02], "#glow", ("north", "south"), glow=True, rot=rot, uv=full)
            g["rotation"]["rescale"] = True; els.append(g)
    tex = {"plant": t(name)}
    if glow: tex["glow"] = t(name + "_glow")
    model(name, tex, els, t(name)); simple_state(name); item_flat(name, t(name))

# ---------- объёмные грибы
def shroom(x, z, stem_h, r, rot_axis=None):
    top = stem_h + max(2, r - 1)
    els = [el([x - 1, 0, z - 1], [x + 1, stem_h, z + 1], "#stem", ("north", "south", "east", "west")),
           el([x - r, stem_h, z - r], [x + r, top, z + r], {"*": "#cap", "down": "#gills"}, ("north", "south", "east", "west", "up")),
           el([x - r, stem_h, z - r], [x + r, stem_h + 0.02, z + r], "#gills", ("down",), glow=True),
           el([x - r + 1, top, z - r + 1], [x + r - 1, top + 1.5, z + r - 1], "#cap", ("north", "south", "east", "west", "up")),
           el([x - r - .02, stem_h, z - r - .02], [x + r + .02, top + .02, z + r + .02], "#capglow", ("north", "south", "east", "west", "up"), glow=True)]
    return els

def mushrooms():
    tex = {"cap": t("sylvaria_mushroom_cap"), "capglow": t("sylvaria_mushroom_cap_glow"),
           "gills": t("sylvaria_mushroom_gills"), "stem": t("sylvaria_mushroom_stem")}
    for name, els in {
        "sylvaria_glow_mushroom_small": shroom(8, 8, 4, 3),
        "sylvaria_glow_mushroom": shroom(5, 6, 7, 3.5) + shroom(11.5, 11, 4, 3),
        "sylvaria_glow_mushroom_big": shroom(8, 8, 10, 6),
    }.items():
        model(name, tex, els, t("sylvaria_mushroom_cap")); simple_state(name); item_block(name)

def crystals():
    def shard(cx, cz, half, h, rot=None):
        return [el([cx - half, 0, cz - half], [cx + half, h, cz + half], "#c", glow=True, rot=rot),
                el([cx - half / 2, h, cz - half / 2], [cx + half / 2, h + half * 1.5, cz + half / 2], "#c", glow=True, rot=rot)]
    els = (shard(8, 8, 2, 12)
           + shard(4.5, 8, 1.25, 8, ([4.5, 0, 8], "z", 22.5))
           + shard(11.5, 8, 1.25, 7, ([11.5, 0, 8], "z", -22.5))
           + shard(8, 4.5, 1, 6, ([8, 0, 4.5], "x", -22.5))
           + shard(8, 11.5, 1.5, 9, ([8, 0, 11.5], "x", 22.5)))
    model("sylvaria_glow_crystal", {"c": t("sylvaria_glow_crystal")}, els, t("sylvaria_glow_crystal"))
    simple_state("sylvaria_glow_crystal"); item_block("sylvaria_glow_crystal")

def pod():
    tex = {"leaf": t("sylvaria_leaves"), "g": t("sylvaria_mushroom_gills"), "v": t("sylvaria_log")}
    els = [el([7.5, 10, 7.5], [8.5, 16, 8.5], "#v", ("north", "south", "east", "west")),
           el([5.5, 9, 5.5], [10.5, 11, 10.5], "#leaf"),
           el([5, 3, 5], [11, 9, 11], "#g", glow=True),
           el([6.5, 1, 6.5], [9.5, 3, 9.5], "#g", glow=True)]
    model("sylvaria_glow_pod", tex, els, t("sylvaria_leaves"))
    simple_state("sylvaria_glow_pod"); item_block("sylvaria_glow_pod")

def altar():
    tex = {"side": t("sylvaria_altar_side"), "top": t("sylvaria_altar_top"), "glow": t("sylvaria_altar_top_glow"),
           "pillar": t("sylvaria_temple_pillar"), "c": t("sylvaria_altar_crystal"), "rune": t("sylvaria_dark_bricks_runed")}
    els = [el([1, 0, 1], [15, 3, 15], "#side"),
           el([4, 3, 4], [12, 11, 12], {"*": "#pillar", "north": "#rune", "south": "#rune"}, ("north", "south", "east", "west")),
           el([0, 11, 0], [16, 14, 16], {"*": "#side", "up": "#top"}),
           el([0, 14.02, 0], [16, 14.02, 16], "#glow", ("up",), glow=True)]
    for x in (0, 14):
        for z in (0, 14):
            els.append(el([x, 14, z], [x + 2, 19, z + 2], "#pillar"))
    els += [el([6.5, 17, 6.5], [9.5, 22, 9.5], "#c", glow=True, rot=([8, 19, 8], "y", 45)),
            el([7.25, 22, 7.25], [8.75, 24, 8.75], "#c", glow=True, rot=([8, 19, 8], "y", 45))]
    model("sylvaria_altar", tex, els, t("sylvaria_altar_side"))
    simple_state("sylvaria_altar"); item_block("sylvaria_altar")

def glowing_cube(name, tex_name):
    els = [el([0, 0, 0], [16, 16, 16], "#base", cull=True)]
    els[0]["faces"] = {f: {"texture": "#base", "cullface": f} for f in ALL}
    e = el([-.01, -.01, -.01], [16.01, 16.01, 16.01], "#glow", glow=True, uv=[0, 0, 16, 16], cull=True)
    els.append(e)
    model(name, {"base": t(tex_name), "glow": t(tex_name + "_glow")}, els, t(tex_name))
    simple_state(name); item_block(name)

def portal():
    for suffix, f, to, faces in [("ns", [0, 0, 6], [16, 16, 10], ("north", "south")),
                                 ("ew", [6, 0, 0], [10, 16, 16], ("east", "west"))]:
        model(f"sylvaria_portal_{suffix}", {"p": t("sylvaria_portal")},
              [el(f, to, "#p", faces, glow=True)], t("sylvaria_portal"), "minecraft:translucent")
    w(A / "blockstates/sylvaria_portal.json", {"variants": {
        "axis=x": {"model": t("sylvaria_portal_ns")}, "axis=z": {"model": t("sylvaria_portal_ew")}}})
    item_block("sylvaria_portal", "sylvaria_portal_ns")
    (A / "models/block/sylvaria_portal.json").unlink(missing_ok=True)

def cubes():
    def cube(name, parent, textures, render=None):
        m = {"parent": parent, "textures": textures}
        if render: m["render_type"] = render
        w(A / f"models/block/{name}.json", m); simple_state(name); item_block(name)
    cube("sylvaria_soil", "minecraft:block/cube_all", {"all": t("sylvaria_soil")})
    cube("sylvaria_grass_block", "minecraft:block/cube_bottom_top",
         {"top": t("sylvaria_grass_top"), "side": t("sylvaria_grass_side"), "bottom": t("sylvaria_soil")})
    cube("sylvaria_crystal_block", "minecraft:block/cube_all", {"all": t("sylvaria_glow_crystal")})
    w(A / "models/block/sylvaria_crystal_block.json", {"parent": "minecraft:block/cube_all",
        "textures": {"all": t("sylvaria_crystal_block")}})
    cube("sylvaria_mushroom_cap", "minecraft:block/cube_all", {"all": t("sylvaria_mushroom_cap")})
    cube("sylvaria_mushroom_stem", "minecraft:block/cube_column",
         {"side": t("sylvaria_mushroom_stem"), "end": t("sylvaria_mushroom_gills")})
    w(A / "blockstates/sylvaria_mushroom_stem.json", {"variants": {
        "axis=y": {"model": t("sylvaria_mushroom_stem")},
        "axis=x": {"model": t("sylvaria_mushroom_stem"), "x": 90, "y": 90},
        "axis=z": {"model": t("sylvaria_mushroom_stem"), "x": 90}}})
    w(A / "models/block/sylvaria_sapling.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout",
        "textures": {"cross": t("sylvaria_sapling")}})
    simple_state("sylvaria_sapling"); item_flat("sylvaria_sapling", t("sylvaria_sapling"))

# ---------- лут
def self_entry(name): return {"type": "minecraft:item", "name": sy(name)}
SURVIVES = [{"condition": "minecraft:survives_explosion"}]
SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
    {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
SHEARS_OR_SILK = {"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}, SILK]}

def block_loot(name, pools): w(D / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": pools})
def drop_self(name): block_loot(name, [{"rolls": 1, "entries": [self_entry(name)], "conditions": SURVIVES}])

def loot():
    for n in ["sylvaria_soil", "sylvaria_sapling", "sylvaria_mushroom_cap", "sylvaria_mushroom_stem", "sylvaria_crystal_block"]:
        drop_self(n)
    block_loot("sylvaria_grass_block", [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {**self_entry("sylvaria_grass_block"), "conditions": [SILK]},
        {**self_entry("sylvaria_soil"), "conditions": SURVIVES}]}]}])
    not_silk = {"condition": "minecraft:inverted", "term": SHEARS_OR_SILK}
    block_loot("sylvaria_leaves", [
        {"rolls": 1, "entries": [{**self_entry("sylvaria_leaves"), "conditions": [SHEARS_OR_SILK]}]},
        {"rolls": 1, "conditions": [not_silk], "entries": [{**self_entry("sylvaria_sapling"), "conditions": [
            {"condition": "minecraft:random_chance", "chance": 0.06}]}]},
        {"rolls": 1, "conditions": [not_silk], "entries": [{"type": "minecraft:item", "name": "minecraft:stick",
            "conditions": [{"condition": "minecraft:random_chance", "chance": 0.04}]}]}])

    def item(name, lo=1, hi=1, weight=1):
        e = {"type": "minecraft:item", "name": name, "weight": weight}
        if hi > 1: e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]
        return e
    common = {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [
        item("minecraft:bone", 1, 4, 6), item("minecraft:amethyst_shard", 2, 6, 5), item("minecraft:iron_ingot", 1, 4, 4),
        item("minecraft:gold_ingot", 1, 3, 3), item("sylvaria:sylvaria_glow_crystal", 1, 3, 4),
        item("minecraft:emerald", 1, 3, 2), item("minecraft:diamond", 1, 2, 1), item("minecraft:golden_apple", weight=1)]}
    for name, first in [("temple_shard", "sylvaria:sylvaria_cursed_shard"), ("temple_book", "sylvaria:sylvaria_cursed_book")]:
        w(D / f"loot_table/chests/{name}.json", {"type": "minecraft:chest",
            "pools": [{"rolls": 1, "entries": [item(first)]}, common]})

def tags():
    def tag(path, values): w(path, {"replace": False, "values": values})
    logs = [sy("sylvaria_log"), sy("sylvaria_stripped_log")]
    ground = [sy("sylvaria_grass_block"), sy("sylvaria_soil")]
    for reg in ("block", "item"):
        b = MC / f"tags/{reg}"
        tag(b / "logs.json", logs); tag(b / "logs_that_burn.json", logs)
        tag(b / "leaves.json", [sy("sylvaria_leaves")]); tag(b / "planks.json", [sy("sylvaria_planks")])
        tag(b / "saplings.json", [sy("sylvaria_sapling")])
    b = MC / "tags/block"
    tag(b / "dirt.json", ground)
    tag(b / "animals_spawnable_on.json", [sy("sylvaria_grass_block")])
    stone = ["portal_frame", "sylvaria_altar", "sylvaria_dark_bricks", "sylvaria_dark_bricks_runed",
             "sylvaria_temple_pillar", "sylvaria_temple_stone_cracked", "sylvaria_rune_floor", "sylvaria_crystal_block"]
    tag(b / "mineable/pickaxe.json", [sy(n) for n in stone])
    tag(b / "mineable/axe.json", logs + [sy("sylvaria_planks"), sy("sylvaria_mushroom_cap"), sy("sylvaria_mushroom_stem")])
    tag(b / "mineable/shovel.json", ground)
    tag(b / "mineable/hoe.json", [sy("sylvaria_leaves")])

def recipes():
    w(D / "recipe/sylvaria_crystal_block.json", {"type": "minecraft:crafting_shaped", "category": "building",
        "pattern": ["CC", "CC"], "key": {"C": {"item": "sylvaria:sylvaria_glow_crystal"}},
        "result": {"id": "sylvaria:sylvaria_crystal_block", "count": 1}})

NAMES = {
    "sylvaria_grass_block": ("Sylvaria Moss Turf", "Мшистый дёрн Сильварии"),
    "sylvaria_soil": ("Sylvaria Soil", "Почва Сильварии"),
    "sylvaria_sapling": ("Sylvaria Sapling", "Саженец сильварии"),
    "sylvaria_mushroom_cap": ("Giant Glowcap", "Шляпка гигантского гриба"),
    "sylvaria_mushroom_stem": ("Giant Glowcap Stem", "Ножка гигантского гриба"),
    "sylvaria_crystal_block": ("Glow Crystal Block", "Блок светящегося кристалла"),
}
BIOMES = {
    "sylvaria_forest": ("Sylvaria Forest", "Лес Сильварии"),
    "sylvaria_mushroom_grove": ("Glowcap Grove", "Грибная роща"),
    "sylvaria_crystal_highlands": ("Crystal Highlands", "Кристальное нагорье"),
    "sylvaria_dead_grove": ("Withered Grove", "Увядшая чаща"),
}

def lang():
    for i, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"
        data = json.loads(p.read_text(encoding="utf-8"))
        for k, v in NAMES.items(): data[f"block.sylvaria.{k}"] = v[i]
        for k, v in BIOMES.items(): data[f"biome.sylvaria.{k}"] = v[i]
        if code == "ru_ru":
            data["gui.sylvaria.cursed_book.page6"] = data["gui.sylvaria.cursed_book.page6"].replace(
                "не карается вовсе - тот, кого щадит.", "карается медленнее прочих - алтарь не спешит с тем, в ком узнаёт себя.")
        w(p, data)

if __name__ == "__main__":
    for n in ["star", "bell", "spiky", "cluster"]: cross(f"sylvaria_flower_{n}", True)
    mushrooms(); crystals(); pod(); altar(); portal(); cubes()
    glowing_cube("portal_frame", "portal_frame")
    glowing_cube("sylvaria_dark_bricks_runed", "sylvaria_dark_bricks_runed")
    glowing_cube("sylvaria_rune_floor", "sylvaria_rune_floor")
    loot(); tags(); recipes(); lang()
    for n in ["sylvaria_glow_mushroom", "sylvaria_glow_mushroom_big", "sylvaria_glow_mushroom_small",
              "sylvaria_glow_crystal", "sylvaria_glow_pod"]:
        (A / f"models/block/{n}_emissive.json").unlink(missing_ok=True)
