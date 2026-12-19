"""Rebuild ReDeck's original UI cues with the Python standard library."""
from math import exp, pi, sin, tanh
from pathlib import Path
import random
import struct
import wave

OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"
RATE = 48000


def knock(t, pitch, color, rng):
    # A short impact, an off-axis second contact and a damped wooden body.
    if t < 0:
        return 0
    phase = 2 * pi * pitch * (t + .0014 * (1 - exp(-t * 400)))
    body = sin(phase) * exp(-t * 95) + .48 * sin(phase * 2.73) * exp(-t * 170)
    grain = rng.uniform(-1, 1) * color * exp(-t * 480)
    return (body + grain) * (1 - exp(-t * 8000))


def bell(t, pitch):
    if t < 0:
        return 0
    phase = 2 * pi * pitch * t
    return (sin(phase) + .23 * sin(phase * 2.01)) * (1 - exp(-t * 500)) * exp(-t * 28)


def cue(name, pitch, double, notes, level):
    rng = random.Random(731)
    samples = []
    length = .081 if not notes else notes[-1][0] + .18
    for i in range(int(length * RATE)):
        t = i / RATE
        x = knock(t, pitch, .95, rng)
        if double:
            x += knock(t - .016, pitch * 1.46, 1.3, rng) * .83
        x += sum(gain * bell(t - start, note) for start, note, gain in notes)
        samples.append(tanh(x) * min(1, (length - t) / .012))
    gain = level * 32767 / max(map(abs, samples))
    with wave.open(str(OUT / f"ui_{name}.wav"), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "PCM"))
        out.writeframes(struct.pack(f"<{len(samples)}h", *(round(x * gain) for x in samples)))


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    cue("move", 636, False, [], .64)
    cue("snap", 470, True, [], .82)
    cue("confirm", 510, False, [(.004, 784, .42), (.038, 1175, .28)], .75)
    cue("back", 396, False, [(.006, 587, .41), (.035, 392, .30)], .72)
    cue("favorite", 705, False, [(.001, 988, .35), (.05, 1319, .36), (.092, 1568, .26)], .70)
    cue("launch", 335, True, [(.006, 392, .46), (.031, 587, .43), (.064, 784, .36)], .84)
