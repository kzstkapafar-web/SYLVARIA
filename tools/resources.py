#!/usr/bin/env python3
"""Лут, теги, рецепты, локализация. Запуск: python3 tools/resources.py"""
import json
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D = RES / "assets/sylvaria", RES / "data/sylvaria"
MC = RES / "data/minecraft"

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def sy(name): return f"sylvaria:{name}"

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
    for n in ["sylvaria_soil", "sylvaria_sapling", "sylvaria_crystal_block", "sylvaria_wood", "sylvaria_moon_log",
              "sylvaria_withered_log", "sylvaria_branch", "sylvaria_moon_branch", "sylvaria_withered_branch", "sylvaria_ash",
              "sylvaria_mire", "sylvaria_moonstone", "sylvaria_mossy_moonstone", "sylvaria_moonstone_slab",
              "sylvaria_moonstone_stairs", "sylvaria_moonstone_wall", "sylvaria_moss_carpet", "sylvaria_petal_carpet",
              "sylvaria_leaf_litter", "sylvaria_pebbles", "sylvaria_lily", "sylvaria_willow_strand",
              "sylvaria_crystal_spike", "sylvaria_violet_spike", "sylvaria_short_grass", "sylvaria_fern"]:
        drop_self(n)
    for n in ["sylvaria_reeds", "sylvaria_tall_bloom"]:   # двухблочные: предмет выпадает только с нижней половины
        block_loot(n, [{"rolls": 1, "entries": [self_entry(n)], "conditions": SURVIVES + [
            {"condition": "minecraft:block_state_property", "block": sy(n), "properties": {"half": "lower"}}]}])
    block_loot("sylvaria_grass_slab", [{"rolls": 1, "entries": [self_entry("sylvaria_grass_slab")], "conditions": SURVIVES}])
    for n in ["sylvaria_blossom_leaves", "sylvaria_marsh_leaves"]:
        block_loot(n, [{"rolls": 1, "entries": [{**self_entry(n), "conditions": [SHEARS_OR_SILK]}]}])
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
    def ids(*n): return [sy("sylvaria_" + x) for x in n]
    logs = ids("log", "stripped_log", "wood", "moon_log", "withered_log")
    branches = ids("branch", "moon_branch", "withered_branch")
    leaves = ids("leaves", "blossom_leaves", "marsh_leaves")
    ground = ids("grass_block", "grass_slab", "soil", "ash", "mire")
    stones = ids("moonstone", "mossy_moonstone")
    for reg in ("block", "item"):
        b = MC / f"tags/{reg}"
        tag(b / "logs.json", logs + (branches if reg == "block" else []))   # ветви держат листву
        tag(b / "logs_that_burn.json", logs)
        tag(b / "leaves.json", leaves); tag(b / "planks.json", ids("planks"))
        tag(b / "saplings.json", ids("sapling"))
    b = MC / "tags/block"
    tag(b / "dirt.json", ground)
    tag(b / "animals_spawnable_on.json", ids("grass_block"))
    tag(b / "base_stone_overworld.json", stones)
    tag(b / "walls.json", ids("moonstone_wall")); tag(b / "stairs.json", ids("moonstone_stairs"))
    tag(b / "slabs.json", ids("moonstone_slab", "grass_slab"))
    tag(b / "mineable/pickaxe.json", [sy("portal_frame")] + stones + ids("altar", "dark_bricks", "dark_bricks_runed", "temple_pillar",
        "temple_stone_cracked", "rune_floor", "crystal_block", "moonstone_slab", "moonstone_stairs", "moonstone_wall",
        "crystal_spike", "violet_spike"))
    tag(b / "mineable/axe.json", logs + branches + ids("planks"))
    tag(b / "mineable/shovel.json", ground)
    tag(b / "mineable/hoe.json", leaves + ids("moss_carpet"))

def recipes():
    M = "sylvaria:sylvaria_moonstone"
    for name, pattern, count in (("slab", ["###"], 6), ("stairs", ["#  ", "## ", "###"], 4), ("wall", ["###", "###"], 6)):
        w(D / f"recipe/sylvaria_moonstone_{name}.json", {"type": "minecraft:crafting_shaped", "category": "building",
            "pattern": pattern, "key": {"#": {"item": M}}, "result": {"id": f"{M}_{name}", "count": count}})
    w(D / "recipe/sylvaria_crystal_block.json", {"type": "minecraft:crafting_shaped", "category": "building",
        "pattern": ["CC", "CC"], "key": {"C": {"item": "sylvaria:sylvaria_glow_crystal"}},
        "result": {"id": "sylvaria:sylvaria_crystal_block", "count": 1}})

