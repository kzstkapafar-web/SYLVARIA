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
    loot(); tags(); recipes(); lang()
