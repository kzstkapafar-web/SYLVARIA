#!/usr/bin/env python3
"""Проверка связности ресурсов и данных мода. Запуск: python3 tools/validate.py"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
A, D = RES / "assets/sylvaria", RES / "data/sylvaria"
JAVA = ROOT / "src/main/java"
errors = []

def need(cond, msg):
    if not cond: errors.append(msg)

docs = {}
for p in RES.rglob("*.json"):
    try: docs[p] = json.loads(p.read_text(encoding="utf-8"))
    except Exception as e: errors.append(f"{p}: не читается JSON: {e}")

def walk(o):
    yield o
    if isinstance(o, dict):
        for v in o.values(): yield from walk(v)
    elif isinstance(o, list):
        for v in o: yield from walk(v)

blocks_src = (JAVA / "net/sylvariamod/block/ModBlocks.java").read_text(encoding="utf-8")
blocks = re.findall(r'(?:block|plant|pillar|branch|leafBlock|carpet|tall|BLOCKS\.register)\("([a-z_]+)"', blocks_src)
items_src = (JAVA / "net/sylvariamod/item/ModItems.java").read_text(encoding="utf-8")
items = re.findall(r'register\("([a-z_]+)"', items_src)
features = re.findall(r'register\("([a-z_]+)"', (JAVA / "net/sylvariamod/worldgen/ModFeatures.java").read_text(encoding="utf-8"))

# файлы прошлых версий ломают сборку, если новые просто скопированы поверх старых
STALE = ["worldgen/GiantMushroomFeature", "worldgen/GiantTreeFeature", "worldgen/CrystalSpireFeature", "worldgen/DeadTreeFeature",
         "client/renderer/BloodMoonSkyRenderer", "curse/PlayerCurseState", "block/ModBlockEntities", "block/SylvariaFlowerBlock",
         "block/SylvariaGlowMushroomBlock", "block/SylvariaHangingGrowthBlock", "block/entity/SylvariaGlowMushroomBlockEntity",
         "client/renderer/SylvariaGlowMushroomRenderer"]
for name in STALE:
    need(not (JAVA / f"net/sylvariamod/{name}.java").exists(), f"УДАЛИТЕ старый файл src/main/java/net/sylvariamod/{name}.java")

lang = {c: docs[A / f"lang/{c}.json"] for c in ("en_us", "ru_ru")}
need(set(lang["en_us"]) == set(lang["ru_ru"]), f"ключи локализации различаются: {set(lang['en_us']) ^ set(lang['ru_ru'])}")

for b in blocks:
    need((A / f"blockstates/{b}.json").exists(), f"нет blockstate: {b}")
    need(b.endswith("wall_sign") or (A / f"models/item/{b}.json").exists(), f"нет модели предмета: {b}")
    need(f"block.sylvaria.{b}" in lang["ru_ru"], f"нет перевода блока: {b}")
    need(b == "sylvaria_portal" or "_prison_" in b or (D / f"loot_table/blocks/{b}.json").exists(), f"нет лута: {b}")
for i in items:
    need((A / f"models/item/{i}.json").exists(), f"нет модели предмета: {i}")

# ссылки на модели и текстуры
for p, doc in docs.items():
    if A not in p.parents: continue
    for node in walk(doc):
        if not isinstance(node, dict): continue
        for k in ("model", "parent"):
            v = node.get(k)
            if isinstance(v, str) and v.startswith("sylvaria:"):
                need((A / f"models/{v[9:]}.json").exists(), f"{p.name}: нет модели {v}")
        tex = node.get("textures")
        if isinstance(tex, dict):
            for v in tex.values():
                if v.startswith("sylvaria:"):
                    need((A / f"textures/{v[9:]}.png").exists(), f"{p.name}: нет текстуры {v}")
    if "elements" in doc:
        for el in doc["elements"]:
            need(all(-16 <= c <= 32 for c in el["from"] + el["to"]), f"{p.name}: элемент вне допустимых границ")
            need(el.get("rotation", {}).get("angle", 0) in (-45, -22.5, 0, 22.5, 45), f"{p.name}: недопустимый угол")
            for f in el["faces"].values():
                need(f["texture"][1:] in doc["textures"], f"{p.name}: неизвестная переменная {f['texture']}")

# worldgen
def ids(sub): return {p.stem for p in (D / sub).glob("*.json")}
cfs, pfs, biomes, noises = ids("worldgen/configured_feature"), ids("worldgen/placed_feature"), ids("worldgen/biome"), ids("worldgen/noise")
for n in pfs:
    f = docs[D / f"worldgen/placed_feature/{n}.json"]["feature"]
    need(f.split(":")[1] in cfs, f"placed {n}: нет configured {f}")
for n in cfs:
    t = docs[D / f"worldgen/configured_feature/{n}.json"]["type"]
    need(not t.startswith("sylvaria:") or t[9:] in features, f"configured {n}: фича {t} не зарегистрирована")
for p, doc in docs.items():
    if D not in p.parents: continue
    for node in walk(doc):
        if isinstance(node, str) and node.startswith("sylvaria:sylvaria_") and "worldgen" in str(p) and "biome" not in node:
            name = node[9:]
            need(name in blocks or name in pfs or name in cfs or name in biomes, f"{p.name}: неизвестный id {node}")
        if isinstance(node, dict) and node.get("type") == "minecraft:noise" and str(node.get("noise", "")).startswith("sylvaria:"):
            need(node["noise"][9:] in noises, f"{p.name}: нет шума {node['noise']}")

# порядок фич должен быть непротиворечивым между биомами
edges = {}
for n in biomes:
    steps = docs[D / f"worldgen/biome/{n}.json"]["features"]
    need(len(steps) <= 11, f"{n}: больше 11 шагов")
    flat = [(i, f) for i, step in enumerate(steps) for f in step]
    for a, b in zip(flat, flat[1:]): edges.setdefault(a, set()).add(b)
    for _, f in flat:
        need(not f.startswith("sylvaria:") or f[9:] in pfs, f"{n}: нет placed feature {f}")
state = {}
def cyclic(v):
    state[v] = 1
    for u in edges.get(v, ()):
        if state.get(u) == 1 or (u not in state and cyclic(u)): return True
    state[v] = 2
    return False
need(not any(v not in state and cyclic(v) for v in list(edges)), "цикл в порядке фич биомов")

for e in docs[D / "dimension/sylvaria_forest.json"]["generator"]["biome_source"]["biomes"]:
    need(e["biome"][9:] in biomes, f"измерение: нет биома {e['biome']}")

# то, что компилируется, но роняет игру: пути к костям демона, частицы и текстуры из Java
mesh = JAVA / "net/sylvariamod/client/model/DemonMesh.java"
if mesh.exists():
    parent = {c: p for c, p in re.findall(r'PartDefinition (\w+) = (\w+)\.addOrReplaceChild', mesh.read_text(encoding="utf-8"))}
    for f in (JAVA / "net/sylvariamod/client/demon").glob("*.java"):
        for m in re.finditer(r'\b(?:handModel|model|root)((?:\s*\.getChild\("\w+"\))+)', f.read_text(encoding="utf-8")):
            path = ["root", *re.findall(r'"(\w+)"', m.group(1))]
            for up, down in zip(path, path[1:]):
                need(parent.get(down) == up, f"{f.name}: в скелете демона нет пути {'.'.join(path[1:])} (кость {down})")
particles = re.findall(r'register\("([a-z_]+)"', (JAVA / "net/sylvariamod/particle/ModParticles.java").read_text(encoding="utf-8"))
client = (JAVA / "net/sylvariamod/event/ClientSetup.java").read_text(encoding="utf-8")
for name in particles:
    p = A / f"particles/{name}.json"
    need(p.exists(), f"нет описания частицы {name}")
    if p.exists():
        for t in docs[p]["textures"]:
            need((A / f"textures/particle/{t.split(':')[1]}.png").exists(), f"частица {name}: нет текстуры {t}")
fields = re.findall(r'RegistryObject<SimpleParticleType> (\w+)', (JAVA / "net/sylvariamod/particle/ModParticles.java").read_text(encoding="utf-8"))
for field in fields:
    need(f"ModParticles.{field}.get()" in client, f"у частицы {field} нет клиентского провайдера - игра упадёт при запуске")
for f in (JAVA / "net/sylvariamod/client").rglob("*.java"):
    src = f.read_text(encoding="utf-8")
    for name in re.findall(r'\btexture\("([a-z_]+)"\)', src):
        need(any((A / f"textures/{d}/{name}.png").exists() for d in ("entity", "gui")), f"{f.name}: нет текстуры {name}")

print("\n".join(errors) if errors else f"OK: {len(docs)} JSON, {len(blocks)} блоков, {len(biomes)} биомов, {len(pfs)} расстановок фич")
sys.exit(1 if errors else 0)
