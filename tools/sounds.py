#!/usr/bin/env python3
"""Собственные звуки демона: синтез на numpy, кодирование в OGG через ffmpeg. python3 tools/sounds.py"""
import json, subprocess
from pathlib import Path
import numpy as np

A = Path(__file__).resolve().parents[1] / "src/main/resources/assets/sylvaria"
R = 44100
rng = np.random.RandomState(7)

def t(sec): return np.arange(int(R * sec)) / R

def noise(n, low, high):
    """Шум в полосе частот (Гц)."""
    spec = np.fft.rfft(rng.randn(n)); f = np.fft.rfftfreq(n, 1 / R)
    spec *= 1 / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4)
    x = np.fft.irfft(spec, n); return x / np.abs(x).max()

def tone(freq, x):
    phase = np.cumsum(np.broadcast_to(freq, x.shape)) / R * 2 * np.pi
    return np.sin(phase)

def growl(x, base, depth=.6, rough=31):
    f = base * (1 + .04 * np.sin(2 * np.pi * 5.3 * x) + .05 * noise(len(x), 1, 14))
    phase = np.cumsum(f) / R
    saw = 2 * (phase % 1) - 1
    am = 1 - depth * (.5 + .5 * np.sin(2 * np.pi * rough * x + 2 * noise(len(x), 2, 30)))
    return (saw * .6 + tone(f * .5, x) * .6 + noise(len(x), 80, 900) * .35) * am

def env(x, attack, release):
    return np.clip(x / attack, 0, 1) * np.clip((x[-1] - x) / release, 0, 1)

def echo(y, delay=.11, gain=.38, n=4):
    out = np.zeros(len(y) + int(R * delay * n)); out[:len(y)] += y
    for k in range(1, n + 1):
        d = int(R * delay * k); out[d:d + len(y)] += y * gain ** k
    return out

def sounds():
    x = t(3.0)   # превращение: нарастающий гул, треск и рык
    swell = (x / 3) ** 2
    yield "transform", echo((tone(38 + 40 * swell, x) * .9 + noise(len(x), 40, 260) * .8) * (.25 + swell)
                            * env(x, .2, .5) + growl(x, 62 + 30 * swell) * np.clip((x - 1.7) * 2, 0, 1) * env(x, .1, .4)
                            + noise(len(x), 1500, 6000) * (noise(len(x), 3, 25) > .45) * .25 * swell)
    x = t(1.4)
    yield "revert", echo((growl(x, 90 - 45 * x) * .6 + noise(len(x), 200, 2500) * .5) * env(x, .02, 1.1))
    x = t(2.0)
    yield "roar", echo((growl(x, 105 - 28 * x, .7, 27) * 1.0 + growl(x, 158 - 40 * x, .5, 43) * .5
                        + noise(len(x), 500, 3500) * .35) * env(x, .09, .7), .14, .45)
    x = t(.55)
    yield "flap", noise(len(x), 60, 700) * np.sin(np.pi * np.clip(x / .55, 0, 1)) ** 3 + tone(55 - 30 * x, x) * np.exp(-x * 7) * .5
    x = t(.8)
    yield "dash", echo(noise(len(x), 150, 1800) * np.sin(np.pi * x / .8) ** 2 + growl(x, 130 - 70 * x) * env(x, .02, .5) * .6, .07, .3, 3)
    x = t(1.1)
    cracks = sum(noise(len(x), 700, 5000) * np.exp(-np.clip(x - s, 0, None) * 28) * (x >= s) for s in (0, .1, .19, .31, .42, .55))
    yield "spikes", echo(cracks * .6 + tone(70 - 35 * x, x) * np.exp(-x * 3) + noise(len(x), 30, 200) * env(x, .01, .9))
    x = t(.45)
    yield "step", tone(62 - 55 * x, x) * np.exp(-x * 11) + noise(len(x), 40, 420) * np.exp(-x * 16) * .7
    x = t(.95)
    beat = lambda s, a: a * tone(52, x) * np.exp(-np.clip(x - s, 0, None) * 16) * np.clip((x - s) / .012, 0, 1)
    yield "heartbeat", beat(.02, 1.0) + beat(.3, .7)
    x = t(.4)
    yield "claw", noise(len(x), 1800, 7000) * np.exp(-((x - .1) / .06) ** 2) + noise(len(x), 100, 700) * np.exp(-np.clip(x - .14, 0, None) * 22) * (x > .14)

def main():
    out = A / "sounds/demon"; out.mkdir(parents=True, exist_ok=True); table = {}
    for name, y in sounds():
        y = np.tanh(y / np.abs(y).max() * 1.8); y = (y / np.abs(y).max() * .92).astype("float32")
        fade = int(R * .02); y[-fade:] *= np.linspace(1, 0, fade)
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(R), "-ac", "1", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "4", "-fflags", "+bitexact", str(out / f"{name}.ogg")], input=y.tobytes(), check=True)
        table[f"demon.{name}"] = {"subtitle": f"subtitles.sylvaria.demon.{name}", "sounds": [{"name": f"sylvaria:demon/{name}"}]}
    (A / "sounds.json").write_text(json.dumps(table, indent=2) + "\n")

if __name__ == "__main__":
    main()
