#!/usr/bin/env python3
"""Измерение, рельеф, биомы и расстановка фич. Запуск: python3 tools/worldgen.py"""
import json, shutil
from pathlib import Path

D = Path(__file__).resolve().parent.parent / "src/main/resources/data/sylvaria"
WG = D / "worldgen"

def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")

def mc(n): return "minecraft:" + n
def sy(n): return "sylvaria:" + n

# ================= измерение
def dimension_type():
    w(D / "dimension_type/sylvaria_forest.json", {
        "ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False,
        "bed_works": True, "has_raids": False, "has_skylight": True, "has_ceiling": False,
        "coordinate_scale": 1.0, "ambient_light": 0.08,
        "fixed_time": 15000,  # вечные сумерки: луна стоит невысоко и видна
        "logical_height": 384, "min_y": -64, "height": 384, "infiniburn": "#minecraft:infiniburn_overworld",
        "effects": "minecraft:overworld", "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
        "monster_spawn_block_light_limit": 0})

# ================= шумы и рельеф
NOISES = {"hills": (-7, [1, 1, .5]), "detail": (-5, [1, .5]), "rivers": (-8, [1, .5]),
          "highlands": (-9, [1, 1]), "groves": (-8, [1, .5]), "withering": (-8, [1, .5]), "cliffs": (-6, [1, 1])}

def noise(n, xz=1.0, y=0.0): return {"type": mc("noise"), "noise": n, "xz_scale": xz, "y_scale": y}
def add(a, b): return {"type": mc("add"), "argument1": a, "argument2": b}
def mul(a, b): return {"type": mc("mul"), "argument1": a, "argument2": b}
def mx(a, b): return {"type": mc("max"), "argument1": a, "argument2": b}
def mn(a, b): return {"type": mc("min"), "argument1": a, "argument2": b}
def one(t, a): return {"type": mc(t), "argument": a}
def clamp(a, lo, hi): return {"type": mc("clamp"), "input": a, "min": lo, "max": hi}
def flat(a): return one("flat_cache", one("cache_2d", a))

def terrain():
    for name, (octave, amps) in NOISES.items():
        w(WG / f"noise/{name}.json", {"firstOctave": octave, "amplitudes": amps})

    highlands = flat(noise(sy("highlands")))
    mountain = mul(1.1, mx(0.0, add(highlands, -0.15)))                 # нагорья
    river = mul(-1.8, mx(0.0, add(0.11, mul(-1.0, one("abs", flat(noise(sy("rivers"))))))))  # реки и озёра
    base = {"type": mc("y_clamped_gradient"), "from_y": -64, "to_y": 320,
            "from_value": 134 / 64, "to_value": -250 / 64}              # средняя высота ~70
    surface = add(base, add(flat(add(mul(0.30, noise(sy("hills"))), mul(0.07, noise(sy("detail"))))),
                            add(mountain, add(river,
                                mul(clamp(mul(3.0, add(highlands, -0.1)), 0.0, 1.0),
                                    mul(0.22, noise(sy("cliffs"), 1.0, 1.0)))))))
    # пещеры: только в глубине, у поверхности слагаемое уходит в плюс
    caves = add(add(0.45, noise(mc("cave_cheese"), 1.0, 0.67)), clamp(add(1.0, mul(-2.5, surface)), 0.0, 2.0))
    final = one("squeeze", mul(0.64, one("interpolated", one("blend_density", mn(surface, caves)))))

    def aq(name, y): return noise(mc(name), 1.0, y)
    router = {
        "barrier": aq("aquifer_barrier", 0.5),
        "fluid_level_floodedness": aq("aquifer_fluid_level_floodedness", 0.67),
        "fluid_level_spread": aq("aquifer_fluid_level_spread", 0.7142857142857143),
        "lava": aq("aquifer_lava", 1.0),
        "temperature": flat(noise(sy("withering"))),
        "vegetation": flat(noise(sy("groves"))),
        "continents": highlands,
        "erosion": 0.0, "depth": 0.0, "ridges": 0.0,
        "initial_density_without_jaggedness": clamp(mul(8.0, surface), -64.0, 64.0),
        "final_density": final,
        "vein_toggle": 0.0, "vein_ridged": 0.0, "vein_gap": 0.0}

    w(WG / "noise_settings/sylvaria.json", {
        "sea_level": 62, "disable_mob_generation": False, "aquifers_enabled": True, "ore_veins_enabled": False,
        "legacy_random_source": False, "default_block": {"Name": mc("stone")},
        "default_fluid": {"Name": mc("water"), "Properties": {"level": "0"}},
        "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": router, "spawn_target": [], "surface_rule": surface_rule()})

