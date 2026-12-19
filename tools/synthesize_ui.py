"""ReDeck UI sounds. Run with Python 3 to rebuild six mono PCM cues."""
from math import cos, exp, pi, sin
from pathlib import Path
import random
import struct
import wave

OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"
RATE = 48000


def tone(t, hz, gain, rise, decay, bend=0, delay=0):
    """Soft attack and exponential damping. Times in milliseconds."""
    t -= delay
    if t <= 0:
        return 0
    env = (1 - exp(-t / rise)) ** 2 * exp(-t / decay)
    phase = hz * (t + bend * 11 * (1 - exp(-t / 11))) / 1000
    return gain * env * sin(2 * pi * phase)


def cue(name, length, peak, partials, air):
    rng = random.Random(526)
    # A little band-limited friction under each tone keeps small speakers articulate.
    noise = [0.] * 5
    gains = [1 - exp(-2 * pi * freq / RATE) for freq in (2320, 2320, 2320, 2320, 785)]
    samples = []
    for i in range(round(length * RATE / 1000)):
        t = 1000 * i / RATE
        x = rng.uniform(-1, 1)
        for j, g in enumerate(gains):
            noise[j] += (x - noise[j]) * g
            x = noise[j]
        grain = (noise[3] - noise[4]) * (1 - exp(-t / 2.8)) ** 2 * exp(-t / 11)
        value = sum(tone(t, *p) for p in partials) + 1.25 * air * grain
        # Ease the last few milliseconds to zero even on very short samples.
        samples.append(value * (.5 - .5 * cos(pi * min(1, (length - t) / 16))))
    scale = peak * 32767 / max(map(abs, samples))
    with wave.open(str(OUT / f"ui_{name}.wav"), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "PCM"))
        out.writeframes(struct.pack(f"<{len(samples)}h", *(round(x * scale) for x in samples)))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    # Slightly inharmonic for the most repeated actions. No pitched sequence.
    cue("move", 68, .377, [
        (493, 1, 2.1, 9, .07), (853, .60, 1.7, 6.1, .03),
        (1281, .20, 1.9, 4.7), (343, .48, 3.7, 10.8, .01, 1)
    ], 1.12)
    cue("snap", 98, .54, [
        (364, 1, 3.3, 13, -.12), (638, .73, 2.2, 8, -.06),
        (936, .39, 2, 7.3), (515, .49, 7, 16, -.11, 2)
    ], 1.28)
    # Opposite pitch contours and register distinguish forward from back.
    cue("confirm", 126, .479, [
        (587.33, 1, 3.2, 18, -.09), (293.66, .88, 3.8, 22, -.03),
        (880, .31, 6, 21, -.04, 5), (1174.7, .09, 2, 10)
    ], .8)
    cue("back", 110, .431, [
        (392, 1, 3.7, 17, .17), (588, .47, 3.2, 13, .12),
        (261.63, .74, 6, 19, .06, 2), (820, .22, 2.7, 7)
    ], .86)
    # Only the favorite has a clearly separated glint.
    cue("favorite", 184, .365, [
        (659.25, .87, 4, 24, -.018), (329.63, .84, 4.6, 27),
        (987.77, .43, 7, 26, -.02, 26), (1318.5, .12, 8, 22, 0, 27)
    ], .48)
    # One gently opening fifth, with no second strike.
    cue("launch", 214, .484, [
        (293.66, 1, 5, 36, -.07), (440, .80, 6, 34, -.05),
        (587.33, .48, 13, 42, -.04, 6), (880, .28, 17, 38, 0, 10),
        (1174.66, .08, 6, 18)
    ], .88)


if __name__ == "__main__":
    main()
