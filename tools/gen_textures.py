"""
Renders the mace textures: every mace is built from 3D shapes (signed distance fields), ray-marched and lit,
then shrunk to a crisp 64x64 sprite. Shiny parts get an animated light glint; overpowered maces also get
glowing parts that pulse. Run: python3 tools/gen_textures.py [name ...]
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'mythicmaces')
TEX = os.path.join(ROOT, 'textures', 'item')
os.makedirs(TEX, exist_ok=True)

OUT = 64          # final texture size
SS = 4            # supersampling
N = OUT * SS
LIGHT = np.array([-0.55, 0.62, 0.56])
LIGHT = LIGHT / np.linalg.norm(LIGHT)


def h(c):
    c = c.lstrip('#')
    return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) / 255.0


# ------------------------------------------------------------------ noise

def hash3(ix, iy, iz, seed):
    n = (ix * 73856093) ^ (iy * 19349663) ^ (iz * 83492791) ^ (seed * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177
    n = n ^ (n >> 16)
    return (n & 0xFFFF) / 65535.0


def vnoise(p, scale, seed=1):
    q = p * scale
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                out = out + w * hash3(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
    return out


def fbm(p, scale, seed=1, octaves=3):
    total, amp, norm = 0, 1.0, 0
    for o in range(octaves):
        total = total + amp * vnoise(p, scale * (2 ** o), seed + o * 17)
        norm += amp
        amp *= 0.5
    return total / norm


# ------------------------------------------------------------------ SDF primitives (p: (n,3) array)

def length(v):
    return np.sqrt(np.sum(v * v, axis=1))


def sphere(p, c, r):
    return length(p - np.asarray(c)) - r


def capsule(p, a, b, r):
    a, b = np.asarray(a, float), np.asarray(b, float)
    pa, ba = p - a, b - a
    t = np.clip(np.sum(pa * ba, axis=1) / np.dot(ba, ba), 0, 1)
    return length(pa - t[:, None] * ba) - (r(t) if callable(r) else r)


def cone(p, base, tip, r0, r1=0.0):
    """Rounded cone from a base point (radius r0) to a tip (radius r1)."""
    base, tip = np.asarray(base, float), np.asarray(tip, float)
    ba = tip - base
    L = np.linalg.norm(ba)
    pa = p - base
    t = np.clip(np.sum(pa * ba, axis=1) / (L * L), 0, 1)
    rad = r0 + (r1 - r0) * t
    return (length(pa - t[:, None] * ba) - rad) * 0.8


def local(p, center, axis):
    """Coordinates in a frame: x along axis (in the picture plane), y across it, z toward the viewer."""
    c = np.asarray(center, float)
    a = np.asarray(axis, float)
    a = a / np.linalg.norm(a)
    b = np.array([-a[1], a[0], 0.0])
    q = p - c
    return np.stack([q @ a, q @ b, q[:, 2]], axis=1)


def box(q, half, round_=0.0):
    d = np.abs(q) - (np.asarray(half) - round_)
    out = length(np.maximum(d, 0)) + np.minimum(np.max(d, axis=1), 0)
    return out - round_


def torus(q, R, r):
    """Torus around the q-z axis... lying in the q-x/q-y plane."""
    xy = np.sqrt(q[:, 0] ** 2 + q[:, 1] ** 2) - R
    return np.sqrt(xy * xy + q[:, 2] ** 2) - r


def octa(q, s):
    return (np.abs(q[:, 0]) + np.abs(q[:, 1]) + np.abs(q[:, 2]) - s) * 0.57735


def rot(q, ax, ang):
    c, s = math.cos(ang), math.sin(ang)
    q = q.copy()
    i, j = {'x': (1, 2), 'y': (0, 2), 'z': (0, 1)}[ax]
    a, b = q[:, i].copy(), q[:, j].copy()
    q[:, i] = a * c - b * s
    q[:, j] = a * s + b * c
    return q


def smin(a, b, k):
    hh = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b * (1 - hh) + a * hh - k * hh * (1 - hh)


# ------------------------------------------------------------------ scene description

class Part:
    """A shape plus how it looks. kind: metal | matte | gem | glow (glows ignore light)."""

    def __init__(self, sdf, color, kind='metal', shine=1.0, emit=None, pattern=None):
        self.sdf, self.color, self.kind, self.shine = sdf, color, kind, shine
        self.emit = emit          # function(p) -> (n,3) emissive color or None
        self.pattern = pattern    # function(p, n) -> (n,3) color override / modulation


class Mace:
    def __init__(self, name):
        self.name = name
        self.parts = []
        self.glint = True         # animated light sweep
        self.pulse = None         # (frames, function(frame) -> emissive multiplier) for overpowered maces
        self.hue_cycle = False

        self.hs = None            # (center, scale) applied to parts added after scale_head()

    def scale_head(self, center, scale):
        self.hs = (np.asarray(center, float), float(scale))
        return self

    def add(self, sdf, color, kind='metal', shine=1.0, emit=None, pattern=None):
        if self.hs is not None:
            c0, k = self.hs
            f0, e0, p0 = sdf, emit, pattern
            sdf = lambda p, f0=f0: f0(c0 + (p - c0) / k) * k
            if e0 is not None:
                emit = lambda p, e0=e0: e0(c0 + (p - c0) / k)
            if p0 is not None:
                pattern = lambda p, n, p0=p0: p0(c0 + (p - c0) / k, n)
        self.parts.append(Part(sdf, color, kind, shine, emit, pattern))
        return self


# The mace lies on the diagonal like the vanilla one: handle bottom-left, head top-right.
A = np.array([-0.41, -0.41, 0.0])
AXIS = np.array([1.0, 1.0, 0.0]) / math.sqrt(2)
ACROSS = np.array([-1.0, 1.0, 0.0]) / math.sqrt(2)


def along(t, side=0.0, z=0.0):
    """Point on the mace axis, t = distance from the handle end."""
    return A + AXIS * t + ACROSS * side + np.array([0, 0, z])


def handle(m, grip, metal, length_=0.74, r=0.047, bands=True, pommel=None, pommel_r=0.07):
    """Shaft from the pommel up to the head, with a wrapped grip and metal collars."""
    end = along(length_)
    m.add(lambda p: capsule(p, along(0.06), end, r * 0.9), metal, 'metal', 0.8)
    if bands:
        def wrap(p, n):
            q = local(p, A, AXIS)
            band = (np.sin(q[:, 0] * 70 + q[:, 1] * 45) > 0.1).astype(float)
            return 0.75 + 0.35 * band[:, None]
        m.add(lambda p: capsule(p, along(0.09), along(0.33), r * 1.15), grip, 'matte', 0.2, pattern=wrap)
    else:
        m.add(lambda p: capsule(p, along(0.09), along(0.33), r * 1.12), grip, 'metal', 0.6)
    for t in (0.085, 0.345):
        m.add(lambda p, t=t: capsule(p, along(t - 0.012), along(t + 0.012), r * 1.45), metal, 'metal', 1.0)
    if pommel is not None:
        m.add(lambda p: sphere(p, along(0.04), pommel_r), pommel, 'gem', 1.0)
    else:
        m.add(lambda p: sphere(p, along(0.04), pommel_r), metal, 'metal', 1.0)


HEAD = 0.80  # distance of the head center from the handle end
HSCALE = 1.3  # every head is drawn this much bigger than its numbers say


def hc(extra=0.0):
    return along(HEAD + extra)


# ------------------------------------------------------------------ the maces

def frostbite():
    m = Mace('frostbite_mace')
    handle(m, h('2E5C8A'), h('C9D6E3'), pommel=h('9FE8FF'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    ice, deep = h('A8E8FF'), h('5FB8F0')
    m.add(lambda p: sphere(p, c, 0.095), deep, 'gem', 1.0)
    # ice crystals radiating out
    dirs = [(1, 0), (0.75, 0.6), (0.75, -0.6), (0.2, 1), (0.2, -1), (-0.35, 0.9), (-0.35, -0.9), (0.95, 0.25), (0.95, -0.25)]
    for i, (a, b) in enumerate(dirs):
        d = AXIS * a + ACROSS * b
        d = d / np.linalg.norm(d)
        L = 0.15 + 0.05 * ((i * 7) % 3) / 2
        z = 0.03 * ((i % 3) - 1)

        def shard(p, d=d, L=L, z=z):
            q = local(p, c + d * (L * 0.45) + np.array([0, 0, z]), d[:2].tolist() + [0])
            body = box(q, [L * 0.45, 0.03, 0.03], 0.004)
            tip = octa(q - np.array([L * 0.45, 0, 0]), 0.042)
            return np.minimum(body, tip)
        m.add(shard, ice if i % 2 == 0 else h('D8F6FF'), 'gem', 1.4)
    frost = lambda p: np.clip((fbm(p, 30, 3) - 0.5) * 2, 0, 1)[:, None] * np.array([0.25, 0.35, 0.4])
    m.add(lambda p: sphere(p, c + AXIS * -0.1, 0.07), h('D8F6FF'), 'gem', 1.0, emit=frost)
    return m


def inferno():
    m = Mace('inferno_mace')
    handle(m, h('3A1A10'), h('5A4A44'), pommel=h('FF7A1A'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    iron = h('3B3431')
    def cracks(p):
        n = fbm(p, 18, 5)
        v = np.clip(1 - np.abs(n - 0.5) * 9, 0, 1)
        return v[:, None] * np.array([1.0, 0.45, 0.08]) * 1.6
    m.add(lambda p: sphere(p, c, 0.13), iron, 'metal', 0.6, emit=cracks)
    # flame-shaped spikes curving toward the tip
    for i in range(9):
        ang = i / 9 * 2 * math.pi
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang) * 1.0
        tip = c + d * 0.22 + AXIS * 0.05 + np.array([0, 0, 0.02 * math.sin(ang * 2)])
        m.add(lambda p, d=d, tip=tip: cone(p, c + d * 0.08, tip, 0.04, 0.0), h('5A4E4A'), 'metal', 1.0,
              emit=lambda p, tip=tip: (np.clip(1 - length(p - tip) / 0.08, 0, 1) ** 2)[:, None] * np.array([1, 0.55, 0.1]) * 1.4)
    m.add(lambda p: capsule(p, along(0.66), along(0.72), 0.06), h('2A2320'), 'metal', 0.8)
    return m


def thunder():
    m = Mace('thunder_mace')
    handle(m, h('1F2A44'), h('C9A23A'), pommel=h('FFE83A'), pommel_r=0.064)
    c = hc(-0.02)
    m.scale_head(c, HSCALE)
    copper, gold = h('C8743A'), h('E8C04A')
    # a tesla coil: copper core wound with gold coils, a crackling orb on top
    m.add(lambda p: capsule(p, c - AXIS * 0.1, c + AXIS * 0.07, 0.062), copper, 'metal', 1.2,
          pattern=lambda p, n: (0.8 + 0.3 * (np.sin(local(p, c, AXIS)[:, 0] * 160) > 0))[:, None])
    for k, t in enumerate((-0.085, -0.04, 0.005, 0.05)):
        def coil(p, t=t, k=k):
            q = local(p, c + AXIS * t, AXIS)
            q = rot(q, 'y', math.pi / 2)
            return torus(q, 0.075 + 0.006 * k, 0.016)
        m.add(coil, gold, 'metal', 1.4)
    orb = c + AXIS * 0.14
    m.add(lambda p: sphere(p, orb, 0.078), h('FFD21A'), 'gem', 1.4,
          emit=lambda p: (np.clip(1 - length(p - orb - np.array([0, 0, 0.05])) / 0.08, 0, 1) ** 1.2)[:, None] * np.array([1.0, 0.95, 0.6]) * 1.1)
    # little lightning arcs jumping off the orb
    for k, ang in enumerate((0.6, 2.4, 4.2)):
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        a0 = orb + d * 0.07
        a1 = orb + d * 0.12 + ACROSS * 0.02
        a2 = orb + d * 0.15 - ACROSS * 0.015
        for x0, x1 in ((a0, a1), (a1, a2)):
            m.add(lambda p, x0=x0, x1=x1: capsule(p, x0 + np.array([0, 0, 0.05]), x1 + np.array([0, 0, 0.05]), 0.009), h('FFFFFF'), 'glow',
                  emit=lambda p: np.full((len(p), 3), 1.0) * np.array([1.0, 1.0, 0.7]))
    return m


def tempest():
    m = Mace('tempest_mace')
    handle(m, h('4A7D8C'), h('D8E4EA'), pommel=h('8CE6FF'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    m.add(lambda p: sphere(p, c, 0.085), h('E8FBFF'), 'gem', 1.0,
          emit=lambda p: (np.clip(1 - length(p - c) / 0.09, 0, 1))[:, None] * np.array([0.3, 0.5, 0.55]))
    # three swirling wind rings
    for i, (ax, ang) in enumerate([('x', 0.3), ('y', 1.1), ('x', 2.0)]):
        def ring(p, ax=ax, ang=ang, i=i):
            q = local(p, c, AXIS)
            q = rot(q, ax, ang)
            q = rot(q, 'z', i * 0.9)
            return torus(q, 0.15 + i * 0.012, 0.018)
        m.add(ring, h('BFF3FF'), 'metal', 1.3)
    for i in range(3):
        ang = i / 3 * 2 * math.pi + 0.5
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        m.add(lambda p, d=d: cone(p, c + d * 0.07, c + d * 0.2 + AXIS * 0.06, 0.03, 0.0), h('D8F7FF'), 'metal', 1.2)
    return m


def void():
    m = Mace('void_mace')
    handle(m, h('1A0F2A'), h('2E2440'), pommel=h('B46BFF'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    obs = h('1C1428')
    m.add(lambda p: sphere(p, c, 0.13), obs, 'metal', 0.9,
          pattern=lambda p, n: 0.8 + 0.4 * fbm(p, 25, 9)[:, None])
    for i in range(8):
        ang = i / 8 * 2 * math.pi
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        m.add(lambda p, d=d: cone(p, c + d * 0.1, c + d * 0.21, 0.035, 0.0), h('2A1F3D'), 'metal', 1.0)
    eye = c + np.array([0, 0, 0.11])
    m.add(lambda p: sphere(p, eye, 0.055), h('3FD0A0'), 'gem', 1.2,
          emit=lambda p: (np.clip(1 - length(p - eye) / 0.06, 0, 1))[:, None] * np.array([0.6, 0.2, 1.0]) * 1.2)
    m.add(lambda p: sphere(p, eye + np.array([0, 0, 0.045]), 0.018), h('0A0010'), 'matte', 0.2)
    return m


def venom():
    m = Mace('venom_mace')
    handle(m, h('1E3A14'), h('4A5A3A'), pommel=h('7CFF4A'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    def toxic(p):
        n = fbm(p, 22, 11)
        return (np.clip((n - 0.45) * 4, 0, 1))[:, None] * np.array([0.5, 1.0, 0.2]) * 0.9
    m.add(lambda p: sphere(p, c, 0.125), h('2A8F2A'), 'gem', 0.9, emit=toxic)
    for i in range(10):
        ang = i / 10 * 2 * math.pi
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        z = 0.03 * math.cos(ang * 3)
        m.add(lambda p, d=d, z=z: cone(p, c + d * 0.1, c + d * 0.2 + np.array([0, 0, z]), 0.03, 0.0), h('C9FF5A'), 'metal', 1.0)
    # venom drips under the head
    for k, (s, t) in enumerate([(-0.08, -0.1), (0.05, -0.13), (-0.02, -0.16)]):
        base = c + ACROSS * s - np.array([0, 0.11, 0]) * 0 + (AXIS * t)
        drop = base + np.array([0.0, -0.06 - 0.02 * k, 0.04])
        m.add(lambda p, base=base, drop=drop: smin(cone(p, base, drop, 0.012, 0.022), sphere(p, drop, 0.022), 0.02),
              h('9DFF3A'), 'gem', 1.2, emit=lambda p: np.full((len(p), 3), 0.25) * np.array([0.6, 1, 0.3]))
    return m


def earthshaker():
    m = Mace('earthshaker_mace')
    handle(m, h('4A3220'), h('7A6A5A'), pommel=h('9A8A7A'), pommel_r=0.075)
    c = hc()
    m.scale_head(c, HSCALE)
    def rock(p):
        q = local(p, c, AXIS)
        return box(q, [0.115, 0.12, 0.1], 0.04) + (fbm(p, 14, 21) - 0.5) * 0.04
    stone = h('8A8580')
    def moss(p, n):
        n2 = fbm(p, 20, 4)
        mossy = (n[:, 1:2] > 0.25) & (n2[:, None] > 0.45)
        stonec = (0.75 + 0.4 * fbm(p, 40, 8))[:, None] * stone
        return np.where(mossy, h('5E9A3A') * (0.8 + 0.3 * n2[:, None]), stonec) / stone
    m.add(rock, stone, 'matte', 0.25, pattern=moss)
    for t in (-0.06, 0.06):
        def band(p, t=t):
            q = local(p, c + AXIS * t, AXIS)
            return box(q, [0.018, 0.135, 0.115], 0.01)
        m.add(band, h('6E6A66'), 'metal', 1.0)
    return m


def gravity():
    m = Mace('gravity_mace')
    handle(m, h('1A1F4A'), h('3A3F6A'), pommel=h('8E9BFF'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    def swirl(p):
        q = local(p, c, AXIS)
        a = np.arctan2(q[:, 1], q[:, 0])
        rr = length(q)
        v = np.clip(np.sin(a * 2 + rr * 60) * 0.5 + 0.5, 0, 1) ** 3
        return v[:, None] * np.array([0.35, 0.4, 1.0]) * 0.8
    m.add(lambda p: sphere(p, c, 0.115), h('1C1F5A'), 'gem', 1.1, emit=swirl)
    def ring(p):
        q = local(p, c, AXIS)
        q = rot(q, 'x', 1.15)
        q = rot(q, 'y', 0.35)
        return torus(q, 0.19, 0.016)
    m.add(ring, h('C2C8FF'), 'metal', 1.3)
    for k, ang in enumerate([0.4, 2.6, 4.4]):
        sat = c + (AXIS * math.cos(ang) + ACROSS * math.sin(ang)) * 0.19 + np.array([0, 0, 0.05 * math.sin(ang)])
        m.add(lambda p, sat=sat: sphere(p, sat, 0.026), h('8E9BFF'), 'gem', 1.0,
              emit=lambda p: np.full((len(p), 3), 0.2) * np.array([0.5, 0.6, 1]))
    return m


def tidal():
    m = Mace('tidal_mace')
    handle(m, h('1A4A5A'), h('5FA8A0'), pommel=h('46E8D2'), pommel_r=0.064)
    c = hc(-0.03)
    m.scale_head(c, HSCALE)
    pris = h('4FB8A8')
    m.add(lambda p: sphere(p, c, 0.11), pris, 'gem', 1.0,
          pattern=lambda p, n: (0.8 + 0.4 * (np.sin(p[:, 0] * 80) * np.sin(p[:, 1] * 80) > 0)[:, None]))
    # three trident prongs
    for s in (-0.085, 0.0, 0.085):
        tip = c + AXIS * (0.26 - abs(s) * 0.6) + ACROSS * s * 1.3
        m.add(lambda p, s=s, tip=tip: cone(p, c + AXIS * 0.07 + ACROSS * s, tip, 0.028, 0.0), h('E0F7F4'), 'metal', 1.3)
    m.add(lambda p: capsule(p, c + AXIS * 0.07 - ACROSS * 0.09, c + AXIS * 0.07 + ACROSS * 0.09, 0.024), h('2FD0C0'), 'metal', 1.2)
    gem = c + np.array([0, 0, 0.1])
    m.add(lambda p: sphere(p, gem, 0.035), h('9FFFF0'), 'gem', 1.4, emit=lambda p: np.full((len(p), 3), 0.25))
    return m


def echo():
    m = Mace('echo_mace')
    handle(m, h('062A28'), h('1E3A3A'), pommel=h('3FF0E0'), pommel_r=0.064)
    c = hc(-0.03)
    m.scale_head(c, HSCALE)
    def sculk(p):
        n = fbm(p, 26, 31)
        v = (np.clip((n - 0.55) * 6, 0, 1))[:, None]
        return v * np.array([0.1, 0.9, 0.85]) * 1.1
    m.add(lambda p: box(local(p, c, AXIS), [0.1, 0.1, 0.09], 0.03), h('0E2E3A'), 'matte', 0.4, emit=sculk)
    # sculk sensor tendrils
    for s in (-0.07, 0.07):
        base = c + AXIS * 0.07 + ACROSS * s * 0.9
        mid = base + AXIS * 0.035 + ACROSS * s * 0.7
        tip = mid + AXIS * 0.02 + ACROSS * s * 0.9
        m.add(lambda p, base=base, mid=mid: cone(p, base, mid, 0.022, 0.016), h('1A5A6A'), 'matte', 0.4)
        m.add(lambda p, mid=mid, tip=tip: cone(p, mid, tip, 0.016, 0.004), h('3FF0E0'), 'glow',
              emit=lambda p: np.full((len(p), 3), 1.0) * np.array([0.3, 1.0, 0.95]))
    return m


def crystal():
    m = Mace('crystal_mace')
    handle(m, h('3A1F5A'), h('D8C8E8'), pommel=h('E2B6FF'), pommel_r=0.064)
    c = hc(-0.02)
    m.scale_head(c, HSCALE)
    m.add(lambda p: sphere(p, c, 0.085), h('7A4AB0'), 'gem', 0.8)
    for i in range(11):
        ang = i / 11 * 2 * math.pi
        d = AXIS * math.cos(ang) * 1.0 + ACROSS * math.sin(ang)
        d = d + AXIS * 0.35
        d = d / np.linalg.norm(d)
        L = 0.15 + 0.07 * ((i * 5) % 4) / 3
        z = 0.03 * math.sin(ang * 2)

        def prism(p, d=d, L=L, z=z):
            q = local(p, c + d * (L * 0.5) + np.array([0, 0, z]), d[:2].tolist() + [0])
            body = box(q, [L * 0.5, 0.032, 0.032], 0.004)
            tip = octa(q - np.array([L * 0.5, 0, 0]), 0.045)
            return np.minimum(body, tip)
        col = h('C98BFF') if i % 2 else h('E8C8FF')
        m.add(prism, col, 'gem', 1.4)
    return m


def springslime():
    m = Mace('springslime_mace')
    handle(m, h('2A4A1E'), h('A0B88A'), pommel=h('7FE06A'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    m.add(lambda p: box(local(p, c, AXIS), [0.068, 0.068, 0.06], 0.02), h('3E9E3A'), 'matte', 0.5)
    m.add(lambda p: box(local(p, c, AXIS), [0.135, 0.135, 0.12], 0.035), h('8BEA6A'), 'gem', 1.3,
          pattern=lambda p, n: (0.85 + 0.25 * (n[:, 2:3] > 0.6)))
    for s in (-0.045, 0.045):
        m.add(lambda p, s=s: sphere(p, c + ACROSS * s + AXIS * 0.02 + np.array([0, 0, 0.12]), 0.018), h('1E3A14'), 'matte', 0.2)
    return m


def wither():
    m = Mace('wither_mace')
    handle(m, h('15131A'), h('3A3640'), pommel=h('6AD0FF'), pommel_r=0.06)
    c = hc()
    m.scale_head(c, HSCALE)
    bone = h('5A5562')
    def skull(p):
        q = local(p, c, AXIS)
        cranium = sphere(q, [0.015, 0, 0], 0.12)
        jaw = box(q - np.array([-0.07, 0, 0.02]), [0.06, 0.08, 0.07], 0.02)
        s = smin(cranium, jaw, 0.04)
        for side in (-0.045, 0.045):
            s = np.maximum(s, -sphere(q, [0.0, side, 0.11], 0.032))
        return s
    m.add(skull, bone, 'matte', 0.4,
          emit=lambda p: sum((np.clip(1 - length(local(p, c, AXIS) - np.array([0.0, s, 0.085])) / 0.04, 0, 1) ** 2)[:, None]
                             for s in (-0.045, 0.045)) * np.array([0.35, 0.8, 1.0]) * 1.4)
    for ang in (-0.8, 0.0, 0.8):
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        m.add(lambda p, d=d: cone(p, c + d * 0.1, c + d * 0.23, 0.03, 0.0), h('2A2630'), 'metal', 0.9)
    return m


def solar():
    m = Mace('solar_mace')
    handle(m, h('7A4A10'), h('E0B23A'), pommel=h('FFF6CC'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    m.add(lambda p: sphere(p, c, 0.11), h('FFC93A'), 'metal', 1.4,
          emit=lambda p: (np.clip(1 - length(p - c - np.array([0, 0, 0.08])) / 0.12, 0, 1) ** 1.5)[:, None] * np.array([1, 0.9, 0.6]) * 0.9)
    for i in range(12):
        ang = i / 12 * 2 * math.pi
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        L = 0.22 if i % 2 == 0 else 0.17
        m.add(lambda p, d=d, L=L: cone(p, c + d * 0.09, c + d * L, 0.03, 0.0), h('FFD95A'), 'metal', 1.3)
    return m


def bloodlust():
    m = Mace('bloodlust_mace')
    handle(m, h('2A0008'), h('4A1A20'), pommel=h('FF3A4A'), pommel_r=0.064)
    c = hc()
    m.scale_head(c, HSCALE)
    blood = h('8A0A1E')
    m.add(lambda p: sphere(p, c, 0.11), blood, 'metal', 1.1,
          emit=lambda p: (np.clip((fbm(p, 20, 41) - 0.6) * 4, 0, 1))[:, None] * np.array([1, 0.1, 0.15]) * 0.9)
    for i in range(7):
        ang = i / 7 * 2 * math.pi
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        def blade(p, ang=ang, d=d):
            q = local(p, c, AXIS)
            q = rot(q, 'z', -ang)
            q[:, 0] -= 0.14
            return box(q, [0.08, 0.016, 0.05], 0.006) + np.clip(q[:, 0], 0, None) * 0.25
        m.add(blade, h('5A0010'), 'metal', 1.2)
    return m


# ------------------------------------------------------------------ overpowered maces (bigger heads, glowing, animated)

def mythic_handle(m, grip, metal, gem):
    handle(m, grip, metal, length_=0.72, r=0.05, pommel=gem, pommel_r=0.068)


def starfall():
    m = Mace('starfall_mace')
    mythic_handle(m, h('2A1408'), h('4A3A44'), h('FFB060'))
    c = hc(0.02)
    m.scale_head(c, HSCALE)
    def meteor(p):
        return sphere(p, c, 0.165) + (fbm(p, 9, 51) - 0.5) * 0.06
    def lava(p):
        n = fbm(p, 14, 52)
        v = np.clip(1 - np.abs(n - 0.5) * 11, 0, 1) ** 1.5
        return v[:, None] * np.array([1.0, 0.42, 0.08]) * 2.0
    m.add(meteor, h('2E2622'), 'matte', 0.35, emit=lava,
          pattern=lambda p, n: (0.7 + 0.5 * fbm(p, 30, 53))[:, None])
    # violet stars orbit the meteor
    for k, (ang, rr) in enumerate([(0.3, 0.22), (2.2, 0.23), (4.0, 0.21)]):
        sp = c + (AXIS * math.cos(ang) + ACROSS * math.sin(ang)) * rr + np.array([0, 0, 0.09])
        m.add(lambda p, sp=sp: octa(p - sp, 0.034), h('C9B0FF'), 'glow',
              emit=lambda p: np.full((len(p), 3), 1.0) * np.array([0.75, 0.6, 1.0]) * 1.3)
    m.pulse = 16
    return m


def thunderlord():
    m = Mace('thunderlord_mace')
    mythic_handle(m, h('101A2E'), h('D8B44A'), h('FFF27A'))
    c = hc(0.02)
    m.scale_head(c, HSCALE)
    storm, gold = h('2C3A52'), h('E8B83A')
    def veins(p):
        n = fbm(p, 16, 71)
        v = np.clip(1 - np.abs(n - 0.5) * 10, 0, 1) ** 1.3
        return v[:, None] * np.array([0.45, 0.85, 1.0]) * 2.2
    m.add(lambda p: sphere(p, c, 0.115), storm, 'metal', 1.3, emit=veins)
    for i in range(6):
        ang = i / 6 * 2 * math.pi
        def flange(p, ang=ang):
            q = local(p, c, AXIS)
            q = rot(q, 'x', ang)
            diamond = (np.abs(q[:, 0]) * 0.95 + np.maximum(q[:, 1] - 0.05, 0) * 1.1) - 0.15
            slab = np.abs(q[:, 2]) - 0.014
            return np.maximum(np.maximum(diamond * 0.7, slab), -q[:, 1] + 0.02)
        m.add(flange, gold, 'metal', 1.4)
    for t in (-0.125, 0.125):
        m.add(lambda p, t=t: capsule(p, c + AXIS * (t - 0.012), c + AXIS * (t + 0.012), 0.075), h('C8D2DC'), 'metal', 1.3)
    crown = c + AXIS * 0.17
    m.add(lambda p: octa(p - crown, 0.06), h('BFEFFF'), 'gem', 1.5,
          emit=lambda p: (np.clip(1 - length(p - crown) / 0.07, 0, 1))[:, None] * np.array([0.6, 0.9, 1.0]) * 1.6)
    m.pulse = 16
    return m


def singularity():
    m = Mace('singularity_mace')
    mythic_handle(m, h('14001F'), h('3A2A4A'), h('FF4FD8'))
    c = hc(0.03)
    m.scale_head(c, HSCALE)
    m.add(lambda p: sphere(p, c, 0.1), h('050008'), 'gem', 0.6)
    def disk(p):
        q = local(p, c, AXIS)
        q = rot(q, 'x', 1.2)
        q = rot(q, 'y', 0.25)
        rr = np.sqrt(q[:, 0] ** 2 + q[:, 1] ** 2)
        return np.maximum(np.abs(q[:, 2]) - 0.012, np.maximum(0.12 - rr, rr - 0.205))
    def glow(p):
        q = local(p, c, AXIS)
        q = rot(q, 'x', 1.2)
        q = rot(q, 'y', 0.25)
        rr = np.sqrt(q[:, 0] ** 2 + q[:, 1] ** 2)
        a = np.arctan2(q[:, 1], q[:, 0])
        t = np.clip((rr - 0.12) / 0.085, 0, 1)
        streak = 0.65 + 0.35 * np.sin(a * 5 + rr * 70)
        col = np.array([1.0, 0.75, 1.0]) * (1 - t)[:, None] + np.array([0.6, 0.2, 1.0]) * t[:, None]
        return col * (streak * (1 - t * 0.6))[:, None] * 1.6
    m.add(disk, h('B060FF'), 'glow', emit=glow)
    m.pulse = 16
    return m


def dragonheart():
    m = Mace('dragonheart_mace')
    mythic_handle(m, h('1A0526'), h('3A2048'), h('FF8AF7'))
    c = hc(0.02)
    m.scale_head(c, HSCALE)
    def scales(p, n):
        q = local(p, c, AXIS)
        cell = (np.sin(q[:, 0] * 70) + np.sin(q[:, 1] * 70 + q[:, 0] * 35)) > 0.3
        return (0.75 + 0.35 * cell)[:, None]
    m.add(lambda p: sphere(p, c, 0.125), h('2E0E40'), 'metal', 1.2, pattern=scales)
    for s in (-1, 1):
        base = c + AXIS * 0.05 + ACROSS * s * 0.1
        mid = base + AXIS * 0.05 + ACROSS * s * 0.07
        tip = mid + AXIS * 0.02 + ACROSS * s * 0.06
        m.add(lambda p, base=base, mid=mid: cone(p, base, mid, 0.04, 0.024), h('D8C8B0'), 'metal', 0.9)
        m.add(lambda p, mid=mid, tip=tip: cone(p, mid, tip, 0.024, 0.0), h('F0E6D8'), 'metal', 0.9)
    for i in range(5):
        ang = math.pi + (i - 2) * 0.45
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        m.add(lambda p, d=d: cone(p, c + d * 0.11, c + d * 0.2, 0.03, 0.0), h('5A1A7A'), 'metal', 1.0)
    gem = c + np.array([0, 0, 0.12])
    m.add(lambda p: octa(p - gem, 0.055), h('FF6AF0'), 'gem', 1.5,
          emit=lambda p: (np.clip(1 - length(p - gem) / 0.06, 0, 1))[:, None] * np.array([1.0, 0.4, 0.95]) * 1.8)
    m.pulse = 16
    return m


def prismatic():
    m = Mace('prismatic_mace')
    mythic_handle(m, h('2A2A3A'), h('E8E8F0'), h('FFFFFF'))
    c = hc(0.04)
    m.scale_head(c, HSCALE)
    def prism(p):
        q = local(p, c, AXIS)
        q = rot(q, 'z', 0.0)
        q[:, 0] *= 0.82
        return octa(q, 0.145)
    m.add(prism, h('FFFFFF'), 'gem', 1.6,
          emit=lambda p: np.full((len(p), 3), 0.35))
    for i in range(6):
        ang = i / 6 * 2 * math.pi + 0.5
        d = AXIS * math.cos(ang) + ACROSS * math.sin(ang)
        m.add(lambda p, d=d: octa(p - (c + d * 0.17 + np.array([0, 0, 0.03])), 0.035), h('FFFFFF'), 'gem', 1.4,
              emit=lambda p: np.full((len(p), 3), 0.5))
    m.hue_cycle = True
    m.pulse = 16
    return m


def mace_buff():
    m = Mace('mace_buff')
    c = np.array([0.0, -0.02, 0.0])
    def core(p):
        return box(p - c, [0.24, 0.24, 0.2], 0.08)
    def runes(p):
        q = p - c
        ring = np.clip(1 - np.abs(np.sqrt(q[:, 0] ** 2 + q[:, 1] ** 2) - 0.15) / 0.022, 0, 1)
        arrow = ((np.abs(q[:, 0]) < 0.035) & (q[:, 1] > -0.12) & (q[:, 1] < 0.05)) | \
                ((q[:, 1] > 0.02) & (q[:, 1] < 0.14) & (np.abs(q[:, 0]) < (0.14 - q[:, 1]) * 0.9))
        v = np.maximum(ring, arrow.astype(float)) * (q[:, 2] > 0.1)
        return v[:, None] * np.array([1.0, 0.82, 0.3]) * 2.0
    m.add(core, h('4A4F5A'), 'metal', 0.9, emit=runes,
          pattern=lambda p, n: (0.8 + 0.3 * fbm(p, 20, 61))[:, None])
    m.glint = False
    return m


ALL = [frostbite, inferno, thunder, tempest, void, venom, earthshaker, gravity, tidal, echo, crystal,
       springslime, wither, solar, bloodlust, starfall, thunderlord, singularity, dragonheart, prismatic, mace_buff]


# ------------------------------------------------------------------ rendering

def scene_sdf(m, p):
    best = np.full(len(p), 9.0)
    idx = np.full(len(p), -1)
    for i, part in enumerate(m.parts):
        d = part.sdf(p)
        closer = d < best
        best = np.where(closer, d, best)
        idx = np.where(closer, i, idx)
    return best, idx


def render(m):
    """Returns (rgb lit, emissive, shiny mask, alpha) at OUT x OUT."""
    lin = (np.arange(N) + 0.5) / N
    U, V = np.meshgrid(lin, lin)
    x = U.ravel() - 0.5
    y = 0.5 - V.ravel()
    z = np.full_like(x, 0.6)
    p = np.stack([x, y, z], axis=1)
    hit = np.zeros(len(p), bool)
    alive = np.ones(len(p), bool)
    for _ in range(90):
        if not alive.any():
            break
        ids = np.where(alive)[0]
        d, _ = scene_sdf(m, p[ids])
        p[ids, 2] -= np.maximum(d, 0.0008) * 0.9
        done = d < 0.0012
        hit[ids[done]] = True
        gone = p[ids, 2] < -0.6
        alive[ids[done | gone]] = False
    ids = np.where(hit)[0]
    P = p[ids]
    _, which = scene_sdf(m, P)
    e = 0.0015
    nrm = np.zeros_like(P)
    for k in range(3):
        dv = np.zeros(3)
        dv[k] = e
        nrm[:, k] = scene_sdf(m, P + dv)[0] - scene_sdf(m, P - dv)[0]
    nrm /= np.maximum(length(nrm)[:, None], 1e-6)

    col = np.zeros((len(P), 3))
    emi = np.zeros((len(P), 3))
    shiny = np.zeros(len(P))
    view = np.array([0, 0, 1.0])
    for i, part in enumerate(m.parts):
        sel = which == i
        if not sel.any():
            continue
        pp, nn = P[sel], nrm[sel]
        base = np.tile(part.color, (len(pp), 1))
        if part.pattern is not None:
            base = base * part.pattern(pp, nn)
        diff = np.clip(nn @ LIGHT, 0, 1)
        refl = 2 * (nn @ LIGHT)[:, None] * nn - LIGHT
        spec = np.clip(refl @ view, 0, 1)
        rim = np.clip(1 - nn[:, 2], 0, 1) ** 2
        if part.kind == 'metal':
            c = base * (0.28 + 0.85 * diff[:, None]) + (spec ** 18)[:, None] * 0.75 * part.shine - rim[:, None] * base * 0.25
            shiny[sel] = 1.0
        elif part.kind == 'gem':
            c = base * (0.45 + 0.65 * diff[:, None]) + (spec ** 30)[:, None] * 0.9 * part.shine + rim[:, None] * base * 0.25
            shiny[sel] = 0.8
        elif part.kind == 'glow':
            c = base * 0.9 + 0.1
        else:
            c = base * (0.32 + 0.75 * diff[:, None]) + (spec ** 8)[:, None] * 0.12 * part.shine
        col[sel] = c
        if part.emit is not None:
            emi[sel] = part.emit(pp)
    # back to a pixel grid, then shrink with a box filter
    big_c = np.zeros((N * N, 3))
    big_e = np.zeros((N * N, 3))
    big_a = np.zeros(N * N)
    big_s = np.zeros(N * N)
    big_c[ids], big_e[ids], big_a[ids], big_s[ids] = col, emi, 1.0, shiny

    def shrink(arr, ch):
        a = arr.reshape(N, N, ch) if ch > 1 else arr.reshape(N, N, 1)
        return a.reshape(OUT, SS, OUT, SS, a.shape[2]).mean(axis=(1, 3))
    a = shrink(big_a, 1)[:, :, 0]
    cov = np.maximum(a[:, :, None], 1e-6)
    c = shrink(big_c * big_a[:, None], 3) / cov
    em = shrink(big_e * big_a[:, None], 3) / cov
    s = shrink(big_s * big_a, 1)[:, :, 0] / cov[:, :, 0]
    return c, em, s, a


def finish(rgb, alpha):
    """Crisp alpha, darker edge pixels for definition, 8-bit."""
    solid = alpha >= 0.45
    out = np.clip(rgb, 0, 1)
    edge = solid & ~(np.roll(solid, 1, 0) & np.roll(solid, -1, 0) & np.roll(solid, 1, 1) & np.roll(solid, -1, 1))
    out = np.where(edge[:, :, None], out * 0.72, out)
    img = np.zeros((OUT, OUT, 4), np.uint8)
    img[:, :, :3] = (out * 255).astype(np.uint8)
    img[:, :, 3] = np.where(solid, 255, 0)
    return img


def hue_shift(rgb, amount):
    """Rotates colors around the gray axis."""
    k = np.array([1, 1, 1]) / math.sqrt(3)
    c, s = math.cos(amount), math.sin(amount)
    v = rgb
    cross = np.cross(np.broadcast_to(k, v.shape), v)
    dot = (v @ k)[..., None]
    return v * c + cross * s + k * dot * (1 - c)


def rainbow(rgb_shape, phase):
    hgt, wid = rgb_shape[:2]
    yy, xx = np.mgrid[0:hgt, 0:wid]
    hue = ((xx + yy) / (hgt + wid) * 1.4 + phase) % 1.0
    r = np.clip(np.abs(hue * 6 - 3) - 1, 0, 1)
    g = np.clip(2 - np.abs(hue * 6 - 2), 0, 1)
    b = np.clip(2 - np.abs(hue * 6 - 4), 0, 1)
    return np.stack([r, g, b], axis=2)


def frames_for(m, c, em, s, a):
    frames = []
    count = 12 if not m.pulse else m.pulse
    for k in range(count):
        f = k / count
        rgb = c.copy()
        glow = em
        if m.pulse:
            glow = em * (0.75 + 0.45 * math.sin(f * 2 * math.pi))
        if m.hue_cycle:
            rb = rainbow(c.shape, f)
            head = (em.sum(axis=2) > 0.05)[:, :, None]
            rgb = np.where(head, rgb * 0.45 + rb * 0.75 * (0.6 + 0.4 * s[:, :, None]), rgb)
        rgb = rgb + glow
        if m.glint:
            # a band of light sweeps across the shiny parts
            yy, xx = np.mgrid[0:OUT, 0:OUT]
            pos = (xx - yy) / OUT  # -1..1 across the diagonal
            centre = -1.3 + 2.6 * f
            band = np.clip(1 - np.abs(pos - centre) / 0.12, 0, 1) ** 2
            rgb = rgb + (band * s * 0.55)[:, :, None]
        frames.append(finish(rgb, a))
    return frames


def save(m, frames):
    path = os.path.join(TEX, m.name + '.png')
    meta = path + '.mcmeta'
    if len(frames) == 1:
        Image.fromarray(frames[0], 'RGBA').save(path)
        if os.path.exists(meta):
            os.remove(meta)
        return
    sheet = np.concatenate(frames, axis=0)
    Image.fromarray(sheet, 'RGBA').save(path)
    if m.pulse:
        anim = {'animation': {'frametime': 2, 'interpolate': True}}
    else:
        anim = {'animation': {'frametime': 1, 'interpolate': False, 'frames': [{'index': 0, 'time': 70}] + list(range(1, len(frames)))}}
    with open(meta, 'w') as f:
        json.dump(anim, f, indent=1)


def main():
    want = set(sys.argv[1:])
    for fn in ALL:
        m = fn()
        if want and m.name not in want and m.name.replace('_mace', '') not in want:
            continue
        c, em, s, a = render(m)
        if m.glint or m.pulse:
            frames = frames_for(m, c, em, s, a)
        else:
            frames = [finish(c + em, a)]
        save(m, frames)
        border = (a[0, :] >= 0.45).any() or (a[-1, :] >= 0.45).any() or (a[:, 0] >= 0.45).any() or (a[:, -1] >= 0.45).any()
        print('rendered', m.name, len(frames), 'frame(s)', 'TOUCHES THE EDGE' if border else '')


if __name__ == '__main__':
    main()
