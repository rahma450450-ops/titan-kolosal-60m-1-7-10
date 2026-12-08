#!/usr/bin/env python3
"""
Generator aset Titan Kolosal (texture entity HD, glow, partikel uap, ikon item).

Hasil sudah di-commit ke src/main/resources, jadi build TIDAK butuh Python.
Jalankan ulang hanya kalau mau mengubah texture:

    pip install pillow numpy
    python3 tools/generate_assets.py

Layout UV harus sama dengan ModelTitanKolosal.java (texture 128x128 unit, 4 px/unit).
"""
import math
import os

import numpy as np
from PIL import Image, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "titankolosal", "textures")

D = 4                      # piksel per unit model
TW, TH = 128, 128          # ukuran texture dalam unit
RNG = np.random.default_rng(1945)

# palet otot titan tanpa kulit
DARK = np.array([66, 15, 15], np.float32)
BASE = np.array([158, 42, 37], np.float32)
HIGH = np.array([214, 86, 70], np.float32)
SINEW = np.array([228, 196, 174], np.float32)
BONE = np.array([238, 228, 204], np.float32)
GUM = np.array([96, 20, 22], np.float32)

# (u, v, w, h, d) — sama persis dengan addBox di ModelTitanKolosal
BOXES = {
    "head": (0, 0, 9, 9, 9),
    "jaw": (36, 0, 8, 3, 7),
    "neck": (66, 0, 6, 4, 6),
    "chest": (0, 18, 18, 14, 9),
    "abdomen": (54, 18, 14, 9, 7),
    "shoulder": (96, 18, 7, 6, 7),
    "pelvis": (0, 41, 15, 4, 8),
    "upper_arm": (46, 41, 5, 16, 5),
    "forearm": (66, 41, 4, 15, 4),
    "hand": (82, 41, 3, 6, 5),
    "thigh": (98, 41, 6, 13, 6),
    "shin": (0, 62, 5, 10, 5),
    "foot": (20, 62, 6, 2, 8),
}


