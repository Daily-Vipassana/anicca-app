import numpy as np
from scipy.io import wavfile
import make_gongs as g  # reuses partials(), strike(), SR (also rebuilds the 3 start sounds, harmless)

def bowl(length, decay_scale, strike_gain):
    b = g.partials(base=196, ratios=[1.0, 2.71, 5.15, 8.3], amps=[1.0, 0.45, 0.18, 0.07],
                   decays=[d * decay_scale for d in (7.0, 4.0, 2.2, 1.2)], length=length, beat=0.6)
    s = g.strike(0.15, 2500, strike_gain)
    b[: len(s)] += s
    return b

def write(sig, name, peak):
    fade = int(g.SR * 0.5); sig[-fade:] *= np.linspace(1, 0, fade) ** 2
    sig = sig / np.max(np.abs(sig)) * peak
    wavfile.write(f"{name}.wav", g.SR, (sig * 32767).astype(np.int16))

# 1 · One soft strike: same bell sound, about half as loud, rings for 7 s.
write(bowl(7, 0.55, 0.06), "change-1-soft", 0.45)

# 2 · Two soft taps, 1.2 s apart: clearly "something changed", still gentle.
one = bowl(8, 0.5, 0.06)
gap = int(g.SR * 1.2)
two = np.zeros(len(one) + gap); two[: len(one)] += one; two[gap:] += one * 0.85
write(two, "change-2-double", 0.45)