NAMES = {
    "sylvaria_grass_block": ("Sylvaria Turf", "Дёрн Сильварии"),
    "sylvaria_grass_slab": ("Sylvaria Turf Slab", "Плита из дёрна"),
    "sylvaria_soil": ("Sylvaria Soil", "Почва Сильварии"),
    "sylvaria_ash": ("Withered Ash", "Пепел увядания"),
    "sylvaria_mire": ("Marsh Mire", "Топкая грязь"),
    "sylvaria_sapling": ("Sylvaria Sapling", "Саженец сильварии"),
    "sylvaria_crystal_block": ("Glow Crystal Block", "Блок светящегося кристалла"),
    "sylvaria_wood": ("Sylvaria Wood", "Древесина сильварии"),
    "sylvaria_moon_log": ("Moonwood Log", "Бревно лунного дерева"),
    "sylvaria_withered_log": ("Withered Log", "Увядшее бревно"),
    "sylvaria_branch": ("Sylvaria Branch", "Ветвь сильварии"),
    "sylvaria_moon_branch": ("Moonwood Branch", "Лунная ветвь"),
    "sylvaria_withered_branch": ("Withered Branch", "Увядшая ветвь"),
    "sylvaria_blossom_leaves": ("Moonblossom Leaves", "Лунный цвет"),
    "sylvaria_marsh_leaves": ("Willow Leaves", "Листва топяной ивы"),
    "sylvaria_willow_strand": ("Willow Strand", "Ивовая прядь"),
    "sylvaria_moonstone": ("Moonstone", "Лунный камень"),
    "sylvaria_mossy_moonstone": ("Mossy Moonstone", "Замшелый лунный камень"),
    "sylvaria_moonstone_slab": ("Moonstone Slab", "Плита из лунного камня"),
    "sylvaria_moonstone_stairs": ("Moonstone Stairs", "Ступени из лунного камня"),
    "sylvaria_moonstone_wall": ("Moonstone Wall", "Стенка из лунного камня"),
    "sylvaria_moss_carpet": ("Moss Carpet", "Моховой ковёр"),
    "sylvaria_petal_carpet": ("Fallen Petals", "Опавшие лепестки"),
    "sylvaria_leaf_litter": ("Leaf Litter", "Лесной опад"),
    "sylvaria_short_grass": ("Sylvaria Grass", "Трава сильварии"),
    "sylvaria_fern": ("Sylvaria Fern", "Папоротник сильварии"),
    "sylvaria_reeds": ("Marsh Reeds", "Топяной камыш"),
    "sylvaria_tall_bloom": ("Tall Bloom", "Высокоцвет"),
    "sylvaria_lily": ("Glow Lily", "Светящаяся кувшинка"),
    "sylvaria_pebbles": ("Pebbles", "Галька"),
    "sylvaria_crystal_spike": ("Azure Crystal Spike", "Лазурный шпиль"),
    "sylvaria_violet_spike": ("Violet Crystal Spike", "Аметистовый шпиль"),
}
BIOMES = {
    "sylvaria_forest": ("Ancient Forest", "Древний лес"),
    "sylvaria_moon_grove": ("Moonblossom Grove", "Лунная роща"),
    "sylvaria_marsh": ("Twilight Marsh", "Сумеречные топи"),
    "sylvaria_crystal_highlands": ("Crystal Highlands", "Кристальное нагорье"),
    "sylvaria_dead_grove": ("Withered Grove", "Увядшая чаща"),
}

def lang():
    for i, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"
        data = json.loads(p.read_text(encoding="utf-8"))
        for k in list(data):
            if "mushroom" in k: del data[k]
        for k, v in NAMES.items(): data[f"block.sylvaria.{k}"] = v[i]
        for k, v in BIOMES.items(): data[f"biome.sylvaria.{k}"] = v[i]
        if code == "ru_ru":
            data["gui.sylvaria.cursed_book.page6"] = data["gui.sylvaria.cursed_book.page6"].replace(
                "не карается вовсе - тот, кого щадит.", "карается медленнее прочих - алтарь не спешит с тем, в ком узнаёт себя.")
        w(p, data)


