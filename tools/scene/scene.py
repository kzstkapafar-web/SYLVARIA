#!/usr/bin/env python3
"""3D-стенд Sylvaria: настоящий код генерации + настоящие модели и текстуры, снимки через OpenGL.

  python3 tools/scene/scene.py forest moon marsh crystal dead temple showroom
Нужны: JDK 21, moderngl (EGL), numpy, Pillow и git-клон misode/mcmeta (ветка *-assets) в MC_ASSETS.
Приближения: шум рельефа и правило поверхности повторены на Python; ванильная фича саженца не строится."""
import json, math, os, random, re, subprocess, sys, tempfile
from collections import defaultdict, deque
from pathlib import Path
import numpy as np
from PIL import Image
import moderngl

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
A = ROOT / "src/main/resources/assets/sylvaria"
D = ROOT / "src/main/resources/data/sylvaria"
MC = Path(os.environ.get("MC_ASSETS", ROOT.parent / "mcassets")) / "assets/minecraft"
OUT = Path(os.environ.get("SCENE_OUT", ROOT / "build/scene"))
BIOMES = {"forest": "sylvaria_forest", "moon": "sylvaria_moon_grove", "marsh": "sylvaria_marsh",
          "crystal": "sylvaria_crystal_highlands", "dead": "sylvaria_dead_grove", "temple": "sylvaria_forest"}
VANILLA = {"water", "gravel", "dead_bush", "chest", "moss_block", "cobweb", "bone_block"}
jload = lambda p: json.loads(p.read_text(encoding="utf-8"))

# ============================================================ стенд Java
def build_java():
    d = Path(tempfile.gettempdir()) / "sylvaria_sim"
    stubs = d / "stubs"; subprocess.run([sys.executable, HERE / "make_stubs.py", stubs], check=True)
    wg = ROOT / "src/main/java/net/sylvariamod/worldgen"
    src = list(stubs.rglob("*.java")) + [ROOT / "src/main/java/net/sylvariamod/prison/PrisonBuilder.java"] + [p for p in wg.glob("*.java") if p.name != "ModFeatures.java"] + [HERE / "Harness.java"]
    subprocess.run(["javac", "-nowarn", "-d", d / "bin", *src], check=True)
    return d / "bin"

# ============================================================ рельеф и расстановка
def vnoise(seed, x, z, wave):
    def h(i, j): return random.Random(seed * 1000003 + i * 73856093 + j * 19349663).random() * 2 - 1
    i, j = math.floor(x / wave), math.floor(z / wave); fx, fz = x / wave - i, z / wave - j
    fx, fz = fx * fx * (3 - 2 * fx), fz * fz * (3 - 2 * fz)
    a = h(i, j) + (h(i + 1, j) - h(i, j)) * fx; b = h(i, j + 1) + (h(i + 1, j + 1) - h(i, j + 1)) * fx
    return a + (b - a) * fz

def noise(name, x, z, seed):
    f = jload(D / f"worldgen/noise/{name}.json"); v = 0.0
    for o, amp in enumerate(f["amplitudes"]):
        v += amp * vnoise(seed + hash_name(name) + o, x, z, 2 ** (-f["firstOctave"] - o))
    return v / sum(f["amplitudes"]) * .8

def hash_name(n): return sum((i + 1) * ord(c) for i, c in enumerate(n)) * 31

def climate():
    dim = jload(D / "dimension/sylvaria_forest.json")
    return {e["biome"].split(":")[1]: e["parameters"] for e in dim["generator"]["biome_source"]["biomes"]}

def column(biome, x, z, seed, flat):
    if flat: return 68
    c = climate()[biome]
    cont = c["continentalness"] + .15 * noise("highlands", x, z, seed)
    groves = c["humidity"] + .1 * noise("groves", x, z, seed)
    s = .30 * noise("hills", x, z, seed) + .07 * noise("detail", x, z, seed) + 1.1 * max(0, cont - .15) \
        - 1.8 * max(0, .11 - abs(noise("rivers", x, z, seed)))
    m = min(1, max(0, 4 * (groves - .2)))
    low = -.12 + .085 * noise("detail", x * 2.2, z * 2.2, seed)
    return int(round(70 + 64 * (s * (1 - m) + low * m)))

