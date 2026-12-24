#!/usr/bin/env python3
"""Грубый изометрический предпросмотр моделей без запуска игры. python3 tools/preview_models.py out.png"""
import json, math, sys
from pathlib import Path
from PIL import Image, ImageDraw

A = Path(__file__).resolve().parent.parent / "src/main/resources/assets/sylvaria"
NAMES = ["sylvaria_glow_mushroom_small", "sylvaria_glow_mushroom", "sylvaria_glow_mushroom_big", "sylvaria_glow_crystal",
         "sylvaria_glow_pod", "sylvaria_altar", "sylvaria_flower_star", "portal_frame"]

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
    return {"south": ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2), .8), "north": ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1), .8),
            "east": ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2), .65), "west": ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1), .65),
            "up": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2), 1.0), "down": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1), .5)}[face]

def render(name, size=300, s=11):
    m = json.loads((A / f"models/block/{name}.json").read_text())
    quads = []
    proj = lambda p: (size / 2 + ((p[0] - 8) - (p[2] - 8)) * .707 * s,
                      size * .72 - (p[1] * .82 - ((p[0] - 8) + (p[2] - 8)) * .40) * s)
    depth = lambda p: p[0] + p[2] + p[1] * .8
    for order, el in enumerate(m["elements"]):
        for face, d in el["faces"].items():
            tex = Image.open(A / f"textures/{m['textures'][d['texture'][1:]].split(':')[1]}.png").convert("RGBA")
            o, u, v, shade = corners(face, el["from"], el["to"])
            if "forge_data" in el: shade = 1.0
            nu = max(1, round(math.dist(o, u))); nv = max(1, round(math.dist(o, v)))
            for i in range(nu):
                for j in range(nv):
                    c = tex.getpixel((min(15, int((i + .5) / nu * min(nu, 16))) % 16, min(15, int((j + .5) / nv * min(nv, 16)))))
                    if c[3] == 0: continue
                    pts = []
                    for a, b in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)):
                        p = [o[k] + (u[k] - o[k]) * a / nu + (v[k] - o[k]) * b / nv for k in range(3)]
                        pts.append(rotate(p, el.get("rotation")))
                    col = tuple(int(x * shade) for x in c[:3]) + (255,)
                    quads.append((sum(map(depth, pts)) / 4, order, [proj(p) for p in pts], col))
    img = Image.new("RGBA", (size, size), (70, 74, 90, 255)); dr = ImageDraw.Draw(img)
    for _, _, pts, col in sorted(quads, key=lambda q: (q[0], q[1])): dr.polygon(pts, fill=col)
    dr.text((6, 6), name.replace("sylvaria_", ""), fill="white")
    return img

if __name__ == "__main__":
    sheet = Image.new("RGBA", (1200, 600))
    for i, n in enumerate(NAMES): sheet.paste(render(n), ((i % 4) * 300, (i // 4) * 300))
    sheet.save(sys.argv[1] if len(sys.argv) > 1 else "models.png")
