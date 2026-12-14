"""Synthesise three original gong / bell sounds for the sitting start.

Modal synthesis: a strike transient plus a set of inharmonic partials, each with its own
decay, slight detuning (for the slow "beating" shimmer) and, for the gong, a small pitch glide.
"""

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 44100
rng = np.random.default_rng(7)


def strike(seconds, cutoff, gain):
    n = int(SR * seconds)
    noise = rng.standard_normal(n) * np.exp(-np.linspace(0, 1, n) * 60)
    sos = butter(2, cutoff, "lowpass", fs=SR, output="sos")
    return sosfilt(sos, noise) * gain


def partials(base, ratios, amps, decays, length, glide=0.0, beat=0.4):
    t = np.arange(int(SR * length)) / SR
    out = np.zeros_like(t)
    for r, a, d in zip(ratios, amps, decays):
        f = base * r
        for detune in (-beat, beat):  # two close copies make the slow shimmer
            freq = (f + detune) * (1 + glide * np.exp(-t * 3))
            phase = 2 * np.pi * np.cumsum(freq) / SR
            out += 0.5 * a * np.sin(phase + rng.uniform(0, 2 * np.pi)) * np.exp(-t / d)
    attack = np.clip(t / 0.004, 0, 1)
    return out * attack


def finish(sig, name, tail=0.6):
    fade = int(SR * tail)
    sig[-fade:] *= np.linspace(1, 0, fade) ** 2
    sig = sig / np.max(np.abs(sig)) * 0.89
    wavfile.write(f"{name}.wav", SR, (sig * 32767).astype(np.int16))


# A · Temple gong: deep, warm, long, a slight downward bloom.
length = 14
g = partials(
    base=96,
    ratios=[1.0, 1.52, 2.0, 2.44, 2.98, 3.65, 4.4, 5.2],
    amps=[1.0, 0.55, 0.5, 0.35, 0.28, 0.18, 0.12, 0.08],
    decays=[6.5, 4.5, 4.0, 3.0, 2.4, 1.8, 1.3, 0.9],
    length=length,
    glide=0.012,
    beat=0.35,
)
s = strike(0.3, 900, 0.25)
g[: len(s)] += s
finish(g, "gong-a-temple")

# B · Singing bowl: one round, steady tone that hangs in the air.
length = 14
b = partials(
    base=196,
    ratios=[1.0, 2.71, 5.15, 8.3],
    amps=[1.0, 0.45, 0.18, 0.07],
    decays=[7.0, 4.0, 2.2, 1.2],
    length=length,
    beat=0.6,
)
s = strike(0.15, 2500, 0.12)
b[: len(s)] += s
finish(b, "gong-b-bowl")

# C · Small bell: brighter and shorter, a clear single ring.
length = 9
c = partials(
    base=523,
    ratios=[1.0, 2.0, 2.76, 4.07, 5.4],
    amps=[1.0, 0.35, 0.3, 0.12, 0.06],
    decays=[3.8, 2.2, 1.6, 0.9, 0.6],
    length=length,
    beat=0.9,
)
s = strike(0.08, 5000, 0.1)
c[: len(s)] += s
finish(c, "gong-c-bell")