# ================= поверхность
def block(name, **props):
    state = {"Name": name}
    if props: state["Properties"] = {k: str(v).lower() for k, v in props.items()}
    return {"type": mc("block"), "result_state": state}
def cond(c, then): return {"type": mc("condition"), "if_true": c, "then_run": then}
def seq(*r): return {"type": mc("sequence"), "sequence": list(r)}
def biome(*b): return {"type": mc("biome"), "biome_is": [sy(x) for x in b]}
def depth(add_depth): return {"type": mc("stone_depth"), "offset": 0, "add_surface_depth": add_depth,
                              "secondary_depth_range": 0, "surface_type": "floor"}
def patch(lo, hi=10.0): return {"type": mc("noise_threshold"), "noise": mc("surface"), "min_threshold": lo, "max_threshold": hi}

def surface_rule():
    dry = {"type": mc("water"), "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}
    turf = block(sy("sylvaria_grass_block")); soil = block(sy("sylvaria_soil"))
    top = seq(
        cond(dry, seq(
            cond(biome("sylvaria_crystal_highlands"), seq(cond(patch(0.15), block(mc("calcite"))),
                                                         cond(patch(-10.0, -0.3), block(mc("stone"))))),
            cond(biome("sylvaria_dead_grove"), seq(cond(patch(0.05), block(mc("coarse_dirt"))), soil)),
            cond(biome("sylvaria_mushroom_grove"), cond(patch(0.2), block(mc("moss_block")))),
            turf)),
        cond(patch(0.1), block(mc("gravel"))), soil)
    return seq(
        cond({"type": mc("vertical_gradient"), "random_name": mc("bedrock_floor"),
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
             block(mc("bedrock"))),
        cond({"type": mc("above_preliminary_surface")}, seq(cond(depth(False), top), cond(depth(True), soil))),
        cond({"type": mc("vertical_gradient"), "random_name": mc("deepslate"),
              "true_at_and_below": {"absolute": 0}, "false_at_and_above": {"absolute": 8}},
             block(mc("deepslate"), axis="y")))

# ================= фичи
def rarity(n): return {"type": mc("rarity_filter"), "chance": n}
def count(n): return {"type": mc("count"), "count": n}
SQUARE = {"type": mc("in_square")}; BIOME = {"type": mc("biome")}
def heightmap(h): return {"type": mc("heightmap"), "heightmap": h}
NO_WATER = {"type": mc("surface_water_depth_filter"), "max_water_depth": 0}
def survives(name, **props):
    st = {"Name": sy(name)}
    if props: st["Properties"] = {k: str(v) for k, v in props.items()}
    return {"type": mc("block_predicate_filter"), "predicate": {"type": mc("would_survive"), "state": st}}
AIR = {"type": mc("block_predicate_filter"), "predicate": {"type": mc("matching_blocks"), "blocks": mc("air")}}

def cf(name, obj): w(WG / f"configured_feature/{name}.json", obj)
def pf(name, feature, placement): w(WG / f"placed_feature/{name}.json", {"feature": sy(feature), "placement": placement})

def state_provider(entries):
    return {"type": mc("weighted_state_provider"),
            "entries": [{"weight": wt, "data": {"Name": sy(n)}} for n, wt in entries]}

def flora_patch(name, entries, tries, spread, extra=()):
    cf(name, {"type": mc("random_patch"), "config": {"tries": tries, "xz_spread": spread, "y_spread": 2, "feature": {
        "feature": {"type": mc("simple_block"), "config": {"to_place": state_provider(entries)}},
        "placement": [AIR, survives(entries[0][0]), *extra]}}})

def surface(name, feature, *filters):
    pf(name, feature, [*filters, SQUARE, heightmap("MOTION_BLOCKING_NO_LEAVES"), BIOME])

def tree_like(name, feature, *filters):
    pf(name, feature, [*filters, SQUARE, NO_WATER, heightmap("OCEAN_FLOOR"), survives("sylvaria_sapling", stage=0), BIOME])

def features():
    for d in ("configured_feature", "placed_feature"):
        shutil.rmtree(WG / d, ignore_errors=True)

    leaves = {"Name": sy("sylvaria_leaves"), "Properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}}
    cf("sylvaria_tree", {"type": mc("tree"), "config": {
        "ignore_vines": True, "force_dirt": False,
        "dirt_provider": {"type": mc("simple_state_provider"), "state": {"Name": sy("sylvaria_soil")}},
        "trunk_provider": {"type": mc("simple_state_provider"), "state": {"Name": sy("sylvaria_log"), "Properties": {"axis": "y"}}},
        "trunk_placer": {"type": mc("fancy_trunk_placer"), "base_height": 7, "height_rand_a": 7, "height_rand_b": 0},
        "foliage_provider": {"type": mc("simple_state_provider"), "state": leaves},
        "foliage_placer": {"type": mc("fancy_foliage_placer"), "height": 4, "offset": 4, "radius": 2},
        "minimum_size": {"type": mc("two_layers_feature_size"), "limit": 0, "lower_size": 0, "upper_size": 0, "min_clipped_height": 4},
        "decorators": []}})

    for n in ("giant_tree", "giant_mushroom", "crystal_spire", "fallen_log", "dead_tree",
              "flower_alley", "hanging_pod", "grand_temple"):
        cf(n, {"type": sy(n), "config": {}})

    tree_like("trees_forest", "sylvaria_tree", count(5))
    tree_like("trees_mushroom", "sylvaria_tree", count(1), rarity(2))
    tree_like("trees_highlands", "sylvaria_tree", rarity(4))
    tree_like("giant_tree_forest", "giant_tree", rarity(5))
    tree_like("giant_mushroom_grove", "giant_mushroom", count(2))
    tree_like("giant_mushroom_forest", "giant_mushroom", rarity(24))
    tree_like("dead_tree", "dead_tree", count(3))
    surface("fallen_log", "fallen_log", rarity(5))
    surface("crystal_spire_highlands", "crystal_spire", rarity(3))
    surface("crystal_spire_rare", "crystal_spire", rarity(40))

    flowers = [("sylvaria_flower_star", 1), ("sylvaria_flower_bell", 1), ("sylvaria_flower_cluster", 1)]
    mush = [("sylvaria_glow_mushroom_small", 5), ("sylvaria_glow_mushroom", 3), ("sylvaria_glow_mushroom_big", 1)]
    flora_patch("flower_meadow", flowers, 32, 7)
    flora_patch("flower_red", [("sylvaria_flower_spiky", 1)], 20, 6)
    flora_patch("mushroom_patch", mush, 24, 7)
    flora_patch("crystal_patch", [("sylvaria_glow_crystal", 1)], 8, 5)
    surface("flower_meadow", "flower_meadow", rarity(3))
    surface("flower_red", "flower_red", rarity(2))
    surface("mushroom_patch", "mushroom_patch", rarity(3))
    surface("mushroom_carpet", "mushroom_patch", count(4))
    surface("crystal_patch", "crystal_patch", rarity(3))
    surface("flower_alley", "flower_alley", rarity(40))

    cf("cave_crystals", {"type": mc("simple_block"), "config": {"to_place": state_provider([("sylvaria_glow_crystal", 1)])}})
    cf("cave_mushrooms", {"type": mc("simple_block"), "config": {"to_place": state_provider(mush)}})
    for name, survivor, n in (("cave_crystals", "sylvaria_glow_crystal", 70), ("cave_mushrooms", "sylvaria_glow_mushroom", 40)):
        pf(name, name, [count(n), SQUARE,
                        {"type": mc("height_range"), "height": {"type": mc("uniform"), "min_inclusive": {"absolute": -55}, "max_inclusive": {"absolute": 45}}},
                        {"type": mc("environment_scan"), "direction_of_search": "down", "max_steps": 12,
                         "target_condition": {"type": mc("solid")}, "allowed_search_condition": {"type": mc("matching_blocks"), "blocks": mc("air")}},
                        {"type": mc("random_offset"), "xz_spread": 0, "y_spread": 1}, AIR, survives(survivor), BIOME])

    pf("hanging_pod", "hanging_pod", [count(2), SQUARE, heightmap("MOTION_BLOCKING_NO_LEAVES"), BIOME])
    pf("grand_temple", "grand_temple", [rarity(300), SQUARE, NO_WATER, heightmap("OCEAN_FLOOR_WG"), BIOME])

# ================= биомы
# Единый порядок внутри каждого шага: иначе игра падает с "Feature order cycle found".
STEP_STRUCTURES = [sy("grand_temple")]
STEP_ORES = [mc(n) for n in ["ore_dirt", "ore_gravel", "ore_coal_upper", "ore_coal_lower", "ore_iron_upper", "ore_iron_middle",
                             "ore_iron_small", "ore_gold", "ore_redstone", "ore_diamond", "ore_lapis", "ore_copper"]]
STEP_UNDER = [sy("cave_crystals"), sy("cave_mushrooms")]
VEG_ORDER = [sy(n) for n in ["giant_tree_forest", "giant_mushroom_grove", "giant_mushroom_forest", "dead_tree",
                             "crystal_spire_highlands", "crystal_spire_rare", "trees_forest", "trees_mushroom", "trees_highlands",
                             "fallen_log"]] + [mc("patch_grass_forest"), mc("brown_mushroom_normal"), mc("red_mushroom_normal")] + [
    sy(n) for n in ["mushroom_patch", "mushroom_carpet", "crystal_patch", "flower_meadow", "flower_red", "flower_alley", "hanging_pod"]]

def rgb(h): return int(h, 16)

def spawn(t, weight, lo, hi): return {"type": mc(t), "weight": weight, "minCount": lo, "maxCount": hi}

def biome_json(name, sky, fog, water, grass, foliage, veg, monsters, creatures, particle=None, rain=True):
    wanted = {sy(v) if ":" not in v else v for v in veg}
    assert wanted <= set(VEG_ORDER), wanted - set(VEG_ORDER)
    effects = {"sky_color": rgb(sky), "fog_color": rgb(fog), "water_color": rgb(water), "water_fog_color": rgb("0b1530"),
               "grass_color": rgb(grass), "foliage_color": rgb(foliage),
               "mood_sound": {"sound": mc("ambient.cave"), "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
               "music": {"sound": mc("music.overworld.lush_caves"), "min_delay": 6000, "max_delay": 18000, "replace_current_music": False}}
    if particle:
        effects["particle"] = {"options": {"type": mc(particle[0])}, "probability": particle[1]}
    w(WG / f"biome/{name}.json", {
        "temperature": 0.7, "downfall": 0.8 if rain else 0.0, "has_precipitation": rain, "effects": effects,
        "carvers": {"air": [mc("cave"), mc("cave_extra_underground"), mc("canyon")]},
        "features": [[], [], [], [], STEP_STRUCTURES, [], STEP_ORES, STEP_UNDER, [mc("spring_water")],
                     [f for f in VEG_ORDER if f in wanted], [mc("freeze_top_layer")]],
        "spawners": {"monster": monsters, "creature": creatures, "ambient": [spawn("bat", 10, 4, 8)],
                     "axolotls": [], "underground_water_creature": [spawn("glow_squid", 10, 2, 4)],
                     "water_creature": [], "water_ambient": [], "misc": []},
        "spawn_costs": {}})

# биом: (температура=увядание, влажность=рощи, материковость=нагорья)
CLIMATE = {"sylvaria_forest": (0.0, 0.0, 0.0), "sylvaria_mushroom_grove": (0.0, 0.55, 0.0),
           "sylvaria_crystal_highlands": (0.0, 0.0, 0.6), "sylvaria_dead_grove": (0.6, 0.0, 0.0)}

def biomes():
    shutil.rmtree(WG / "biome", ignore_errors=True)
    std = [spawn("spider", 50, 1, 3), spawn("zombie", 50, 2, 4), spawn("skeleton", 50, 2, 4)]
    biome_json("sylvaria_forest", "2a1c5c", "3b2a6b", "2a6fd0", "2a8267", "6a3aa8",
               ["giant_tree_forest", "giant_mushroom_forest", "crystal_spire_rare", "trees_forest", "fallen_log",
                mc("patch_grass_forest"), "mushroom_patch", "flower_meadow", "flower_alley", "hanging_pod"],
               std, [spawn("sheep", 8, 2, 4), spawn("wolf", 4, 2, 4), spawn("fox", 6, 2, 3), spawn("rabbit", 6, 2, 3)])
    biome_json("sylvaria_mushroom_grove", "3a1760", "55246e", "7b3fd0", "21ac8c", "a84ee6",
               ["giant_mushroom_grove", "trees_mushroom", "fallen_log", "mushroom_carpet", "flower_meadow", "hanging_pod",
                mc("brown_mushroom_normal"), mc("red_mushroom_normal")],
               [spawn("spider", 40, 1, 3), spawn("witch", 10, 1, 1), spawn("slime", 30, 1, 3)],
               [spawn("mooshroom", 8, 2, 4)], particle=("spore_blossom_air", 0.006))
    biome_json("sylvaria_crystal_highlands", "14285c", "244a7a", "3ad0e0", "46a878", "5fd0ee",
               ["crystal_spire_highlands", "trees_highlands", "crystal_patch", "flower_meadow", mc("patch_grass_forest")],
               [spawn("skeleton", 50, 1, 3), spawn("creeper", 30, 1, 2)],
               [spawn("goat", 8, 2, 3), spawn("rabbit", 6, 2, 3)], particle=("end_rod", 0.0007))
    biome_json("sylvaria_dead_grove", "24101f", "3a1a26", "5a1f3a", "4b4560", "6e0d1c",
               ["dead_tree", "fallen_log", "flower_red"],
               [spawn("zombie", 60, 2, 4), spawn("skeleton", 60, 2, 4), spawn("witch", 10, 1, 1), spawn("enderman", 10, 1, 2)],
               [], particle=("ash", 0.02), rain=False)

    keys = ["temperature", "humidity", "continentalness", "erosion", "weirdness", "depth", "offset"]
    w(D / "dimension/sylvaria_forest.json", {"type": sy("sylvaria_forest"), "generator": {
        "type": mc("noise"), "settings": sy("sylvaria"),
        "biome_source": {"type": mc("multi_noise"), "biomes": [
            {"biome": sy(n), "parameters": dict(zip(keys, [*c, 0.0, 0.0, 0.0, 0.0]))} for n, c in CLIMATE.items()]}}})

    for s in ("ancient_ruins", "dark_temple"):
        w(D / f"tags/worldgen/biome/has_structure/{s}.json", {"replace": False, "values": [sy(n) for n in CLIMATE]})

if __name__ == "__main__":
    dimension_type(); terrain(); features(); biomes()
