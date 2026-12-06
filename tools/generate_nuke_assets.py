#!/usr/bin/env python3
"""
Generator aset addon Nuklir (texture blok bom, ikon detonator, partikel, bola api).

Hasilnya sudah di-commit, jadi build TIDAK butuh Python.
Jalankan ulang hanya kalau mau mengubah texture:

    pip install pillow numpy
    python3 tools/generate_nuke_assets.py
"""
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "nuklir", "textures")
RNG = np.random.default_rng(1945)


def save(arr, *parts):
    path = os.path.join(ASSETS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").save(path, optimize=True)


def grid(n):
    yy, xx = np.mgrid[0:n, 0:n].astype(np.float32)
    return xx + 0.5, yy + 0.5


def rgba(n, color):
    out = np.zeros((n, n, 4), np.float32)
    out[..., :3] = color
    out[..., 3] = 255
    return out


def blend(img, mask, color, alpha=1.0):
    m = (np.clip(mask, 0, 1) * alpha)[..., None]
    img[..., :3] = img[..., :3] * (1 - m) + np.asarray(color, np.float32)[None, None, :] * m
    img[..., 3] = np.maximum(img[..., 3], (np.clip(mask, 0, 1) * alpha) * 255)
    return img


def noise(n, scale, seed=0):
    g = np.random.default_rng(1000 + seed).random((max(2, int(n / scale)) + 1,) * 2).astype(np.float32)
    return np.asarray(Image.fromarray((g * 255).astype(np.uint8), "L").resize((n, n), Image.BICUBIC), np.float32) / 255.0


def trefoil(n, cx, cy, outer, inner, hub):
    """Mask simbol radiasi: tiga bilah 60 derajat + lingkaran tengah."""
    xx, yy = grid(n)
    dx, dy = xx - cx, yy - cy
    r = np.sqrt(dx * dx + dy * dy)
    ang = (np.degrees(np.arctan2(dy, dx)) + 450.0) % 120.0
    blade = (ang < 60.0) & (r >= inner) & (r <= outer)
    return np.clip(blade.astype(np.float32) + (r <= hub).astype(np.float32), 0, 1)


def plate(n, base, seed):
    """Pelat logam dengan goresan halus dan baut di sudut."""
    img = rgba(n, base)
    nz = noise(n, max(2.0, n / 12.0), seed) * 0.5 + noise(n, 2.0, seed + 1) * 0.5
    img[..., :3] *= (0.86 + 0.28 * nz)[..., None]
    xx, yy = grid(n)
    # bevel tepi
    edge = np.minimum.reduce([xx, n - xx, yy, n - yy])
    img[..., :3] *= np.clip(0.62 + edge / (n * 0.14), 0, 1.18)[..., None]
    for bx in (n * 0.11, n * 0.89):
        for by in (n * 0.11, n * 0.89):
            d = np.sqrt((xx - bx) ** 2 + (yy - by) ** 2)
            img = blend(img, np.clip((n * 0.055 - d) * 2, 0, 1), (168, 172, 180))
            img = blend(img, np.clip((n * 0.03 - d) * 2, 0, 1), (96, 100, 108))
    return img


def build_block():
    n = 32
    xx, yy = grid(n)

    # --- sisi: pelat gelap, pita bahaya di atas-bawah, lingkaran kuning + trefoil hitam di tengah
    img = plate(n, (68, 72, 78), 1)
    stripes = (np.floor((xx + yy) / (n * 0.10)) % 2) == 0
    for y0, y1 in ((0.0, 0.195), (0.805, 1.0)):
        band = (yy > n * y0) & (yy < n * y1)
        img = blend(img, (band & stripes).astype(np.float32), (236, 198, 34))
        img = blend(img, (band & ~stripes).astype(np.float32), (24, 22, 24))
    img = blend(img, (np.abs(yy - n * 0.195) < 1.0).astype(np.float32), (44, 42, 44))
    img = blend(img, (np.abs(yy - n * 0.805) < 1.0).astype(np.float32), (44, 42, 44))

    d = np.sqrt((xx - n / 2) ** 2 + (yy - n / 2) ** 2)
    img = blend(img, np.clip((n * 0.285 - d) * 2.0, 0, 1), (236, 198, 34))
    img = blend(img, np.clip(1 - np.abs(d - n * 0.285) * 1.5, 0, 1), (28, 26, 26))
    img = blend(img, trefoil(n, n * 0.5, n * 0.5, n * 0.245, n * 0.098, n * 0.062), (22, 20, 20))
    save(img, "blocks", "nuke_side.png")

    # --- atas: pelat dengan palka bundar, trefoil kuning besar, lampu merah di sudut
    img = plate(n, (86, 90, 96), 2)
    img = blend(img, np.clip((n * 0.42 - d) * 2, 0, 1), (54, 56, 62), 0.9)
    img = blend(img, np.clip(1 - np.abs(d - n * 0.42) * 1.6, 0, 1), (152, 157, 164))
    img = blend(img, np.clip(1 - np.abs(d - n * 0.36) * 1.8, 0, 1), (112, 116, 124))
    img = blend(img, trefoil(n, n * 0.5, n * 0.5, n * 0.305, n * 0.122, n * 0.075), (236, 198, 34))
    for lx, ly in ((0.18, 0.18), (0.82, 0.18), (0.18, 0.82), (0.82, 0.82)):
        dl = np.sqrt((xx - n * lx) ** 2 + (yy - n * ly) ** 2)
        img = blend(img, np.clip((n * 0.05 - dl) * 2.4, 0, 1), (224, 56, 44))
        img = blend(img, np.clip((n * 0.022 - dl) * 2.4, 0, 1), (255, 184, 168))
    save(img, "blocks", "nuke_top.png")

    # --- bawah: pelat polos dengan rusuk
    img = plate(n, (60, 64, 70), 3)
    ribs = (np.floor(yy / (n * 0.18)) % 2) == 0
    img[..., :3] *= np.where(ribs, 1.1, 0.9)[..., None]
    save(img, "blocks", "nuke_bottom.png")


def build_detonator():
    n = 16
    img = np.zeros((n, n, 4), np.float32)
    xx, yy = grid(n)

    def put(mask, color):
        img[mask, :3] = color
        img[mask, 3] = 255

    # badan kotak
    body = (xx >= 2) & (xx <= 12) & (yy >= 6) & (yy <= 14)
    put(body, (78, 72, 64))
    put(body & (yy <= 7), (116, 108, 98))
    put(body & (xx >= 11), (50, 46, 42))
    put(body & (yy >= 13), (46, 42, 38))
    # pita bahaya kuning-hitam
    stripe = body & (yy >= 11) & (yy <= 12)
    put(stripe, (230, 192, 40))
    put(stripe & (((xx + yy) % 2) == 0), (34, 30, 28))
    # tombol merah besar
    put((xx >= 4) & (xx <= 9) & (yy >= 3) & (yy <= 5), (196, 40, 34))
    put((xx >= 4) & (xx <= 9) & (yy == 3), (250, 104, 88))
    put((xx >= 5) & (xx <= 8) & (yy == 5), (118, 16, 14))
    put((xx >= 5) & (xx <= 8) & (yy == 6), (164, 170, 178))
    # antena
    put((xx == 12) & (yy >= 1) & (yy <= 5), (158, 164, 172))
    put((xx == 12) & (yy == 1), (236, 198, 50))
    # lampu hijau
    put((xx == 4) & (yy == 9), (86, 238, 118))
    put((xx == 4) & (yy == 8), (36, 120, 60))

    a = img[..., 3] > 0
    pad = np.pad(a, 1)
    edge = (pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]) & ~a
    img[edge, :3] = (22, 20, 22)
    img[edge, 3] = 255
    save(img, "items", "detonator.png")