def face_rects(u, v, w, h, d):
    """Posisi tiap sisi kotak di texture (unit). front = -Z (arah hadap titan)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


# ----------------------------------------------------------------- noise & pola dasar

def smooth_noise(w, h, cell):
    gw, gh = max(2, int(w / cell) + 2), max(2, int(h / cell) + 2)
    g = RNG.random((gh, gw)).astype(np.float32)
    img = Image.fromarray((g * 255).astype(np.uint8), "L").resize((w, h), Image.BICUBIC)
    return np.asarray(img, np.float32) / 255.0


def lerp3(a, b, t):
    return a[None, None, :] * (1 - t[..., None]) + b[None, None, :] * t[..., None]


_LATTICE = RNG.random((256, 256)).astype(np.float32)


def value_noise(xf, yf):
    """Value noise halus (bilinear + smoothstep) pada koordinat float sembarang."""
    x0 = np.floor(xf).astype(np.int64)
    y0 = np.floor(yf).astype(np.int64)
    fx = xf - x0
    fy = yf - y0
    fx = fx * fx * (3 - 2 * fx)
    fy = fy * fy * (3 - 2 * fy)
    L = _LATTICE
    a = L[y0 % 256, x0 % 256]
    b = L[y0 % 256, (x0 + 1) % 256]
    c = L[(y0 + 1) % 256, x0 % 256]
    d = L[(y0 + 1) % 256, (x0 + 1) % 256]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


def muscle(w, h, angle=0.0, bundle=14.0, fiber=2.4, wobble=1.4):
    """Serat otot lurik. angle = arah serat dalam derajat (0 = vertikal)."""
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    off = RNG.uniform(0, 200, 2)
    a = math.radians(angle)
    across = xx * math.cos(a) + yy * math.sin(a) + off[0]
    along = -xx * math.sin(a) + yy * math.cos(a) + off[1]
    s = across + (value_noise(along / 11.0, across / 23.0) - 0.5) * 2 * wobble
    bpos = (s / bundle) % 1.0
    edge = np.minimum(bpos, 1 - bpos)
    bulge = np.sin(bpos * math.pi) ** 0.6
    groove = np.exp(-(edge / 0.07) ** 2)
    streak = value_noise(s / 1.3, along / 7.5)          # serat memanjang
    tone = value_noise(s / 13.0, along / 28.0)          # variasi per bundel
    fine = np.sin(s * 2 * math.pi / fiber)
    t = 0.34 + 0.30 * bulge + 0.30 * (streak - 0.5) + 0.18 * (tone - 0.5) + 0.05 * fine
    t = np.clip(t - groove * 0.30, 0, 1)
    col = np.where(t[..., None] < 0.5, lerp3(DARK, BASE, t / 0.5), lerp3(BASE, HIGH, (t - 0.5) / 0.5))
    return col


def ao(col, edge=None, top_light=0.12):
    """Ambient occlusion lembut di tepi sisi + gradasi atas terang/bawah gelap."""
    h, w, _ = col.shape
    edge = edge or 2.2 * D
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    dist = np.minimum.reduce([xx + 0.5, w - xx - 0.5, yy + 0.5, h - yy - 0.5])
    k = 0.72 + 0.28 * np.clip(dist / edge, 0, 1)
    grad = 1.0 + top_light * (0.5 - yy / max(1, h - 1))
    return col * (k * grad)[..., None]


def blend(col, mask, color, alpha=1.0):
    m = np.clip(mask, 0, 1)[..., None] * alpha
    return col * (1 - m) + np.asarray(color, np.float32)[None, None, :] * m


def ellipse_mask(w, h, cx, cy, rx, ry, soft=1.2):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    d = np.sqrt(((xx + 0.5 - cx) / rx) ** 2 + ((yy + 0.5 - cy) / ry) ** 2)
    return np.clip((1.0 - d) * max(rx, ry) / soft, 0, 1)


def line_mask(w, h, x0, y0, x1, y1, width):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
    dx, dy = x1 - x0, y1 - y0
    L2 = dx * dx + dy * dy + 1e-6
    t = np.clip(((xx - x0) * dx + (yy - y0) * dy) / L2, 0, 1)
    px, py = x0 + t * dx, y0 + t * dy
    d = np.sqrt((xx - px) ** 2 + (yy - py) ** 2)
    return np.clip((width / 2 - d) + 0.5, 0, 1)


def sinew_band(col, y0, y1, horizontal=True):
    """Pita tendon pucat (sendi: siku, lutut, pergelangan)."""
    h, w, _ = col.shape
    n = smooth_noise(w, h, 4)
    if horizontal:
        yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
        m = np.clip(np.minimum(yy - y0, y1 - yy) / 2.0, 0, 1)
    else:
        xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
        m = np.clip(np.minimum(xx - y0, y1 - xx) / 2.0, 0, 1)
    stripes = 0.65 + 0.35 * np.sin(np.mgrid[0:h, 0:w][1 if horizontal else 0] * 1.3 + n * 4)
    return blend(col, m * stripes, SINEW * (0.85 + 0.15 * 1.0), 0.85)


def teeth_row(col, y0, y1, x0=0, x1=None, tooth=1.25, gum_top=True):
    """Barisan gigi besar tanpa bibir (ciri khas titan kolosal)."""
    h, w, _ = col.shape
    x1 = w if x1 is None else x1
    tw = tooth * D
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
    inside = (yy >= y0) & (yy < y1) & (xx >= x0) & (xx < x1)
    pos = ((xx - x0) / tw) % 1.0
    gap = (pos < 0.12) | (pos > 0.92)
    shade = 0.8 + 0.2 * np.sin(pos * math.pi)
    vert = (yy - y0) / max(1.0, (y1 - y0))
    if not gum_top:
        vert = 1 - vert
    shade = shade * (1.0 - 0.18 * vert)
    tcol = BONE[None, None, :] * shade[..., None]
    out = np.where((inside & ~gap)[..., None], tcol, col)
    out = np.where((inside & gap)[..., None], np.array([40, 8, 8], np.float32)[None, None, :], out)
    # gusi
    gy = y0 - 0.6 * D if gum_top else y1
    gmask = (yy >= gy) & (yy < gy + 0.6 * D) & (xx >= x0) & (xx < x1)
    out = np.where(gmask[..., None], GUM[None, None, :], out)
    return out


# ----------------------------------------------------------------- per bagian tubuh

def paint_face(part, face, w, h):
    """w,h dalam piksel. Mengembalikan array RGB float."""
    U = D  # satu unit model dalam piksel

    if face in ("top", "bottom") and part not in ("foot", "head"):
        # penampang: otot melingkar
        col = muscle(w, h, angle=45, bundle=10, fiber=2.6)
        col = ao(col, edge=1.5 * U, top_light=0)
        if face == "bottom" and part in ("hand",):
            col = col * 0.85
        return col * (0.9 if face == "bottom" else 1.0)

    if part == "head":
        if face == "top":
            col = muscle(w, h, angle=0, bundle=12, fiber=3)
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.7 * U), SINEW, 0.5)
            return ao(col, top_light=0)
        if face == "bottom":
            return ao(muscle(w, h, angle=90, bundle=10) * 0.7, top_light=0)
        if face == "front":
            col = muscle(w, h, angle=0, bundle=9, fiber=2.8)
            # pipi: otot diagonal ke arah mulut
            cheek = muscle(w, h, angle=35, bundle=8)
            cm = ellipse_mask(w, h, w * 0.18, h * 0.66, 1.6 * U, 2.0 * U, soft=6) + \
                ellipse_mask(w, h, w * 0.82, h * 0.66, 1.6 * U, 2.0 * U, soft=6)
            col = col * (1 - np.clip(cm, 0, 1)[..., None]) + cheek * np.clip(cm, 0, 1)[..., None]
            # alis tebal & rongga mata
            brow = line_mask(w, h, 0.6 * U, 2.9 * U, w - 0.6 * U, 2.9 * U, 1.2 * U)
            col = blend(col, brow, HIGH * 0.9, 0.55)
            for ex in (w * 0.28, w * 0.72):
                col = blend(col, ellipse_mask(w, h, ex, 4.5 * U, 1.85 * U, 1.3 * U, soft=5), DARK * 0.45, 0.95)
                col = blend(col, ellipse_mask(w, h, ex, 4.55 * U, 1.3 * U, 0.78 * U, soft=1.5), [222, 214, 196], 1.0)
                col = blend(col, ellipse_mask(w, h, ex, 4.35 * U, 1.3 * U, 0.35 * U, soft=1.5), [150, 120, 100], 0.45)
                col = blend(col, ellipse_mask(w, h, ex, 4.6 * U, 0.5 * U, 0.5 * U, soft=1.0), [56, 40, 26], 1.0)
                col = blend(col, ellipse_mask(w, h, ex, 4.6 * U, 0.24 * U, 0.24 * U, soft=0.8), [10, 6, 4], 1.0)
                col = blend(col, ellipse_mask(w, h, ex - 0.25 * U, 4.35 * U, 0.14 * U, 0.14 * U, soft=0.6), [255, 255, 255], 0.9)
            # tulang pipi
            for cx0 in (w * 0.2, w * 0.8):
                col = blend(col, line_mask(w, h, cx0, 6.0 * U, w / 2 + (w / 2 - cx0) * 0.2, 7.2 * U, 0.4 * U), SINEW, 0.5)
            # lubang hidung tanpa tulang rawan
            for nx in (w * 0.44, w * 0.56):
                col = blend(col, ellipse_mask(w, h, nx, 6.0 * U, 0.28 * U, 0.6 * U, soft=1), [30, 6, 6], 1.0)
            col = blend(col, line_mask(w, h, w / 2, 5.0 * U, w / 2, 6.6 * U, 0.35 * U), SINEW, 0.6)
            # gigi atas
            col = teeth_row(col, 7.5 * U, h, x0=1.0 * U, x1=w - 1.0 * U, tooth=1.0)
            return ao(col, edge=1.2 * U)
        if face in ("left", "right"):
            col = muscle(w, h, angle=-20 if face == "left" else 20, bundle=9)
            # gigi terlihat sampai ke pipi
            if face == "right":
                col = teeth_row(col, 7.5 * U, h, x0=w * 0.45, x1=w, tooth=1.0)
            else:
                col = teeth_row(col, 7.5 * U, h, x0=0, x1=w * 0.55, tooth=1.0)
            return ao(col, edge=1.2 * U)
        if face == "back":
            col = muscle(w, h, angle=0, bundle=8)
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.6 * U), SINEW, 0.45)
            return ao(col)

    if part == "jaw":
        if face == "front":
            col = muscle(w, h, angle=0, bundle=6, fiber=2.4)
            col = teeth_row(col, 0, 1.4 * U, x0=0.5 * U, x1=w - 0.5 * U, tooth=1.0, gum_top=False)
            return ao(col, edge=0.8 * U)
        if face in ("left", "right"):
            col = muscle(w, h, angle=30 if face == "left" else -30, bundle=6)
            if face == "right":
                col = teeth_row(col, 0, 1.4 * U, x0=w * 0.4, x1=w, tooth=1.0, gum_top=False)
            else:
                col = teeth_row(col, 0, 1.4 * U, x0=0, x1=w * 0.6, tooth=1.0, gum_top=False)
            return ao(col, edge=0.8 * U)
        if face == "top":
            col = np.full((h, w, 3), [70, 14, 16], np.float32)
            col = blend(col, ellipse_mask(w, h, w / 2, h * 0.55, w * 0.4, h * 0.35, soft=6), [150, 50, 55], 0.8)  # lidah
            return col
        return ao(muscle(w, h, angle=90, bundle=8) * 0.8)

    if part == "neck":
        col = muscle(w, h, angle=0, bundle=7)
        if face == "back":
            # tengkuk: tendon pucat berbentuk berlian — titik lemah
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
            diamond = 1.0 - (np.abs(xx - w / 2) / (w * 0.42) + np.abs(yy - h / 2) / (h * 0.48))
            col = blend(col, np.clip(diamond * 6, 0, 1), SINEW * 0.95, 0.75)
            col = blend(col, np.clip(diamond * 6 - 3, 0, 1), [250, 225, 205], 0.6)
        if face == "front":
            col = blend(col, line_mask(w, h, w * 0.3, 0, w * 0.45, h, 0.6 * U), SINEW, 0.5)
            col = blend(col, line_mask(w, h, w * 0.7, 0, w * 0.55, h, 0.6 * U), SINEW, 0.5)
        return ao(col, edge=1.0 * U)

    if part == "chest":
        if face == "front":
            col = np.zeros((h, w, 3), np.float32)
            left = muscle(w, h, angle=-62, bundle=11)
            right = muscle(w, h, angle=62, bundle=11)
            xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
            side = (xx < w / 2)[..., None]
            col = np.where(side, right, left)
            # bawah dada: tulang rusuk
            ribs = muscle(w, h, angle=90, bundle=7)
            yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
            pec_bottom = 8.0 * U + 1.6 * U * np.cos((xx - w / 2) / (w / 2) * 1.2)
            rib_zone = np.clip((yy - pec_bottom) / 3.0, 0, 1)
            col = col * (1 - rib_zone[..., None]) + ribs * rib_zone[..., None]
            for i in range(4):
                ry = pec_bottom + (1.0 + i * 1.5) * U
                curve = np.clip(1 - np.abs(yy - (ry + 0.6 * U * np.abs(xx - w / 2) / (w / 2))) / (0.35 * U), 0, 1)
                curve = curve * (np.abs(xx - w / 2) > 1.3 * U)
                col = blend(col, curve, SINEW * 0.9, 0.55 * rib_zone.mean() + 0.3)
            # garis bawah dada (bayangan) & tulang dada
            shadow = np.clip(1 - np.abs(yy - pec_bottom) / (0.5 * U), 0, 1)
            col = blend(col, shadow, DARK, 0.6)
            col = blend(col, line_mask(w, h, w / 2, 0.5 * U, w / 2, h, 0.9 * U), SINEW, 0.7)
            # tulang selangka
            col = blend(col, line_mask(w, h, 1.0 * U, 1.0 * U, w / 2 - 0.6 * U, 1.8 * U, 0.6 * U), SINEW, 0.55)
            col = blend(col, line_mask(w, h, w - 1.0 * U, 1.0 * U, w / 2 + 0.6 * U, 1.8 * U, 0.6 * U), SINEW, 0.55)
            return ao(col, edge=1.8 * U)
        if face == "back":
            xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
            col = np.where((xx < w / 2)[..., None], muscle(w, h, angle=55, bundle=11), muscle(w, h, angle=-55, bundle=11))
            # tulang belakang
            yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
            spine = np.clip(1 - np.abs(xx - w / 2) / (0.55 * U), 0, 1) * (0.6 + 0.4 * np.sin(yy / U * 2.2))
            col = blend(col, spine, BONE * 0.92, 0.8)
            col = blend(col, line_mask(w, h, w / 2, 0, 1.0 * U, 2.0 * U, 0.6 * U), SINEW, 0.35)
            col = blend(col, line_mask(w, h, w / 2, 0, w - 1.0 * U, 2.0 * U, 0.6 * U), SINEW, 0.35)
            return ao(col, edge=1.8 * U)
        # sisi: rusuk
        col = muscle(w, h, angle=80, bundle=6)
        yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
        for i in range(6):
            ry = (4.0 + i * 1.6) * U
            col = blend(col, np.clip(1 - np.abs(yy - ry) / (0.3 * U), 0, 1), SINEW * 0.85, 0.45)
        return ao(col, edge=1.5 * U)

    if part == "abdomen":
        if face == "front":
            col = muscle(w, h, angle=0, bundle=7, fiber=2.6)
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
            # sixpack: garis tengah + 2 garis melintang
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.7 * U), SINEW, 0.85)
            for ry in (3.0 * U, 6.0 * U):
                col = blend(col, line_mask(w, h, 2.5 * U, ry, w - 2.5 * U, ry, 0.5 * U), SINEW, 0.75)
            # tepi six pack
            for ex in (2.3 * U, w - 2.3 * U):
                col = blend(col, line_mask(w, h, ex, 0, ex + (0.5 * U if ex < w / 2 else -0.5 * U), h, 0.45 * U), DARK, 0.55)
            # obliques di pinggir
            ob = muscle(w, h, angle=40, bundle=6)
            edge = np.clip((np.abs(xx - w / 2) - 4.6 * U) / (0.8 * U), 0, 1)
            col = col * (1 - edge[..., None]) + ob * edge[..., None]
            return ao(col, edge=1.4 * U)
        if face == "back":
            col = muscle(w, h, angle=0, bundle=9)
            xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
            yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
            spine = np.clip(1 - np.abs(xx - w / 2) / (0.5 * U), 0, 1) * (0.6 + 0.4 * np.sin(yy / U * 2.2))
            col = blend(col, spine, BONE * 0.9, 0.75)
            return ao(col, edge=1.4 * U)
        return ao(muscle(w, h, angle=-35 if face == "left" else 35, bundle=7), edge=1.4 * U)

    if part == "pelvis":
        if face == "front":
            col = muscle(w, h, angle=0, bundle=7)
            col = blend(col, line_mask(w, h, 1.5 * U, 0, w / 2 - 0.5 * U, h, 0.6 * U), SINEW, 0.6)
            col = blend(col, line_mask(w, h, w - 1.5 * U, 0, w / 2 + 0.5 * U, h, 0.6 * U), SINEW, 0.6)
            col = blend(col, ellipse_mask(w, h, w / 2, h, 2.0 * U, 1.6 * U, soft=4), DARK, 0.8)
            return ao(col, edge=1.0 * U)
        if face == "back":
            col = muscle(w, h, angle=20, bundle=10)
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.5 * U), DARK, 0.8)
            col = blend(col, ellipse_mask(w, h, w * 0.27, h * 0.6, 3.4 * U, 2.4 * U, soft=12), HIGH, 0.22)
            col = blend(col, ellipse_mask(w, h, w * 0.73, h * 0.6, 3.4 * U, 2.4 * U, soft=12), HIGH, 0.22)
            return ao(col, edge=1.0 * U)
        return ao(muscle(w, h, angle=10, bundle=7), edge=1.0 * U)

    if part == "shoulder":
        col = muscle(w, h, angle=0, bundle=6, fiber=2.4)
        yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
        # serat deltoid berkumpul ke bawah
        col = blend(col, np.clip((yy - (h - 1.2 * U)) / (0.8 * U), 0, 1), SINEW * 0.9, 0.55)
        return ao(col, edge=1.6 * U, top_light=0.25)

    if part == "upper_arm":
        col = muscle(w, h, angle=0, bundle=6 if face in ("front", "back") else 5)
        if face == "front":
            col = blend(col, ellipse_mask(w, h, w / 2, 7 * U, 2.0 * U, 4.5 * U, soft=10), HIGH, 0.25)  # bisep
        col = sinew_band(col, h - 1.6 * U, h)
        return ao(col, edge=1.2 * U)

    if part == "forearm":
        col = muscle(w, h, angle=4 if face == "left" else -4, bundle=5)
        col = sinew_band(col, h - 1.8 * U, h)
        xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
        if face in ("front", "back"):
            for tx in (w * 0.33, w * 0.66):
                col = blend(col, line_mask(w, h, tx, h * 0.55, tx, h, 0.35 * U), SINEW, 0.6)
        return ao(col, edge=1.0 * U)

    if part == "hand":
        col = muscle(w, h, angle=0, bundle=4, fiber=2)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        if face in ("left", "right"):
            # punggung tangan / telapak dengan 4 jari
            fy = 2.4 * U
            col = blend(col, line_mask(w, h, 0.4 * U, fy, w - 0.4 * U, fy, 0.5 * U), SINEW, 0.6)  # buku jari
            fingers = ((xx / (w / 4.0)) % 1.0)
            gap = (fingers < 0.14) & (yy > fy)
            col = np.where(gap[..., None], (DARK * 0.6)[None, None, :], col)
            nail = (yy > h - 0.9 * U) & ~gap
            col = np.where(nail[..., None], (BONE * 0.85)[None, None, :], col)
        elif face == "front":
            # ibu jari
            col = blend(col, ellipse_mask(w, h, w / 2, h * 0.55, w * 0.38, h * 0.32, soft=4), HIGH, 0.35)
        if face == "bottom":
            col = blend(col, np.ones((h, w), np.float32), BONE * 0.8, 0.5)
        return ao(col, edge=0.7 * U)

    if part == "thigh":
        col = muscle(w, h, angle=0, bundle=6.5)
        if face == "front":
            col = blend(col, line_mask(w, h, w * 0.3, 0, w * 0.5, h * 0.85, 0.5 * U), DARK, 0.45)
            col = blend(col, ellipse_mask(w, h, w / 2, h - 1.3 * U, 1.7 * U, 1.3 * U, soft=4), BONE * 0.95, 0.9)  # tempurung lutut
        if face == "right" or face == "left":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.6 * U), SINEW, 0.4)  # IT band
        col = sinew_band(col, h - 0.9 * U, h)
        return ao(col, edge=1.3 * U)

    if part == "shin":
        col = muscle(w, h, angle=0, bundle=6)
        if face == "front":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 1.0 * U), BONE * 0.92, 0.85)  # tulang kering
        if face == "back":
            col = blend(col, ellipse_mask(w, h, w / 2, 3.2 * U, 2.3 * U, 3.2 * U, soft=10), HIGH, 0.3)  # betis
            col = blend(col, line_mask(w, h, w / 2, 5.5 * U, w / 2, h, 1.0 * U), SINEW, 0.75)  # tendon achilles
        col = sinew_band(col, h - 1.2 * U, h)
        return ao(col, edge=1.0 * U)

    if part == "foot":
        if face == "bottom":
            col = np.full((h, w, 3), [62, 22, 20], np.float32)
            n = smooth_noise(w, h, 3)[..., None]
            return col * (0.8 + 0.4 * n)
        col = muscle(w, h, angle=90 if face in ("left", "right") else 0, bundle=5)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        if face == "top":
            # jari kaki: sisi depan (z min) ada di bagian BAWAH rect texture sisi atas
            toes = (yy > h - 2.8 * U)
            seg = ((xx / (w / 5.0)) % 1.0)
            gap = toes & (seg < 0.16)
            col = np.where(gap[..., None], (DARK * 0.6)[None, None, :], col)
            nail = (yy > h - 0.8 * U) & ~gap
            col = np.where(nail[..., None], (BONE * 0.85)[None, None, :], col)
            for tx in np.linspace(w * 0.2, w * 0.8, 4):
                col = blend(col, line_mask(w, h, tx, h - 2.6 * U, w / 2, 0, 0.35 * U), SINEW, 0.45)
        if face == "front":
            seg = ((xx / (w / 5.0)) % 1.0)
            col = np.where((seg < 0.16)[..., None], (DARK * 0.6)[None, None, :], col)
            col = np.where(((seg >= 0.16) & (yy < 0.7 * U))[..., None], (BONE * 0.85)[None, None, :], col)
        return ao(col, edge=0.6 * U, top_light=0.2)

    return ao(muscle(w, h))


# ----------------------------------------------------------------- glow (mata & mulut)

def glow_face(part, face, w, h):
    U = D
    g = np.zeros((h, w, 3), np.float32)
    if part == "head" and face == "front":
        for ex in (w * 0.28, w * 0.72):
            g = blend(g, ellipse_mask(w, h, ex, 4.55 * U, 1.7 * U, 1.15 * U, soft=5), [255, 150, 50], 0.45)
            g = blend(g, ellipse_mask(w, h, ex, 4.55 * U, 1.3 * U, 0.78 * U, soft=1.5), [255, 236, 170], 1.0)
            g = blend(g, ellipse_mask(w, h, ex, 4.6 * U, 0.5 * U, 0.5 * U, soft=1.0), [60, 25, 0], 1.0)
        # panas dari sela gigi
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
        pos = ((xx - 1.0 * U) / (1.0 * U)) % 1.0
        gap = ((pos < 0.12) | (pos > 0.92)) & (yy >= 7.5 * U) & (xx > 1.0 * U) & (xx < w - 1.0 * U)
        g = np.where(gap[..., None], np.array([200, 70, 15], np.float32)[None, None, :], g)
    if part == "jaw" and face == "top":
        g = blend(g, np.ones((h, w), np.float32), [120, 40, 8], 0.6)
    return g


# ----------------------------------------------------------------- tulis texture entity

def build_entity():
    tex = np.zeros((TH * D, TW * D, 4), np.float32)
    glow = np.zeros((TH * D, TW * D, 4), np.float32)
    for part, (u, v, w, h, d) in BOXES.items():
        for face, (fu, fv, fw, fh) in face_rects(u, v, w, h, d).items():
            pw, ph = int(fw * D), int(fh * D)
            if pw <= 0 or ph <= 0:
                continue
            col = paint_face(part, face, pw, ph)
            # sedikit variasi warna acak per sisi + noise halus
            col = col * (0.96 + 0.08 * RNG.random()) + (RNG.random((ph, pw, 1)) - 0.5) * 6
            x0, y0 = int(fu * D), int(fv * D)
            tex[y0:y0 + ph, x0:x0 + pw, :3] = col
            tex[y0:y0 + ph, x0:x0 + pw, 3] = 255
            gcol = glow_face(part, face, pw, ph)
            glow[y0:y0 + ph, x0:x0 + pw, :3] = gcol
            glow[y0:y0 + ph, x0:x0 + pw, 3] = 255
    out = Image.fromarray(np.clip(tex, 0, 255).astype(np.uint8), "RGBA")
    rgb = out.convert("RGB").filter(ImageFilter.UnsharpMask(radius=1.2, percent=60, threshold=2))
    out = Image.merge("RGBA", (*rgb.split(), out.split()[3]))
    os.makedirs(os.path.join(ASSETS, "entity"), exist_ok=True)
    out.save(os.path.join(ASSETS, "entity", "titan_kolosal.png"), optimize=True)
    Image.fromarray(np.clip(glow, 0, 255).astype(np.uint8), "RGBA").save(
        os.path.join(ASSETS, "entity", "titan_kolosal_glow.png"), optimize=True)


# ----------------------------------------------------------------- partikel uap (4 varian)

def build_steam():
    size = 64
    atlas = np.zeros((128, 128, 4), np.float32)
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32) + 0.5
    for i in range(4):
        dens = np.zeros((size, size), np.float32)
        for _ in range(9):
            cx, cy = 32 + RNG.normal(0, 7), 32 + RNG.normal(0, 7)
            r = RNG.uniform(9, 17)
            dens += np.exp(-(((xx - cx) ** 2 + (yy - cy) ** 2) / (2 * r * r))) * RNG.uniform(0.5, 1.0)
        dens *= 0.75 + 0.5 * smooth_noise(size, size, 6)
        rad = np.sqrt((xx - 32) ** 2 + (yy - 32) ** 2)
        dens *= np.clip((31 - rad) / 8, 0, 1)
        dens = np.clip(dens / dens.max(), 0, 1) ** 1.2
        shade = 0.82 + 0.18 * np.clip(1 - (yy - 10) / 54, 0, 1)
        ox, oy = (i % 2) * 64, (i // 2) * 64
        atlas[oy:oy + 64, ox:ox + 64, 0] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 1] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 2] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 3] = 255 * dens
    os.makedirs(os.path.join(ASSETS, "fx"), exist_ok=True)
    Image.fromarray(np.clip(atlas, 0, 255).astype(np.uint8), "RGBA").save(os.path.join(ASSETS, "fx", "steam.png"), optimize=True)


# ----------------------------------------------------------------- ikon item 16x16

def outline(img, color):
    a = img[..., 3] > 0
    pad = np.pad(a, 1)
    near = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
    edge = near & ~a
    img[edge] = color
    return img


def diag_coords():
    yy, xx = np.mgrid[0:16, 0:16].astype(np.float32) + 0.5
    # sumbu dari kiri-bawah ke kanan-atas
    t = ((xx - 2.0) + (14.0 - yy)) / 24.0
    d = ((xx - 2.0) - (14.0 - yy)) / math.sqrt(2)
    return t, d


def build_items():
    os.makedirs(os.path.join(ASSETS, "items"), exist_ok=True)

    # Serum titan: suntikan dengan cairan jingga menyala
    img = np.zeros((16, 16, 4), np.uint8)
    t, d = diag_coords()
    ad = np.abs(d)
    def put(mask, rgb):
        img[mask] = list(rgb) + [255]
    put((t > 0.02) & (t < 0.10) & (ad < 2.1), (90, 96, 108))
    put((t >= 0.10) & (t < 0.22) & (ad < 0.75), (150, 156, 168))
    put((t >= 0.22) & (t < 0.28) & (ad < 2.3), (176, 182, 194))
    barrel = (t >= 0.28) & (t < 0.80) & (ad < 1.75)
    put(barrel, (200, 220, 230))
    liquid = barrel & (ad < 1.05) & (t > 0.33)
    k = np.clip((t - 0.33) / 0.47, 0, 1)
    img[liquid] = np.stack([np.full_like(k, 255), 120 + 110 * k, 20 + 60 * k, np.full_like(k, 255)], -1)[liquid].astype(np.uint8)
    put(barrel & (d < -0.9) & (d > -1.6), (245, 252, 255))
    put((t >= 0.80) & (t < 0.86) & (ad < 1.1), (160, 166, 178))
    put((t >= 0.86) & (t < 1.0) & (ad < 0.55), (215, 220, 228))
    img = outline(img, (28, 22, 30, 255))
    Image.fromarray(img, "RGBA").save(os.path.join(ASSETS, "items", "titan_serum.png"))

    # Kristal pemanggil: permata merah bersegi
    img = np.zeros((16, 16, 4), np.uint8)
    yy, xx = np.mgrid[0:16, 0:16].astype(np.float32) + 0.5
    gem = (np.abs(xx - 8) / 4.6 + np.abs(yy - 8) / 7.0) <= 1.0
    facet_l = xx < 8
    facet_t = yy < 6.2
    col = np.zeros((16, 16, 3), np.float32)
    col[:] = (150, 20, 24)
    col[facet_l] = (205, 40, 40)
    col[facet_t & facet_l] = (250, 105, 95)
    col[facet_t & ~facet_l] = (215, 55, 55)
    col[(yy > 10) & ~facet_l] = (105, 10, 18)
    img[gem, :3] = col[gem].astype(np.uint8)
    img[gem, 3] = 255
    for (px, py) in ((6, 4), (6, 5), (7, 3)):
        img[py, px] = (255, 235, 220, 255)
    img = outline(img, (45, 6, 10, 255))
    for (px, py) in ((12, 2), (2, 11), (13, 12)):
        img[py, px] = (255, 210, 120, 255)
    Image.fromarray(img, "RGBA").save(os.path.join(ASSETS, "items", "titan_spawner.png"))

    # Pedang ODM: bilah panjang bersegmen
    img = np.zeros((16, 16, 4), np.uint8)
    t, d = diag_coords()
    ad = np.abs(d)
    put((t > 0.0) & (t < 0.24) & (ad < 0.9), (46, 44, 52))
    grip_band = (t > 0.0) & (t < 0.24) & (ad < 0.9) & ((np.floor(t * 30) % 2) == 0)
    put(grip_band, (82, 78, 90))
    put((t >= 0.24) & (t < 0.30) & (ad < 2.2), (120, 126, 140))
    width = 1.35 * np.clip(1 - (t - 0.86) / 0.14, 0, 1)
    blade = (t >= 0.30) & (t < 1.0) & (ad < np.maximum(width, 0.45))
    k = np.clip((t - 0.3) / 0.7, 0, 1)
    img[blade] = np.stack([175 + 40 * k, 186 + 36 * k, 200 + 30 * k, np.full_like(k, 255)], -1)[blade].astype(np.uint8)
    put(blade & (d > 0.35), (238, 244, 252))
    seg = blade & ((np.floor(t * 9) % 2) == 1) & (np.abs((t * 9) % 1 - 0.0) < 0.12)
    put(seg, (110, 118, 132))
    img = outline(img, (24, 26, 34, 255))
    Image.fromarray(img, "RGBA").save(os.path.join(ASSETS, "items", "odm_blade.png"))


def _main():
    build_entity()
    build_steam()
    build_items()
    build_rodreis()
    build_ymir()
    print("Aset dibuat di", os.path.normpath(ASSETS))



# ===================================================================== Titan Rod Reis

# (u, v, w, h, d) — harus sama persis dengan ModelTitanRodReis.java
ROD_BOXES = {
    "hips": (172, 37, 22, 11, 14),
    "s1": (92, 0, 24, 15, 14),
    "s2": (0, 0, 24, 15, 14),
    "s3": (0, 37, 24, 15, 14),
    "s4": (0, 72, 24, 15, 14),
    "s5": (84, 37, 24, 14, 14),
    "neck": (176, 0, 12, 9, 12),
    "head": (84, 72, 10, 10, 10),
    "jaw": (128, 72, 9, 3, 9),
    "arm": (0, 103, 6, 18, 6),
    "fore": (32, 103, 5, 16, 5),
    "hand": (180, 72, 8, 5, 12),
    "thigh": (60, 103, 6, 16, 6),
    "shin": (92, 103, 5, 14, 5),
    "foot": (220, 72, 7, 3, 11),
}
ROD_TEX = 256

SPINE = ("s1", "s2", "s3", "s4", "s5")


def check_rod_layout():
    """Pastikan tidak ada kotak yang bertabrakan dan semuanya muat."""
    used = np.zeros((ROD_TEX, ROD_TEX), bool)
    for part, (u, v, w, h, d) in ROD_BOXES.items():
        bw, bh = 2 * d + 2 * w, d + h
        assert u + bw <= ROD_TEX and v + bh <= ROD_TEX, f"{part} keluar atlas"
        area = used[v:v + bh, u:u + bw]
        assert not area.any(), f"{part} bertabrakan dengan kotak lain"
        area[:] = True


# palet daging pucat (sesuai video referensi: titan Rod Reis berwarna pink pucat, bukan merah otot)
F_DARK = np.array([128, 74, 64], np.float32)
F_BASE = np.array([206, 148, 128], np.float32)
F_HIGH = np.array([238, 198, 176], np.float32)
F_RIB = np.array([236, 206, 184], np.float32)
CAVITY = np.array([52, 12, 12], np.float32)
ORGAN = np.array([128, 40, 36], np.float32)
ORGAN_HI = np.array([176, 74, 64], np.float32)


def flesh(w, h, angle=0.0, bundle=8.0):
    """Serat otot yang diwarnai ulang jadi daging pucat."""
    col = muscle(w, h, angle=angle, bundle=bundle)
    t = np.clip((col[..., 0] - DARK[0]) / (HIGH[0] - DARK[0]), 0, 1)
    t = 0.35 + 0.65 * t
    return np.where(t[..., None] < 0.5, lerp3(F_DARK, F_BASE, t / 0.5), lerp3(F_BASE, F_HIGH, (t - 0.5) / 0.5))


def ribs(col, pitch, axis_x=False, strength=0.85):
    """Rusuk menonjol berjajar (garis terang + alur gelap di bawahnya)."""
    h, w, _ = col.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    c = (xx if axis_x else yy) + (value_noise(xx / 9.0, yy / 9.0) - 0.5) * 1.5
    pos = (c / pitch) % 1.0
    ridge = np.clip(1 - np.abs(pos - 0.38) / 0.24, 0, 1) ** 1.3
    groove = np.clip(1 - np.abs(pos - 0.80) / 0.13, 0, 1)
    col = blend(col, ridge, F_RIB, strength)
    return blend(col, groove, F_DARK * 0.62, 0.8)


def cavity(w, h, frame, top=False, bottom=False):
    """Perut terbuka: rongga gelap berisi usus melingkar, dibingkai daging."""
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
    col = np.zeros((h, w, 3), np.float32) + CAVITY
    # usus: tabung bergelombang
    n1 = value_noise(xx / 6.0, yy / 6.0)
    tube = np.sin(yy / (1.3 * D) * math.pi + np.sin(xx / (2.2 * D)) * 2.2 + n1 * 3.0)
    t = np.clip(tube, 0, 1) ** 0.7
    col = lerp3(CAVITY, ORGAN, t)
    col = blend(col, np.clip(tube - 0.75, 0, 1) * 4, ORGAN_HI, 0.7)
    # rongga menyambung antar ruas: bingkai hanya di kiri-kanan (+ atas/bawah di ujung rongga)
    edges = [xx, w - xx]
    if top:
        edges.append(yy)
    if bottom:
        edges.append(h - yy)
    inner = np.minimum.reduce(edges)
    shade = np.clip(inner / (frame * 2.0), 0.35, 1.0)
    col = col * shade[..., None]
    fr = flesh(w, h, bundle=6)
    edge = np.clip((frame - inner) / 1.5, 0, 1)
    col = col * (1 - edge[..., None]) + fr * edge[..., None]
    # tulang rusuk melintang di tepi atas/bawah rongga
    return col


def rod_face(part, face, w, h):
    """w,h dalam piksel."""
    U = D
    if part in SPINE or part == "hips":
        if face == "back":
            # punggung: deretan tulang rusuk + ruas tulang belakang di tengah
            col = ribs(flesh(w, h, angle=90, bundle=7), 3.0 * U, strength=0.7)
            xx = np.mgrid[0:h, 0:w][1].astype(np.float32)
            yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
            spine = np.clip(1 - np.abs(xx - w / 2) / (1.6 * U), 0, 1)
            seg = 0.55 + 0.45 * np.abs(np.sin(yy / U * 1.35))
            col = blend(col, spine * seg, F_RIB * 1.02, 0.9)
            col = blend(col, np.clip(1 - np.abs(np.abs(xx - w / 2) - 1.8 * U) / (0.35 * U), 0, 1), F_DARK * 0.55, 0.7)
            return ao(col, edge=1.6 * U, top_light=0.05)
        if face == "front":
            if part in ("s1", "s2", "s3", "s4"):
                return cavity(w, h, 2.2 * U, top=part == "s4", bottom=part == "s1")
            if part == "hips":
                return ao(ribs(flesh(w, h, bundle=6), 2.0 * U, strength=0.4) * 0.92, edge=1.4 * U)
            # dada atas
            col = ribs(flesh(w, h, bundle=7), 2.4 * U, strength=0.55)
            return ao(col, edge=1.4 * U)
        if face in ("left", "right"):
            col = ribs(flesh(w, h, angle=90, bundle=6), 3.0 * U, strength=0.45)
            return ao(col, edge=1.2 * U)
        return ao(flesh(w, h, angle=45, bundle=7) * (0.95 if face == "top" else 0.8), edge=1.2 * U, top_light=0)

    if part == "neck":
        col = ribs(flesh(w, h, bundle=5), 1.8 * U, strength=0.5)
        if face == "back":
            # TENGKUK: titik lemah, tendon pucat berbentuk berlian
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
            diamond = 1.0 - (np.abs(xx + 0.5 - w / 2) / (w * 0.44) + np.abs(yy + 0.5 - h / 2) / (h * 0.46))
            col = blend(col, np.clip(diamond * 6, 0, 1), [250, 226, 206], 0.8)
            col = blend(col, np.clip(diamond * 6 - 3, 0, 1), [200, 70, 60], 0.55)
        return ao(col, edge=1.0 * U)

    if part == "head":
        # wajah kecil merah tanpa kulit (seperti di video), menghadap tanah saat merangkak
        red = muscle(w, h, angle=0, bundle=5) * 0.85
        if face == "front":
            col = red
            for ex in (w * 0.30, w * 0.70):
                col = blend(col, ellipse_mask(w, h, ex, 3.0 * U, 1.2 * U, 0.9 * U, soft=4), DARK * 0.3, 0.95)
                col = blend(col, ellipse_mask(w, h, ex, 3.1 * U, 0.5 * U, 0.36 * U, soft=1.0), [226, 212, 186], 1.0)
                col = blend(col, ellipse_mask(w, h, ex, 3.15 * U, 0.22 * U, 0.22 * U, soft=0.8), [26, 14, 8], 1.0)
            col = blend(col, line_mask(w, h, w / 2, 3.6 * U, w / 2, 6.0 * U, 1.0 * U), HIGH * 0.9, 0.6)
            col = teeth_row(col, 7.2 * U, h, x0=0.6 * U, x1=w - 0.6 * U, tooth=1.0)
            return ao(col, edge=1.0 * U)
        if face in ("left", "right"):
            return ao(blend(red, np.ones((h, w), np.float32) * 0.0, F_BASE, 0), edge=1.0 * U)
        if face == "bottom":
            col = np.full((h, w, 3), [78, 16, 18], np.float32)
            return blend(col, ellipse_mask(w, h, w / 2, h * 0.5, w * 0.42, h * 0.38, soft=8), [150, 52, 56], 0.85)
        return ao(flesh(w, h, bundle=6), edge=1.0 * U)

    if part == "jaw":
        red = muscle(w, h, angle=0, bundle=4) * 0.85
        if face in ("front", "left", "right"):
            col = teeth_row(red, 0, 1.6 * U, x0=0, x1=w, tooth=1.0, gum_top=False)
            return ao(col, edge=0.7 * U)
        if face == "top":
            col = np.full((h, w, 3), [86, 20, 22], np.float32)
            return blend(col, ellipse_mask(w, h, w / 2, h * 0.55, w * 0.38, h * 0.34, soft=6), [158, 58, 60], 0.85)
        return ao(red * 0.85, edge=0.7 * U)

    if part in ("arm", "fore", "thigh", "shin"):
        # anggota badan panjang kurus: daging pucat, sendi bertulang
        col = flesh(w, h, angle=0, bundle=5)
        yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
        col = blend(col, np.clip(1 - np.abs(yy - 1.0 * U) / (0.8 * U), 0, 1), F_RIB, 0.6)
        col = blend(col, np.clip(1 - np.abs(yy - (h - 1.0 * U)) / (0.8 * U), 0, 1), F_RIB, 0.6)
        if part in ("fore", "shin") and face == "front":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.7 * U), F_RIB, 0.5)
        return ao(col, edge=0.9 * U)

    if part in ("hand", "foot"):
        col = flesh(w, h, angle=0, bundle=4)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        if face == "bottom":
            col = col * 0.8
        if face == "front" or (part == "hand" and face in ("left", "right")):
            seg = ((xx / (w / 4.0)) % 1.0)
            col = np.where(((seg < 0.14) & (yy > h * 0.3))[..., None], (F_DARK * 0.6)[None, None, :], col)
            col = np.where(((yy > h - 0.9 * U) & (seg >= 0.14))[..., None], (F_RIB * 0.95)[None, None, :], col)
        return ao(col, edge=0.7 * U)

    return ao(flesh(w, h))


def rod_glow(part, face, w, h):
    U = D
    g = np.zeros((h, w, 3), np.float32)
    if part == "head" and face == "front":
        for ex in (w * 0.30, w * 0.70):
            g = blend(g, ellipse_mask(w, h, ex, 3.1 * U, 0.9 * U, 0.7 * U, soft=4), [255, 140, 50], 0.5)
            g = blend(g, ellipse_mask(w, h, ex, 3.1 * U, 0.5 * U, 0.36 * U, soft=1.0), [255, 238, 180], 1.0)
    if part == "jaw" and face == "top":
        g = blend(g, np.ones((h, w), np.float32), [130, 42, 10], 0.65)
    if part in ("s1", "s2", "s3", "s4") and face == "front":
        # rongga perut membara redup (Rod Reis sangat panas)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
        inner = np.minimum(xx, w - xx)
        m = np.clip((inner - 2.2 * U) / (2.0 * U), 0, 1) * (0.5 + 0.5 * value_noise(xx / 5.0, yy / 5.0))
        g = blend(g, m, [150, 46, 12], 0.55)
    return g


def build_rodreis():
    check_rod_layout()
    n = ROD_TEX * D
    tex = np.zeros((n, n, 4), np.float32)
    glow = np.zeros((n, n, 4), np.float32)
    for part, (u, v, w, h, d) in ROD_BOXES.items():
        for face, (fu, fv, fw, fh) in face_rects(u, v, w, h, d).items():
            pw, ph = int(fw * D), int(fh * D)
            if pw <= 0 or ph <= 0:
                continue
            col = rod_face(part, face, pw, ph)
            col = col * (0.96 + 0.08 * RNG.random()) + (RNG.random((ph, pw, 1)) - 0.5) * 6
            x0, y0 = int(fu * D), int(fv * D)
            tex[y0:y0 + ph, x0:x0 + pw, :3] = col
            tex[y0:y0 + ph, x0:x0 + pw, 3] = 255
            glow[y0:y0 + ph, x0:x0 + pw, :3] = rod_glow(part, face, pw, ph)
            glow[y0:y0 + ph, x0:x0 + pw, 3] = 255
    out = Image.fromarray(np.clip(tex, 0, 255).astype(np.uint8), "RGBA")
    rgb = out.convert("RGB").filter(ImageFilter.UnsharpMask(radius=1.2, percent=55, threshold=2))
    out = Image.merge("RGBA", (*rgb.split(), out.split()[3]))
    os.makedirs(os.path.join(ASSETS, "entity"), exist_ok=True)
    out.save(os.path.join(ASSETS, "entity", "titan_rodreis.png"), optimize=True)
    Image.fromarray(np.clip(glow, 0, 255).astype(np.uint8), "RGBA").save(
        os.path.join(ASSETS, "entity", "titan_rodreis_glow.png"), optimize=True)

    # ikon pemanggil: kristal tulang keunguan
    img = np.zeros((16, 16, 4), np.uint8)
    yy, xx = np.mgrid[0:16, 0:16].astype(np.float32) + 0.5
    gem = (np.abs(xx - 8) / 5.0 + np.abs(yy - 8) / 6.8) <= 1.0
    col = np.zeros((16, 16, 3), np.float32)
    col[:] = (74, 36, 58)
    col[xx < 8] = (112, 52, 80)
    col[(xx < 8) & (yy < 7)] = (170, 96, 126)
    col[(xx >= 8) & (yy < 7)] = (126, 60, 92)
    col[(yy > 11)] = (48, 20, 36)
    img[gem, :3] = col[gem].astype(np.uint8)
    img[gem, 3] = 255
    for (px, py) in ((5, 4), (6, 4), (5, 5)):
        img[py, px] = (236, 214, 220, 255)
    for (px, py) in ((9, 9), (7, 11), (10, 7)):
        img[py, px] = (232, 226, 198, 255)
    img = outline(img, (26, 12, 22, 255))
    Image.fromarray(img, "RGBA").save(os.path.join(ASSETS, "items", "rodreis_spawner.png"))


# ===================================================================== Titan Ymir Fritz

# (u, v, w, h, d) — harus sama persis dengan ModelTitanYmir.java (atlas 128x128 unit)
YMIR_BOXES = {
    "head": (0, 0, 8, 9, 8),
    "jaw": (36, 0, 7, 2, 6),
    "neck": (66, 0, 5, 4, 5),
    "bust": (96, 0, 12, 5, 2),
    "chest": (0, 18, 15, 13, 8),
    "abdomen": (54, 18, 11, 9, 6),
    "shoulder": (88, 18, 5, 4, 5),
    "pelvis": (0, 41, 15, 5, 8),
    "upper_arm": (48, 41, 4, 16, 4),
    "forearm": (66, 41, 3, 15, 3),
    "hand": (80, 41, 3, 5, 4),
    "thigh": (98, 41, 6, 13, 6),
    "shin": (0, 62, 4, 10, 4),
    "foot": (20, 62, 4, 2, 7),
    "hair_top": (0, 80, 9, 3, 10),
    "hair_back": (40, 80, 10, 24, 3),
    "hair_side": (68, 80, 1, 13, 6),
}

S_DARK = np.array([146, 100, 82], np.float32)
S_BASE = np.array([214, 172, 144], np.float32)
S_HIGH = np.array([242, 212, 186], np.float32)
HAIR_D = np.array([104, 80, 50], np.float32)
HAIR_B = np.array([190, 158, 104], np.float32)
HAIR_H = np.array([236, 212, 158], np.float32)


def check_layout(boxes, size):
    used = np.zeros((size, size), bool)
    for part, (u, v, w, h, d) in boxes.items():
        bw, bh = 2 * d + 2 * w, d + h
        assert u + bw <= size and v + bh <= size, f"{part} keluar atlas"
        area = used[v:v + bh, u:u + bw]
        assert not area.any(), f"{part} bertabrakan dengan kotak lain"
        area[:] = True


def skin(w, h, angle=0.0, bundle=10.0):
    """Kulit pucat dengan lekuk otot samar di bawahnya."""
    col = muscle(w, h, angle=angle, bundle=bundle)
    t = np.clip((col[..., 0] - DARK[0]) / (HIGH[0] - DARK[0]), 0, 1)
    t = 0.52 + 0.18 * (t - 0.5) + 0.16 * (smooth_noise(w, h, 12) - 0.5)
    return np.where(t[..., None] < 0.5, lerp3(S_DARK, S_BASE, t / 0.5), lerp3(S_BASE, S_HIGH, (t - 0.5) / 0.5))


def hair(w, h, vertical=True):
    """Helai rambut panjang: garis-garis memanjang dengan kilau lembut."""
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    off = RNG.uniform(0, 300)
    a = xx if vertical else yy
    b = yy if vertical else xx
    strand = value_noise(a / 1.4 + off, b / 40.0)
    clump = value_noise(a / 7.0 + off, b / 60.0)
    t = np.clip(0.25 + 0.5 * strand + 0.35 * (clump - 0.5), 0, 1)
    col = np.where(t[..., None] < 0.5, lerp3(HAIR_D, HAIR_B, t / 0.5), lerp3(HAIR_B, HAIR_H, (t - 0.5) / 0.5))
    sheen = np.exp(-((b / max(1, h if vertical else w) - 0.22) / 0.06) ** 2)
    return blend(col, sheen * (0.5 + 0.5 * strand), HAIR_H, 0.35)


def ymir_face(part, face, w, h):
    U = D
    if part.startswith("hair"):
        col = hair(w, h, vertical=face not in ("top", "bottom"))
        if part == "hair_back" and face == "back":
            # ujung rambut sedikit bergerigi
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
            tip = yy > h - (1.2 + 1.0 * value_noise(xx / 3.0, 0.5)) * U
            col = np.where(tip[..., None], col * 0.75, col)
        return ao(col, edge=0.8 * U, top_light=0.18)

    if part == "head":
        if face in ("top", "back"):
            return ao(hair(w, h, vertical=face == "back"), edge=0.8 * U)
        col = skin(w, h, bundle=6)
        if face == "front":
            # poni: rambut menutupi dahi, belah di tengah
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
            fringe = yy < (1.6 + 0.9 * np.abs(xx - w / 2) / (w / 2)) * U
            col = np.where(fringe[..., None], hair(w, h), col)
            # mata cekung yang menyala pucat
            for ex in (w * 0.30, w * 0.70):
                col = blend(col, ellipse_mask(w, h, ex, 3.6 * U, 1.3 * U, 0.8 * U, soft=4), S_DARK * 0.45, 0.9)
                col = blend(col, ellipse_mask(w, h, ex, 3.65 * U, 0.6 * U, 0.34 * U, soft=1.0), [226, 244, 246], 1.0)
                col = blend(col, ellipse_mask(w, h, ex, 3.7 * U, 0.2 * U, 0.2 * U, soft=0.8), [40, 70, 80], 1.0)
            # hidung
            col = blend(col, line_mask(w, h, w / 2, 4.0 * U, w / 2, 5.6 * U, 0.8 * U), S_HIGH, 0.5)
            col = blend(col, ellipse_mask(w, h, w / 2, 5.8 * U, 0.8 * U, 0.35 * U, soft=1.5), S_DARK, 0.6)
            # senyum titan: pipi tanpa kulit, gigi terlihat sampai ke samping
            col = blend(col, ellipse_mask(w, h, w * 0.16, 7.2 * U, 0.9 * U, 0.7 * U, soft=3), BASE, 0.8)
            col = blend(col, ellipse_mask(w, h, w * 0.84, 7.2 * U, 0.9 * U, 0.7 * U, soft=3), BASE, 0.8)
            col = teeth_row(col, 6.9 * U, 7.6 * U, x0=w * 0.14, x1=w * 0.86, tooth=0.7)
            return ao(col, edge=0.9 * U)
        if face in ("left", "right"):
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
            # rambut menutupi bagian belakang sisi kepala
            back = xx > w * 0.45 if face == "left" else xx < w * 0.55
            col = np.where((back | (yy < 2.0 * U))[..., None], hair(w, h), col)
            col = blend(col, ellipse_mask(w, h, w * (0.18 if face == "left" else 0.82), 7.2 * U, 1.6 * U, 1.0 * U, soft=3), BASE, 0.85)
            return ao(col, edge=0.9 * U)
        return ao(col * 0.8, edge=0.9 * U)

    if part == "jaw":
        col = skin(w, h, bundle=5)
        if face in ("front", "left", "right"):
            col = teeth_row(col, 0, 0.6 * U, x0=w * 0.1, x1=w * 0.9, tooth=0.7, gum_top=False)
        if face == "top":
            col = np.full((h, w, 3), [96, 28, 30], np.float32)
        return ao(col, edge=0.6 * U)

    if part == "neck":
        col = skin(w, h, bundle=5)
        if face == "back":
            # TENGKUK: titik lemah
            yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
            diamond = 1.0 - (np.abs(xx + 0.5 - w / 2) / (w * 0.44) + np.abs(yy + 0.5 - h / 2) / (h * 0.46))
            col = blend(col, np.clip(diamond * 6, 0, 1), [236, 190, 168], 0.8)
            col = blend(col, np.clip(diamond * 6 - 3, 0, 1), [196, 84, 70], 0.55)
        if face == "front":
            col = blend(col, line_mask(w, h, w * 0.3, 0, w * 0.45, h, 0.6 * U), S_DARK, 0.35)
            col = blend(col, line_mask(w, h, w * 0.7, 0, w * 0.55, h, 0.6 * U), S_DARK, 0.35)
        return ao(col, edge=0.8 * U)

    if part == "chest":
        col = skin(w, h, bundle=9)
        if face == "front":
            # tulang selangka
            col = blend(col, line_mask(w, h, w * 0.08, 1.2 * U, w * 0.45, 1.8 * U, 0.7 * U), S_HIGH, 0.6)
            col = blend(col, line_mask(w, h, w * 0.92, 1.2 * U, w * 0.55, 1.8 * U, 0.7 * U), S_HIGH, 0.6)
            col = blend(col, line_mask(w, h, w / 2, 9.0 * U, w / 2, h, 0.7 * U), S_DARK, 0.3)
        if face == "back":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.8 * U), S_DARK, 0.35)
            for sx in (0.3, 0.7):
                col = blend(col, ellipse_mask(w, h, w * sx, 4.0 * U, 2.5 * U, 2.0 * U, soft=8), S_HIGH, 0.3)
        return ao(col, edge=1.4 * U)

    if part == "bust":
        col = skin(w, h, bundle=8)
        if face == "front":
            for sx in (0.27, 0.73):
                col = blend(col, ellipse_mask(w, h, w * sx, h * 0.45, w * 0.22, h * 0.48, soft=6), S_HIGH, 0.4)
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.6 * U), S_DARK, 0.5)
        return ao(col, edge=0.6 * U)

    if part == "abdomen":
        col = skin(w, h, bundle=8)
        if face == "front":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h * 0.8, 0.5 * U), S_DARK, 0.3)
            col = blend(col, ellipse_mask(w, h, w / 2, h * 0.62, 0.45 * U, 0.6 * U, soft=1.2), S_DARK * 0.7, 0.8)
        return ao(col, edge=1.2 * U)

    if part == "pelvis":
        return ao(skin(w, h, bundle=8) * (0.92 if face == "bottom" else 1.0), edge=1.0 * U)

    if part in ("upper_arm", "forearm", "thigh", "shin", "shoulder"):
        col = skin(w, h, bundle=6)
        if part in ("forearm", "shin") and face == "front":
            col = blend(col, line_mask(w, h, w / 2, 0, w / 2, h, 0.6 * U), S_HIGH, 0.35)
        return ao(col, edge=0.9 * U)

    if part in ("hand", "foot"):
        col = skin(w, h, bundle=4)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        if face == "front" or (part == "hand" and face in ("left", "right")):
            seg = ((xx / (w / 4.0)) % 1.0)
            col = np.where(((seg < 0.14) & (yy > h * 0.35))[..., None], (S_DARK * 0.8)[None, None, :], col)
        return ao(col, edge=0.6 * U)

    return ao(skin(w, h))


def ymir_glow(part, face, w, h):
    U = D
    g = np.zeros((h, w, 3), np.float32)
    if part == "head" and face == "front":
        for ex in (w * 0.30, w * 0.70):
            g = blend(g, ellipse_mask(w, h, ex, 3.65 * U, 1.0 * U, 0.6 * U, soft=4), [60, 170, 220], 0.55)
            g = blend(g, ellipse_mask(w, h, ex, 3.65 * U, 0.6 * U, 0.34 * U, soft=1.0), [200, 250, 255], 1.0)
    return g


def build_ymir():
    check_layout(YMIR_BOXES, TW)
    tex = np.zeros((TH * D, TW * D, 4), np.float32)
    glow = np.zeros((TH * D, TW * D, 4), np.float32)
    for part, (u, v, w, h, d) in YMIR_BOXES.items():
        for face, (fu, fv, fw, fh) in face_rects(u, v, w, h, d).items():
            pw, ph = int(fw * D), int(fh * D)
            if pw <= 0 or ph <= 0:
                continue
            col = ymir_face(part, face, pw, ph)
            col = col * (0.97 + 0.06 * RNG.random()) + (RNG.random((ph, pw, 1)) - 0.5) * 5
            x0, y0 = int(fu * D), int(fv * D)
            tex[y0:y0 + ph, x0:x0 + pw, :3] = col
            tex[y0:y0 + ph, x0:x0 + pw, 3] = 255
            glow[y0:y0 + ph, x0:x0 + pw, :3] = ymir_glow(part, face, pw, ph)
            glow[y0:y0 + ph, x0:x0 + pw, 3] = 255
    out = Image.fromarray(np.clip(tex, 0, 255).astype(np.uint8), "RGBA")
    rgb = out.convert("RGB").filter(ImageFilter.UnsharpMask(radius=1.2, percent=50, threshold=2))
    out = Image.merge("RGBA", (*rgb.split(), out.split()[3]))
    out.save(os.path.join(ASSETS, "entity", "titan_ymir.png"), optimize=True)
    Image.fromarray(np.clip(glow, 0, 255).astype(np.uint8), "RGBA").save(
        os.path.join(ASSETS, "entity", "titan_ymir_glow.png"), optimize=True)

    # ikon: relik emas dengan helai rambut pirang
    img = np.zeros((16, 16, 4), np.uint8)
    yy, xx = np.mgrid[0:16, 0:16].astype(np.float32) + 0.5
    orb = ((xx - 8) ** 2 + (yy - 8) ** 2) <= 30
    col = np.zeros((16, 16, 3), np.float32) + (176, 136, 52)
    col[(xx + yy) < 14] = (232, 200, 104)
    col[(xx + yy) > 19] = (120, 86, 30)
    img[orb, :3] = col[orb].astype(np.uint8)
    img[orb, 3] = 255
    for (px, py) in ((6, 7), (10, 7)):
        img[py, px] = (200, 250, 255, 255)
    for i in range(5):
        img[9 + i // 2, 4 + i * 2] = (236, 212, 158, 255)
    img = outline(img, (40, 26, 8, 255))
    Image.fromarray(img, "RGBA").save(os.path.join(ASSETS, "items", "ymir_spawner.png"))


if __name__ == "__main__":
    _main()