def surface(biome, x, z, y, seed):
    p = vnoise(seed + 5, x, z, 11)
    if y < 62:
        return ("mire" if biome in ("sylvaria_marsh", "sylvaria_dead_grove") else "gravel" if p > .15 else "soil"), "soil"
    if biome == "sylvaria_crystal_highlands":
        return ("moonstone" if p > .25 else "mossy_moonstone" if p < -.35 else "grass_block"), "soil"
    if biome == "sylvaria_dead_grove": return "ash", "soil"
    if biome == "sylvaria_marsh" and p > 0: return "mire", "soil"
    return "grass_block", "soil"

def positions(mods, cx, cz, rnd):
    n = 1
    for m in mods:
        t = m["type"].split(":")[1]
        if t == "count": n *= m["count"]
        elif t == "rarity_filter": n = n if rnd.random() < 1 / m["chance"] else 0
        elif t == "noise_threshold_count": n *= m["below_noise"] if rnd.random() < .45 else m["above_noise"]
    hm = next((m["heightmap"] for m in mods if m["type"].endswith("heightmap")), "NONE")
    square = any(m["type"].endswith("in_square") for m in mods)
    water = any(m["type"].endswith("surface_water_depth_filter") for m in mods)
    for _ in range(n):
        yield cx * 16 + (rnd.randrange(16) if square else 0), cz * 16 + (rnd.randrange(16) if square else 0), hm, water

def generate(scene, size=96, seed=7):
    biome = BIOMES[scene]; flat = scene == "temple"; rnd = random.Random(seed * 31 + len(scene))
    job = [f"size {size}"]; heights = {}
    for x in range(size):
        for z in range(size):
            y = column(biome, x, z, seed, flat); heights[x, z] = y
            top, under = surface(biome, x, z, y, seed)
            job.append(f"col {x} {z} {y} {top} {under} 62")
    feats = [f for step in jload(D / f"worldgen/biome/{biome}.json")["features"] for f in step if f.startswith("sylvaria:")]
    if flat: feats = ["sylvaria:grand_temple", "sylvaria:smooth_slope", "sylvaria:ancient_cover"]
    n = size // 16
    for cx in range(n):
        for cz in range(n):
            for f in feats:
                pf = jload(D / f"worldgen/placed_feature/{f.split(':')[1]}.json")
                cf = jload(D / f"worldgen/configured_feature/{pf['feature'].split(':')[1]}.json")
                if not cf["type"].startswith("sylvaria:"): continue
                name = cf["type"].split(":")[1]
                if flat and name == "grand_temple":
                    if (cx, cz) == (n // 2, n // 2): job.append(f"run {name} {cx*16+8} {cz*16+4} OCEAN_FLOOR_WG")
                    continue
                for x, z, hm, dry in positions(pf["placement"], cx, cz, rnd):
                    if dry and heights[min(x, size - 1), min(z, size - 1)] < 62: continue
                    job.append(f"run {name} {x} {z} {hm}")
    tmp = Path(tempfile.gettempdir())
    (tmp / "job.txt").write_text("\n".join(job))
    r = subprocess.run(["java", "-cp", BIN, "Harness", tmp / "job.txt", tmp / "world.txt", str(seed)], check=True, capture_output=True, text=True)
    print(f"[{scene}] {r.stdout.strip()}")
    world = {}
    for line in (tmp / "world.txt").read_text().splitlines():
        a = line.split(); props = dict(p.split("=") for p in a[4:])
        name = a[3] if a[3] in VANILLA or a[3] == "portal_frame" else "sylvaria_" + a[3]
        world[int(a[0]), int(a[1]), int(a[2])] = (name, props)
    return world

# ============================================================ модели
def ref(r):
    ns, path = r.split(":") if ":" in r else ("minecraft", r)
    return (A if ns == "sylvaria" else MC), path

def load_model(r):
    base, path = ref(r); m = jload(base / f"models/{path}.json")
    parent = load_model(m["parent"]) if "parent" in m and "builtin" not in m["parent"] else {"textures": {}, "elements": []}
    return {"textures": {**parent["textures"], **m.get("textures", {})}, "elements": m.get("elements", parent["elements"])}

DEFAULTS = {"waterlogged": "false", "axis": "y", "half": "lower", "tip": "true", "size": "0", "type": "bottom",
            "facing": "north", "shape": "straight", "fruit": "0", "active": "false"}

def variant_models(name, props, h):
    props = {**DEFAULTS, **({"half": "bottom", "up": "true"} if "stairs" in name or "wall" in name else {}), **props}
    if name == "sylvaria_portal": props["axis"] = "x"
    state = jload(A / f"blockstates/{name}.json")
    pick = lambda v: v[h % len(v)] if isinstance(v, list) else v
    if "multipart" in state:
        for part in state["multipart"]:
            if all(props.get(k, "false" if k != "up" else "true") == w for k, w in part.get("when", {}).items()):
                yield pick(part["apply"])
        return
    for key, v in state["variants"].items():
        if all(props.get(k) == w for k, w in (p.split("=") for p in key.split(",") if p)):
            yield pick(v); return

FACE_DIR = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}

