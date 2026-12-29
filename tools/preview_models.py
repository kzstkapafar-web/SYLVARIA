#!/usr/bin/env python3
"""Изометрический предпросмотр моделей без запуска игры. python3 tools/preview_models.py out.png [имена...]"""
import json, math, sys
from pathlib import Path
from PIL import Image, ImageDraw

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/sylvaria"
NAMES = ["sylvaria_flower_star", "sylvaria_flower_bell", "sylvaria_flower_spiky", "sylvaria_flower_cluster",
         "sylvaria_glow_mushroom_small", "sylvaria_glow_mushroom", "sylvaria_glow_mushroom_big", "sylvaria_glow_crystal",
         "sylvaria_glow_pod", "sylvaria_sapling", "sylvaria_altar", "portal_frame",
         "sylvaria_leaves", "sylvaria_grass_block_tuft_0", "sylvaria_dark_bricks_runed", "sylvaria_rune_floor"]
CACHE = {}

def texture(ref):
    if ref not in CACHE:
        im = Image.open(A / f"textures/{ref.split(':')[1]}.png").convert("RGBA")
        CACHE[ref] = im.crop((0, 0, im.width, im.width))
    return CACHE[ref]

def rotate(p, rot):
    if not rot: return p
    o, ang = rot["origin"], math.radians(rot["angle"])
    q = [p[i] - o[i] for i in range(3)]
    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[rot["axis"]]
    a, b = q[i], q[j]
    q[i], q[j] = a * math.cos(ang) - b * math.sin(ang), a * math.sin(ang) + b * math.cos(ang)
    if rot.get("rescale"):
        s = 1 / math.cos(ang); q[i] *= s; q[j] *= s
    return [q[k] + o[k] for k in range(3)]

def corners(face, f, t):
    x1, y1, z1, x2, y2, z2 = *f, *t
    return {"south": ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2), .82), "north": ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1), .82),
            "east": ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2), .64), "west": ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1), .64),
            "up": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), 1.0), "down": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), .5)}[face]

def render(name, size=360, scale=11.0):
    m = json.loads((A / f"models/block/{name}.json").read_text())
    if "elements" not in m: return Image.new("RGBA", (size, size))
    ss = 2; W = size * ss; s = scale * ss
    img = Image.new("RGBA", (W, W), (48, 46, 66, 255))
    zbuf = {}
    proj = lambda p: (W / 2 + ((p[0] - 8) - (p[2] - 8)) * .707 * s,
                      W * .76 - (p[1] * .82 - ((p[0] - 8) + (p[2] - 8)) * .40) * s,
                      (p[0] + p[2]) * .58 + p[1] * .57)
    quads = []
    for el in m["elements"]:
        for face, d in el["faces"].items():
            tex = texture(m["textures"][d["texture"][1:]]); tw = tex.width
            o, u, v, shade = corners(face, el["from"], el["to"])
            if "forge_data" in el: shade = 1.0
            u1, v1, u2, v2 = d.get("uv", [0, 0, 16, 16]); turn = d.get("rotation", 0)
            nu = max(1, min(32, round(math.dist(o, u) * 1.6))); nv = max(1, min(32, round(math.dist(o, v) * 1.6)))
            for i in range(nu):
                for j in range(nv):
                    a, b = (i + .5) / nu, (j + .5) / nv
                    a, b = {0: (a, b), 90: (b, 1 - a), 180: (1 - a, 1 - b), 270: (1 - b, a)}[turn]
                    c = tex.getpixel((min(tw - 1, int((u1 + (u2 - u1) * a) / 16 * tw)), min(tw - 1, int((v1 + (v2 - v1) * b) / 16 * tw))))
                    if c[3] < 40: continue
                    if "tintindex" in d: c = (c[0] * 63 // 255, c[1] * 163 // 255, c[2] * 122 // 255, 255)
                    pts = [proj(rotate([o[k] + (u[k] - o[k]) * x / nu + (v[k] - o[k]) * y / nv for k in range(3)], el.get("rotation")))
                           for x, y in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                    quads.append((sum(p[2] for p in pts) / 4, [(p[0], p[1]) for p in pts], tuple(int(x * shade) for x in c[:3]) + (255,)))
    dr = ImageDraw.Draw(img)
    for _, pts, col in sorted(quads, key=lambda q: q[0]): dr.polygon(pts, fill=col, outline=col)
    img = img.resize((size, size), Image.LANCZOS)
    ImageDraw.Draw(img).text((8, 8), name.replace("sylvaria_", ""), fill="white")
    return img

if __name__ == "__main__":
    names = sys.argv[2:] or NAMES
    cols = 4; rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * 360, rows * 360))
    for i, n in enumerate(names): sheet.paste(render(n, scale=10.0), ((i % cols) * 360, (i // cols) * 360))
    sheet.save(sys.argv[1] if len(sys.argv) > 1 else "models.png")
