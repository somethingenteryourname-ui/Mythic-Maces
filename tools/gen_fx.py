"""Effect textures for the display-entity effects (orb, magic circle, vortex, light beam) and the mod icon.
The ring, flare, crack and slash sprites come from Great Blades. Run: python3 tools/gen_fx.py"""
import math
import os

import numpy as np
from PIL import Image, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'mythicmaces')
TEX = os.path.join(ROOT, 'textures', 'item')
S = 128


def save(name, alpha, rgb=None):
    a = np.clip(alpha, 0, 1)
    img = np.zeros((S, S, 4), np.uint8)
    col = np.ones((S, S, 3)) if rgb is None else np.clip(rgb, 0, 1)
    img[:, :, :3] = (col * 255).astype(np.uint8)
    img[:, :, 3] = (a * 255).astype(np.uint8)
    Image.fromarray(img, 'RGBA').save(os.path.join(TEX, name + '.png'))


def blur(alpha, radius):
    im = Image.fromarray((np.clip(alpha, 0, 1) * 255).astype(np.uint8), 'L').filter(ImageFilter.GaussianBlur(radius))
    return np.asarray(im, float) / 255.0


yy, xx = np.mgrid[0:S, 0:S]
u = (xx + 0.5) / S * 2 - 1
v = (yy + 0.5) / S * 2 - 1
r = np.sqrt(u * u + v * v)
ang = np.arctan2(v, u)

# ---- orb: a soft ball of light, solid in the middle (tinted black it is a black hole)
orb = np.clip(1 - r / 0.92, 0, 1) ** 0.55
orb = np.where(r < 0.62, np.maximum(orb, 0.97), orb)
save('fx_orb', orb)

# ---- rune: a magic circle (two rings, an eight-pointed star, rune ticks between the rings)
def ring_line(rad, width):
    return np.clip(1 - np.abs(r - rad) / width, 0, 1)


core = np.maximum(ring_line(0.93, 0.022), ring_line(0.76, 0.016))
core = np.maximum(core, ring_line(0.3, 0.014))
# an eight-pointed star: two overlapping squares
for k in range(8):
    a0 = k * math.pi / 4
    a1 = a0 + math.pi / 2
    p0 = np.array([math.cos(a0), math.sin(a0)]) * 0.76
    p1 = np.array([math.cos(a1), math.sin(a1)]) * 0.76
    d = p1 - p0
    t = np.clip(((u - p0[0]) * d[0] + (v - p0[1]) * d[1]) / d.dot(d), 0, 1)
    dist = np.sqrt((u - p0[0] - t * d[0]) ** 2 + (v - p0[1] - t * d[1]) ** 2)
    core = np.maximum(core, np.clip(1 - dist / 0.016, 0, 1))
# rune ticks between the two outer rings
ticks = (np.abs(((ang / (2 * math.pi) * 36) % 1) - 0.5) < 0.12) & (r > 0.79) & (r < 0.9)
glyph = ((np.abs(((ang / (2 * math.pi) * 12 + 0.25) % 1) - 0.5) < 0.05) & (r > 0.8) & (r < 0.89))
core = np.maximum(core, (ticks | glyph).astype(float) * 0.9)
glow = np.maximum(blur(core, 5) * 1.8, core * 0.7)
save('fx_rune_core', core * 0.95)
save('fx_rune_glow', np.clip(glow, 0, 1) * 0.85)

# ---- vortex: spiral arms fading out
arms = 3
spiral = np.sin(arms * ang + np.log(np.maximum(r, 0.02)) * 6.5)
vort = np.clip(spiral * 0.5 + 0.5, 0, 1) ** 2.2 * np.clip(1 - r, 0, 1) ** 0.6 * np.clip(r / 0.18, 0, 1)
vort_glow = blur(vort, 3) * 1.3
save('fx_vortex_core', np.clip(vort * 1.1, 0, 1))
save('fx_vortex_glow', np.clip(vort_glow, 0, 1) * 0.8)

# ---- beam: a column, brightest down the middle, fading at the ends (u = across, v = along)
across = np.abs(u)
ends = np.clip((1 - np.abs(v)) / 0.18, 0, 1)
beam_glow = np.clip(1 - across, 0, 1) ** 1.6 * ends
beam_core = np.clip(1 - across / 0.55, 0, 1) ** 0.7 * ends
save('fx_beam_glow', beam_glow * 0.85)
save('fx_beam_core', beam_core)

# ---- mod icon: the Prismatic Mace on a dark glowing tile
mace = Image.open(os.path.join(TEX, 'prismatic_mace.png')).convert('RGBA').crop((0, 0, 64, 64)).resize((112, 112), Image.NEAREST)
icon = np.zeros((S, S, 4), float)
tile = np.clip(1 - np.maximum(np.abs(u), np.abs(v)) ** 8, 0, 1)
bg = np.stack([0.10 + 0.25 * np.clip(1 - r, 0, 1), 0.06 + 0.12 * np.clip(1 - r, 0, 1), 0.18 + 0.3 * np.clip(1 - r, 0, 1)], axis=2)
icon[:, :, :3] = bg
icon[:, :, 3] = tile
out = Image.fromarray((np.clip(icon, 0, 1) * 255).astype(np.uint8), 'RGBA')
out.alpha_composite(mace, (8, 8))
out.save(os.path.join(ROOT, 'icon.png'))
print('effect textures + icon written')