def build_puff():
    """Atlas 2x2 gumpalan asap lembut."""
    size = 64
    atlas = np.zeros((128, 128, 4), np.float32)
    xx, yy = grid(size)
    for i in range(4):
        dens = np.zeros((size, size), np.float32)
        for _ in range(11):
            cx, cy = 32 + RNG.normal(0, 7.5), 32 + RNG.normal(0, 7.5)
            r = RNG.uniform(8, 18)
            dens += np.exp(-(((xx - cx) ** 2 + (yy - cy) ** 2) / (2 * r * r))) * RNG.uniform(0.45, 1.0)
        dens *= 0.7 + 0.6 * noise(size, 7, 20 + i)
        rad = np.sqrt((xx - 32) ** 2 + (yy - 32) ** 2)
        dens *= np.clip((31 - rad) / 7, 0, 1)
        dens = np.clip(dens / dens.max(), 0, 1) ** 1.15
        shade = 0.80 + 0.20 * np.clip(1 - (yy - 8) / 56, 0, 1)
        ox, oy = (i % 2) * 64, (i // 2) * 64
        atlas[oy:oy + 64, ox:ox + 64, 0] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 1] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 2] = 255 * shade
        atlas[oy:oy + 64, ox:ox + 64, 3] = 255 * dens
    save(atlas, "fx", "puff.png")


def build_fireball():
    """Turbulensi mulus yang bisa di-tile, untuk permukaan bola api yang bergolak."""
    n = 256
    u = np.linspace(0, 1, n, endpoint=False)
    uu, vv = np.meshgrid(u, u)
    field = np.zeros((n, n), np.float32)
    total = 0.0
    for octave in range(1, 7):
        f = 2 ** octave
        amp = 1.0 / f
        for _ in range(3):
            fx, fy = RNG.integers(-f, f + 1, 2)
            if fx == 0 and fy == 0:
                fx = f
            ph = RNG.uniform(0, 2 * math.pi)
            # frekuensi bilangan bulat -> mulus saat di-tile
            field += amp * np.abs(np.sin(2 * math.pi * (fx * uu + fy * vv) + ph))
            total += amp
    field /= total
    field = np.clip((field - field.min()) / (field.max() - field.min()), 0, 1)
    field = field ** 1.35

    img = np.zeros((n, n, 4), np.float32)
    # putih panas di pusat gumpalan, merah gelap di alurnya
    img[..., 0] = 255 * np.clip(0.55 + 0.45 * field, 0, 1)
    img[..., 1] = 255 * np.clip(0.12 + 0.88 * field ** 1.7, 0, 1)
    img[..., 2] = 255 * np.clip(0.02 + 0.6 * field ** 3.5, 0, 1)
    img[..., 3] = 255 * np.clip(0.35 + 0.85 * field, 0, 1)
    save(img, "fx", "fireball.png")


if __name__ == "__main__":
    build_block()
    build_detonator()
    build_puff()
    build_fireball()
    print("Aset nuklir dibuat di", os.path.normpath(ASSETS))