def corners(face, f, t):
    x1, y1, z1, x2, y2, z2 = *f, *t
    return {"south": ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2), .8), "north": ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1), .8),
            "east": ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2), .62), "west": ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1), .62),
            "up": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), 1.0), "down": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), .5)}[face]

def auto_uv(face, f, t):
    x1, y1, z1, x2, y2, z2 = *f, *t
    return {"north": [16 - x2, 16 - y2, 16 - x1, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1], "west": [z1, 16 - y2, z2, 16 - y1],
            "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1], "up": [x1, z1, x2, z2], "down": [x1, 16 - z2, x2, 16 - z1]}[face]

def spin(p, x, y):
    px, py, pz = p
    for _ in range(x // 90): py, pz = pz, 16 - py
    for _ in range(y // 90): px, pz = 16 - pz, px
    return px, py, pz

class Atlas:
    def __init__(self):
        self.img = Image.new("RGBA", (2048, 2048)); self.slots = {}; self.x = self.y = self.row = 0
    def slot(self, r):
        if r not in self.slots:
            base, path = ref(r); p = base / f"textures/{path}.png"
            im = Image.open(p).convert("RGBA") if p.exists() else Image.new("RGBA", (16, 16), (90, 80, 90, 255))
            im = im.crop((0, 0, im.width, min(im.width, im.height)))
            if self.x + im.width > 2048: self.x, self.y, self.row = 0, self.y + self.row, 0
            self.img.paste(im, (self.x, self.y)); self.slots[r] = (self.x, self.y, im.width, im.height)
            self.x += im.width; self.row = max(self.row, im.height)
        return self.slots[r]

ATLAS, CACHE = Atlas(), {}

def quads(name, props, h):
    key = (name, tuple(sorted(props.items())), h % 16)
    if key in CACHE: return CACHE[key]
    out = []
    if name in VANILLA:
        models = [{"model": {"gravel": "minecraft:block/gravel", "dead_bush": "minecraft:block/dead_bush",
                             "moss_block": "minecraft:block/moss_block", "cobweb": "minecraft:block/cobweb",
                             "bone_block": "minecraft:block/bone_block"}.get(name)}]
        if name == "chest":
            models = []
            out += box_quads([1, 0, 1], [15, 14, 15], "sylvaria:block/sylvaria_planks")
    else:
        models = list(variant_models(name, props, h % 16))
    for v in models:
        m = load_model(v["model"]); vx, vy = v.get("x", 0), v.get("y", 0)
        for el in m["elements"]:
            rot = el.get("rotation"); glow = "forge_data" in el or "neoforge_data" in el
            for face, d in el["faces"].items():
                t = d["texture"]
                while t.startswith("#"): t = m["textures"][t[1:]]
                o, u, vv, shade = corners(face, el["from"], el["to"])
                pts = [o, u, tuple(u[i] + vv[i] - o[i] for i in range(3)), vv]
                if rot:
                    org, ang = rot["origin"], math.radians(rot["angle"]); i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[rot["axis"]]
                    s = 1 / math.cos(ang) if rot.get("rescale") else 1
                    new = []
                    for p in pts:
                        q = [p[k] - org[k] for k in range(3)]; a, b = q[i], q[j]
                        q[i], q[j] = (a * math.cos(ang) - b * math.sin(ang)) * s, (a * math.sin(ang) + b * math.cos(ang)) * s
                        new.append(tuple(q[k] + org[k] for k in range(3)))
                    pts = new
                pts = [spin(p, vx, vy) for p in pts]
                u1, v1, u2, v2 = d.get("uv") or auto_uv(face, el["from"], el["to"])
                uvs = [(u1, v1), (u2, v1), (u2, v2), (u1, v2)]
                turn = d.get("rotation", 0) // 90; uvs = uvs[-turn:] + uvs[:-turn] if turn else uvs
                ax, ay, aw, ah = ATLAS.slot(t)
                uvs = [((ax + min(max(a, .02), 15.98) / 16 * aw) / 2048, (ay + min(max(b, .02), 15.98) / 16 * ah) / 2048) for a, b in uvs]
                direction = tuple(int(round(c)) for c in np.subtract(spin(np.add(FACE_DIR[face], 0) * 8 + 8, vx, vy), 8) / 8)
                cull = None
                if "cullface" in d:
                    cull = tuple(int(round(c)) for c in np.subtract(spin(np.array(FACE_DIR[d["cullface"]]) * 8 + 8, vx, vy), 8) / 8)
                out.append((np.array(pts) / 16, uvs, shade if el.get("shade", True) else 1.0, glow, "tintindex" in d, cull, direction))
    CACHE[key] = out
    return out

def box_quads(f, t, tex):
    ax, ay, aw, ah = ATLAS.slot(tex); out = []
    for face in FACE_DIR:
        o, u, v, shade = corners(face, f, t); pts = [o, u, tuple(u[i] + v[i] - o[i] for i in range(3)), v]
        uvs = [((ax + a * aw) / 2048, (ay + b * ah) / 2048) for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
        out.append((np.array(pts) / 16, uvs, shade, False, False, None, FACE_DIR[face]))
    return out

OPAQUE = {"sylvaria_" + n for n in ("soil", "ash", "mire", "moonstone", "mossy_moonstone", "log", "wood", "moon_log", "withered_log",
    "stripped_log", "planks", "dark_bricks", "dark_bricks_runed", "temple_pillar", "temple_stone_cracked", "rune_floor",
    "crystal_block", "grass_block", "prison_bricks", "prison_bricks_cracked", "prison_bricks_mossy", "prison_tiles",
    "prison_pillar", "prison_rune", "prison_gate", "prison_seal", "orange_planks", "orange_log", "orange_wood", "stripped_orange_log",
    "stripped_orange_wood")} | {"gravel"}
LIGHT = {"leaves": 6, "blossom_leaves": 9, "marsh_leaves": 4, "crystal_spike": 11, "violet_spike": 11, "glow_crystal": 9,
         "crystal_block": 12, "altar": 9, "lily": 8, "tall_bloom": 11, "willow_strand": 5, "rune_floor": 8, "dark_bricks_runed": 5,
         "glow_pod": 10, "orange_leaves": 6, "prison_rune": 10, "prison_pillar": 4, "prison_brazier": 14, "prison_shackle": 9, "prison_seal": 5, "flower_star": 7, "flower_bell": 7, "flower_spiky": 7, "flower_cluster": 7, "sapling": 4, "reeds": 3}

def light_map(world):
    light, q = {}, deque()
    for p, (n, _) in world.items():
        l = LIGHT.get(n.replace("sylvaria_", "", 1), 0)
        if l: light[p] = l; q.append(p)
    while q:
        p = q.popleft(); l = light[p] - 1
        if l <= 0: continue
        for d in FACE_DIR.values():
            n = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            if light.get(n, 0) < l and world.get(n, ("",))[0] not in OPAQUE: light[n] = l; q.append(n)
    return light

def mesh(world, grass, water):
    light = light_map(world); solid, clear = [], []
    roof = defaultdict(int)
    for (x, y, z), (n, _) in world.items():
        if n in OPAQUE or "leaves" in n: roof[x, z] = max(roof[x, z], y)
    for p, (name, props) in world.items():
        x, y, z = p
        if name == "water":
            if world.get((x, y + 1, z), ("",))[0] != "water":
                ax, ay, _, _ = ATLAS.slot("sylvaria:block/sylvaria_moss_carpet"); uv = ((ax + 8) / 2048, (ay + 8) / 2048)
                for i in (0, 1, 2, 0, 2, 3):
                    c = ((0, 0), (1, 0), (1, 1), (0, 1))[i]
                    clear.append((x + c[0], y + .88, z + c[1], *uv, water[0] * .8, water[1] * .8, water[2] * .9, .72))
            continue
        h = (x * 73856093 ^ y * 19349663 ^ z * 83492791) >> 3
        for pts, uvs, shade, glow, tint, cull, direction in quads(name, props, h):
            if cull:
                nb = (x + cull[0], y + cull[1], z + cull[2])
                if world.get(nb, ("",))[0] in OPAQUE or nb[1] < y - 0 and cull == (0, -1, 0): continue
            nb = (x + direction[0], y + direction[1], z + direction[2])
            bl = max(light.get(nb, 0), light.get(p, 0)) / 15
            sky = .72 if roof.get((nb[0], nb[2]), 0) > nb[1] else 1.0
            k = 1.0 if glow else shade * (.56 * sky + .6 * bl)
            col = [k, k, k]
            if tint: col = [c * g for c, g in zip(col, grass)]
            dst = clear if "portal" in name else solid
            for i in (0, 1, 2, 0, 2, 3):
                dst.append((x + pts[i][0], y + pts[i][1], z + pts[i][2], *uvs[i], *col, 1.0))
    return np.array(solid, "f4"), np.array(clear or np.zeros((0, 9)), "f4")

# ============================================================ рендер
VS = """#version 330
in vec3 p; in vec2 t; in vec4 c; uniform mat4 m; uniform vec3 eye; out vec2 uv; out vec4 col; out float dist;
void main(){ gl_Position=m*vec4(p,1); uv=t; col=c; dist=length(p-eye); }"""
FS = """#version 330
in vec2 uv; in vec4 col; in float dist; uniform sampler2D a; uniform vec3 fog; uniform float far; out vec4 o;
void main(){ vec4 x=texture(a,uv); if(x.a<0.1) discard; vec3 c=x.rgb*col.rgb;
  o=vec4(mix(c,fog,clamp((dist-far*0.45)/(far*0.75),0.0,1.0)), x.a*col.a); }"""
SKY_VS = "#version 330\nin vec2 p; out float h; void main(){ gl_Position=vec4(p,0.999,1); h=p.y*0.5+0.5; }"
SKY_FS = "#version 330\nin float h; uniform vec3 zen; uniform vec3 hor; out vec4 o; void main(){ o=vec4(mix(hor,zen,smoothstep(0.45,1.0,h)),1); }"

def palette(biome):
    if biome == "prison": return [(.008, .012, .03), (.015, .022, .045)]
    src = (ROOT / "src/main/java/net/sylvariamod/client/SylvariaAtmosphere.java").read_text()
    names = {"sylvaria_forest": "ANCIENT", "sylvaria_moon_grove": "MOON", "sylvaria_marsh": "MARSH",
             "sylvaria_crystal_highlands": "CRYSTAL", "sylvaria_dead_grove": "WITHERED"}
    z, h = re.search(names[biome] + r" = of\(0x(\w{6}), 0x(\w{6})", src).groups()
    return [tuple(int(c[i:i + 2], 16) / 255 for i in (0, 2, 4)) for c in (z, h)]

def look(eye, target, fov, aspect, far=600):
    f = np.subtract(target, eye).astype(float); f /= np.linalg.norm(f)
    s = np.cross(f, (0, 1, 0)); s /= np.linalg.norm(s); u = np.cross(s, f)
    v = np.identity(4); v[0, :3], v[1, :3], v[2, :3] = s, u, -f; v[:3, 3] = -v[:3, :3] @ np.array(eye, float)
    t = 1 / math.tan(math.radians(fov) / 2); n = .1
    p = np.array([[t / aspect, 0, 0, 0], [0, t, 0, 0], [0, 0, (far + n) / (n - far), 2 * far * n / (n - far)], [0, 0, -1, 0]])
    return (p @ v).T.astype("f4").tobytes()

def render(world, biome, shots, size=(1600, 900)):
    b = jload(D / f"worldgen/biome/{biome}.json")["effects"]
    rgb = lambda v: ((v >> 16 & 255) / 255, (v >> 8 & 255) / 255, (v & 255) / 255)
    solid, clear = mesh(world, rgb(b.get("grass_color", 0x3fa37a)), rgb(b["water_color"]))
    zen, hor = palette(biome)
    ctx = moderngl.create_standalone_context(backend="egl")
    W, H = size[0] * 2, size[1] * 2
    fbo = ctx.framebuffer([ctx.texture((W, H), 4)], ctx.depth_renderbuffer((W, H))); fbo.use(); ctx.depth_func = "<="
    tex = ctx.texture((2048, 2048), 4, ATLAS.img.tobytes()); tex.filter = (moderngl.NEAREST, moderngl.NEAREST); tex.use()
    prog = ctx.program(vertex_shader=VS, fragment_shader=FS); sky = ctx.program(vertex_shader=SKY_VS, fragment_shader=SKY_FS)
    quad = ctx.buffer(np.array([-1, -1, 3, -1, -1, 3], "f4").tobytes()); sky_vao = ctx.vertex_array(sky, [(quad, "2f", "p")])
    vaos = [ctx.vertex_array(prog, [(ctx.buffer(d.tobytes()), "3f 2f 4f", "p", "t", "c")]) if len(d) else None for d in (solid, clear)]
    images = []
    for eye, target, fov, far in shots:
        ctx.clear(); ctx.disable(moderngl.DEPTH_TEST | moderngl.BLEND)
        sky["zen"], sky["hor"] = zen, hor; sky_vao.render()
        ctx.enable(moderngl.DEPTH_TEST)
        prog["m"].write(look(eye, target, fov, W / H)); prog["eye"] = tuple(eye); prog["fog"] = hor; prog["far"] = far
        vaos[0].render()
        if vaos[1]: ctx.enable(moderngl.BLEND); vaos[1].render()
        images.append(Image.frombytes("RGBA", (W, H), fbo.read(components=4)).transpose(Image.FLIP_TOP_BOTTOM).resize(size, Image.LANCZOS))
    print(f"   треугольников: {(len(solid) + len(clear)) // 3}")
    ctx.release()
    return images

def shots_for(world, scene):
    def top(x, z): return max((y for (a, y, b), (n, _) in world.items() if a == x and b == z and n in OPAQUE), default=64)
    if scene == "temple":
        cx, cz = 56, 52; y = world_altar(world)
        ax, ay, az = y
        return {"outside": ((ax + 22, ay + 12, az + 30), (ax, ay + 3, az), 62, 200),
                "inside": ((ax + .5, ay + 1.7, az + 3.4), (ax + .5, ay + .9, az), 80, 60)}
    g = top(40, 8) + 1
    for (x, z) in [(48, 20), (40, 14), (56, 24), (30, 30), (64, 30), (48, 40)]:
        t = top(x, z)
        if t >= 62 and all(world.get((x, t + i, z), ("",))[0] in ("",) for i in (1, 2)):
            eye = (x + .5, t + 2.6, z + .5); break
    else: eye = (48.5, g + 6, 12.5)
    return {"aerial": ((-8, 118, -8), (52, 66, 52), 55, 230), "ground": (eye, (60, eye[1] - .5, 72), 75, 110)}

def world_altar(world):
    return next(p for p, (n, _) in world.items() if n == "sylvaria_altar")

def showroom():
    names = sorted(p.stem for p in (A / "blockstates").glob("*.json") if p.stem != "sylvaria_portal") + ["sylvaria_portal"]
    world = {}; cols = 10
    for x in range(-1, cols * 3):
        for z in range(-1, (len(names) // cols + 1) * 3 + 1): world[x, 60, z] = ("sylvaria_dark_bricks", {})
    for i, n in enumerate(names):
        p = (i % cols * 3, 61, i // cols * 3)
        world[p] = (n, {"north": "true", "up": "true", "east": "true"} if "branch" in n else {})
        if n in ("sylvaria_reeds", "sylvaria_tall_bloom"): world[p[0], 62, p[2]] = (n, {"half": "upper"})
    return world, names

# ============================================================ апельсиновая сцена
def orange_scene():
    size = 48
    job = [f"size {size}"] + [f"col {x} {z} 64 grass_block soil 62" for x in range(size) for z in range(size)]
    job += ["run orange_tree 24 20 OCEAN_FLOOR", "run ancient_tree 44 18 OCEAN_FLOOR", "run orange_tree 6 8 OCEAN_FLOOR",
            "run ancient_cover 0 0 NONE", "run ancient_cover 16 16 NONE", "run ancient_cover 32 0 NONE", "run ancient_cover 0 32 NONE"]
    tmp = Path(tempfile.gettempdir()); (tmp / "job.txt").write_text("\n".join(job))
    r = subprocess.run(["java", "-cp", BIN, "Harness", tmp / "job.txt", tmp / "world.txt", "11"], check=True, capture_output=True, text=True)
    print(f"[orange] {r.stdout.strip()}")
    world = {}
    for line in (tmp / "world.txt").read_text().splitlines():
        a = line.split(); name = a[3] if a[3] in VANILLA else "sylvaria_" + a[3]
        world[int(a[0]), int(a[1]), int(a[2])] = (name, dict(p.split("=") for p in a[4:]))
    def put(x, y, z, name, **props): world[x, y, z] = ("sylvaria_orange_" + name, props)
    # павильон из всего набора: стена с дверью и люками, забор с калиткой, лестница
    for x in range(14, 23):
        for y in range(65, 69):
            world.pop((x, y, 29), None)
            if x in (14, 22): put(x, y, 29, "log", axis="y")
            elif y == 68: put(x, y, 29, "slab", type="bottom")
            elif not (x == 18 and y < 67) and not (x in (16, 20) and y == 66): put(x, y, 29, "planks")
    for half, y in (("lower", 65), ("upper", 66)): put(18, y, 29, "door", facing="north", half=half, hinge="left", open="false")
    for x in (16, 20): put(x, 66, 29, "trapdoor", facing="south", half="bottom", open="true")
    for x in (20, 21): put(x, 65, 30, "stairs", facing="north", half="bottom", shape="straight")
    for x in range(23, 32):
        world.pop((x, 65, 30), None)
        if x == 27: put(x, 65, 30, "fence_gate", facing="south", open="false", in_wall="false")
        else: put(x, 65, 30, "fence", east="true", west="true")
    for i, n in enumerate(("stripped_log", "stripped_wood")):
        world[12 - i * 2, 65, 30] = (f"sylvaria_stripped_orange_{n.split('_')[1]}", {})
    shots = {"tree": ((31, 71, 37), (22.5, 68, 22), 58, 120), "compare": ((34, 72, 58), (34, 70, 19), 56, 160),
             "close": ((24, 66.5, 36), (24, 70.5, 20), 62, 90), "set": ((18.5, 67, 35.5), (18.5, 66.4, 29), 55, 90),
             "fruit": ((27, 70, 29.5), (23, 72, 22), 52, 50)}
    return world, shots

def prison_scene():
    """Настоящий построитель темницы из мода и несколько точек обзора внутри."""
    tmp = Path(tempfile.gettempdir()); (tmp / "job.txt").write_text("size 128\nprison")
    r = subprocess.run(["java", "-cp", BIN, "Harness", tmp / "job.txt", tmp / "world.txt", "1"], check=True, capture_output=True, text=True)
    print(f"[prison] {r.stdout.strip()}")
    world = {}
    for line in (tmp / "world.txt").read_text().splitlines():
        a = line.split(); name = a[3] if a[3] in VANILLA or a[3] == "portal_frame" else "sylvaria_" + a[3]
        world[int(a[0]), int(a[1]) - 64, int(a[2])] = (name, dict(p.split("=") for p in a[4:]))
    return world, {"hall": ((0.5, 7.5, 32.5), (0, 8, 56), 85, 120), "pillars": ((-9, 4, 42), (6, 9, 58), 80, 100),
                   "corridor": ((0.5, 3.2, 12.5), (0, 2.6, 30), 80, 60), "gate": ((3, 4, 62), (0, 4, 78), 75, 60),
                   "chains": ((0.5, 14, 40), (0, 6, 57), 70, 100)}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True); BIN = build_java()
    for scene in sys.argv[1:] or ["forest", "moon", "marsh", "crystal", "dead", "temple", "showroom"]:
        if scene == "showroom":
            world, names = showroom()
            img = render(world, "sylvaria_forest", [((13.5, 70.5, 22), (13.5, 60, 6.5), 56, 400)])[0]
            img.save(OUT / "showroom.png"); continue
        if scene == "prison":
            world, shots = prison_scene()
            biome = "prison"
        elif scene == "orange":
            world, shots = orange_scene()
            biome = "sylvaria_forest"
        else:
            world = generate(scene)
            shots = shots_for(world, scene); biome = BIOMES[scene]
        for name, img in zip(shots, render(world, biome, list(shots.values()))):
            img.save(OUT / f"{scene}_{name}.png")
