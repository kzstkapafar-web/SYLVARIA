#!/usr/bin/env python3
"""Ищет опечатки без библиотек Minecraft: все нераспознанные переменные и методы в коде мода."""
import collections, re, subprocess, sys, tempfile
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
files = sorted(str(p) for p in (ROOT / "src/main/java").rglob("*.java"))
out = subprocess.run(["javac", "-proc:none", "-Xmaxerrs", "100000", "-d", tempfile.mkdtemp(), *files],
                     capture_output=True, text=True).stderr
found = collections.defaultdict(set)
for block in re.split(r"\n(?=\S+\.java:\d+: )", out):
    m = re.search(r"symbol:\s+(variable|method) (\w+)", block)
    w = re.match(r"(\S+\.java):(\d+)", block)
    if not m or not w: continue
    name = m.group(2)
    if name[0].isupper(): continue                    # классы и константы внешних библиотек
    found[Path(w.group(1)).stem].add(name)
for cls, names in sorted(found.items()):
    print(cls, sorted(names))
