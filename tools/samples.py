"""Regenerate three original short sound effects. No external assets."""
import math
import random
import struct
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "examples" / "porcelain"


def sample(name, frequency, duration, noise):
    rng = random.Random(47)
    rate = 24000
    frames = bytearray()
    for i in range(int(rate * duration)):
        t = i / rate
        envelope = min(1, i / 24) * math.exp(-7 * t / duration)
        tone = math.sin(2 * math.pi * frequency * t)
        value = (1 - noise) * tone + noise * rng.uniform(-1, 1)
        frames += struct.pack("<h", round(17000 * envelope * value))
    with wave.open(str(ROOT / (name + ".wav")), "wb") as out:
        out.setparams((1, 2, rate, 0, "NONE", ""))
        out.writeframes(frames)


if __name__ == "__main__":
    sample("tap", 920, 0.048, 0.26)
    sample("hollow", 410, 0.115, 0.12)
    sample("brush", 300, 0.078, 0.94)