# ---------- апельсиновое дерево
def orange_data():
    O = "sylvaria_orange"
    logs = [sy(n) for n in (f"{O}_log", f"{O}_wood", "sylvaria_stripped_orange_log", "sylvaria_stripped_orange_wood")]
    for n in (f"{O}_log", f"{O}_wood", "sylvaria_stripped_orange_log", "sylvaria_stripped_orange_wood", f"{O}_planks",
              f"{O}_stairs", f"{O}_fence", f"{O}_fence_gate", f"{O}_trapdoor", f"{O}_button", f"{O}_pressure_plate",
              f"{O}_sapling", f"{O}_sign", f"{O}_branch"):
        drop_self(n)
    block_loot(f"{O}_wall_sign", [{"rolls": 1, "entries": [self_entry(f"{O}_sign")], "conditions": SURVIVES}])
    block_loot(f"{O}_door", [{"rolls": 1, "entries": [self_entry(f"{O}_door")], "conditions": SURVIVES + [
        {"condition": "minecraft:block_state_property", "block": sy(f"{O}_door"), "properties": {"half": "lower"}}]}])
    block_loot(f"{O}_slab", [{"rolls": 1, "entries": [{**self_entry(f"{O}_slab"), "functions": [
        {"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property",
         "block": sy(f"{O}_slab"), "properties": {"type": "double"}}]}]}], "conditions": SURVIVES}])
    not_silk = {"condition": "minecraft:inverted", "term": SHEARS_OR_SILK}
    block_loot(f"{O}_leaves", [
        {"rolls": 1, "entries": [{**self_entry(f"{O}_leaves"), "conditions": [SHEARS_OR_SILK]}]},
        {"rolls": 1, "conditions": [not_silk], "entries": [{**self_entry(f"{O}_sapling"), "conditions": [
            {"condition": "minecraft:random_chance", "chance": 0.05}]}]},
        {"rolls": 1, "conditions": [{"condition": "minecraft:block_state_property", "block": sy(f"{O}_leaves"),
            "properties": {"fruit": "2"}}], "entries": [{"type": "minecraft:item", "name": sy("orange")}]}])
    def tag(path, values): w(path, {"replace": False, "values": values})
    def extend(path, values):
        old = json.loads(path.read_text())["values"] if path.exists() else []
        tag(path, old + [v for v in values if v not in old])
    for reg in ("block", "item"):
        b = MC / f"tags/{reg}"
        extend(b / "logs.json", logs + ([sy(f"{O}_branch")] if reg == "block" else [])); extend(b / "logs_that_burn.json", logs)
        extend(b / "planks.json", [sy(f"{O}_planks")]); extend(b / "leaves.json", [sy(f"{O}_leaves")])
        extend(b / "saplings.json", [sy(f"{O}_sapling")])
        for t, n in (("wooden_stairs", "stairs"), ("wooden_slabs", "slab"), ("wooden_fences", "fence"), ("fence_gates", "fence_gate"),
                     ("wooden_doors", "door"), ("wooden_trapdoors", "trapdoor"), ("wooden_buttons", "button"),
                     ("wooden_pressure_plates", "pressure_plate")):
            extend(b / f"{t}.json", [sy(f"{O}_{n}")])
        tag(D / f"tags/{reg}/orange_logs.json", logs)
    extend(MC / "tags/block/standing_signs.json", [sy(f"{O}_sign")])
    extend(MC / "tags/block/wall_signs.json", [sy(f"{O}_wall_sign")])
    extend(MC / "tags/item/signs.json", [sy(f"{O}_sign")])
    extend(MC / "tags/block/mineable/axe.json", logs + [sy(f"{O}_{n}") for n in ("planks", "stairs", "slab", "fence", "fence_gate",
           "door", "trapdoor", "button", "pressure_plate", "sign", "wall_sign", "branch")])
    extend(MC / "tags/block/mineable/hoe.json", [sy(f"{O}_leaves")])

    P = sy(f"{O}_planks")
    def shaped(name, pattern, key, count, group="building"):
        w(D / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": group, "pattern": pattern,
            "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()},
            "result": {"id": sy(name), "count": count}})
    w(D / f"recipe/{O}_planks.json", {"type": "minecraft:crafting_shapeless", "category": "building",
        "ingredients": [{"tag": "sylvaria:orange_logs"}], "result": {"id": P, "count": 4}})
    shaped(f"{O}_wood", ["##", "##"], {"#": sy(f"{O}_log")}, 3)
    shaped("sylvaria_stripped_orange_wood", ["##", "##"], {"#": sy("sylvaria_stripped_orange_log")}, 3)
    shaped(f"{O}_slab", ["###"], {"#": P}, 6)
    shaped(f"{O}_stairs", ["#  ", "## ", "###"], {"#": P}, 4)
    shaped(f"{O}_fence", ["#s#", "#s#"], {"#": P, "s": "minecraft:stick"}, 3)
    shaped(f"{O}_fence_gate", ["s#s", "s#s"], {"#": P, "s": "minecraft:stick"}, 1, "redstone")
    shaped(f"{O}_door", ["##", "##", "##"], {"#": P}, 3, "redstone")
    shaped(f"{O}_trapdoor", ["###", "###"], {"#": P}, 2, "redstone")
    shaped(f"{O}_button", ["#"], {"#": P}, 1, "redstone")
    shaped(f"{O}_pressure_plate", ["##"], {"#": P}, 1, "redstone")
    shaped(f"{O}_sign", ["###", "###", " s "], {"#": P, "s": "minecraft:stick"}, 3, "misc")

    w(D / "recipe/orange_juice.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": sy("orange")}, {"item": sy("orange")}, {"item": "minecraft:glass_bottle"}],
        "result": {"id": sy("orange_juice"), "count": 1}})
    for old in ("blockstates/sylvaria_orange_fruit.json", "models/item/sylvaria_orange_fruit.json"):
        (A / old).unlink(missing_ok=True)
    (D / f"loot_table/blocks/{O}_fruit.json").unlink(missing_ok=True)

    names = {"orange_log": ("Orange Log", "Апельсиновое бревно"), "orange_wood": ("Orange Wood", "Апельсиновая древесина"),
             "stripped_orange_log": ("Stripped Orange Log", "Обтёсанное апельсиновое бревно"),
             "stripped_orange_wood": ("Stripped Orange Wood", "Обтёсанная апельсиновая древесина"),
             "orange_planks": ("Orange Planks", "Апельсиновые доски"), "orange_slab": ("Orange Slab", "Апельсиновая плита"),
             "orange_stairs": ("Orange Stairs", "Апельсиновые ступени"), "orange_fence": ("Orange Fence", "Апельсиновый забор"),
             "orange_fence_gate": ("Orange Fence Gate", "Апельсиновая калитка"), "orange_door": ("Orange Door", "Апельсиновая дверь"),
             "orange_trapdoor": ("Orange Trapdoor", "Апельсиновый люк"), "orange_button": ("Orange Button", "Апельсиновая кнопка"),
             "orange_pressure_plate": ("Orange Pressure Plate", "Апельсиновая нажимная плита"),
             "orange_sign": ("Orange Sign", "Апельсиновая табличка"), "orange_wall_sign": ("Orange Wall Sign", "Апельсиновая настенная табличка"),
             "orange_leaves": ("Orange Leaves", "Апельсиновая листва"), "orange_sapling": ("Orange Sapling", "Саженец апельсина"),
             "orange_branch": ("Orange Branch", "Апельсиновая ветвь")}
    for i, code in enumerate(("en_us", "ru_ru")):
        p = A / f"lang/{code}.json"; data = json.loads(p.read_text(encoding="utf-8"))
        for k, v in names.items(): data[f"block.sylvaria.sylvaria_{k}"] = v[i]
        data["item.sylvaria.orange"] = ("Orange", "Апельсин")[i]
        data["item.sylvaria.royal_orange"] = ("Royal Orange", "Царский апельсин")[i]
        data["item.sylvaria.orange_juice"] = ("Orange Juice", "Апельсиновый сок")[i]
        data.pop("block.sylvaria.sylvaria_orange_fruit", None)
        w(p, data)

if __name__ == "__main__":
    loot(); tags(); recipes(); lang(); orange_data()
    import gear; gear.data()
    import prison; prison.data()
