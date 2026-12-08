package com.nuklir.entity;

/**
 * Menelusuri titik grid (dx, dz) dari pusat ke luar, cincin demi cincin.
 *
 * Cincin ke-r berisi semua titik dengan r <= jarak < r+1. Hanya SATU cincin yang
 * disimpan di memori (sekitar 2*pi*r titik), jadi radius 3000 blok cuma butuh ~19 ribu
 * titik, bukan 28 juta seperti kalau semua kolom disortir di depan.
 */
public class RingWalker {
    private final int maxRing;
    private int ring = -1;
    private int[] xs = new int[64], zs = new int[64];
    private int count, index;

    public RingWalker(int maxRing) {
        this.maxRing = maxRing;
    }

    /** Mulai dari cincin tertentu (dipakai saat melanjutkan). */
    public void startAt(int r) {
        this.ring = Math.max(-1, Math.min(this.maxRing, r) - 1);
        this.count = this.index = 0;
    }

    /** Cincin dari titik yang akan dikeluarkan berikutnya; maxRing+1 kalau sudah habis. */
    public int peekRing() {
        while (this.index >= this.count) {
            if (this.ring >= this.maxRing) return this.maxRing + 1;
            fill(++this.ring);
        }
        return this.ring;
    }

    public boolean done() {
        return peekRing() > this.maxRing;
    }

    /** Pindah ke titik berikutnya. Panggil peekRing() dulu untuk memastikan masih ada. */
    public void advance() {
        this.index++;
    }

    public int x() {
        return this.xs[this.index];
    }

    public int z() {
        return this.zs[this.index];
    }

    private void fill(int r) {
        this.count = 0;
        this.index = 0;
        long lo = (long) r * r, hi = (long) (r + 1) * (r + 1);
        for (int dx = -r; dx <= r; dx++) {
            long dx2 = (long) dx * dx;
            long maxDz2 = hi - 1 - dx2;
            if (maxDz2 < 0) continue;
            long minDz2 = lo - dx2;
            int dzMin = minDz2 <= 0 ? 0 : isqrtCeil(minDz2);
            int dzMax = isqrtFloor(maxDz2);
            for (int dz = dzMin; dz <= dzMax; dz++) {
                add(dx, dz);
                if (dz != 0) add(dx, -dz);
            }
        }
    }

    private void add(int x, int z) {
        if (this.count == this.xs.length) {
            int[] nx = new int[this.count * 2], nz = new int[this.count * 2];
            System.arraycopy(this.xs, 0, nx, 0, this.count);
            System.arraycopy(this.zs, 0, nz, 0, this.count);
            this.xs = nx;
            this.zs = nz;
        }
        this.xs[this.count] = x;
        this.zs[this.count] = z;
        this.count++;
    }

    static int isqrtFloor(long v) {
        long s = (long) Math.sqrt((double) v);
        while (s * s > v) s--;
        while ((s + 1) * (s + 1) <= v) s++;
        return (int) s;
    }

    static int isqrtCeil(long v) {
        int s = isqrtFloor(v);
        return (long) s * s == v ? s : s + 1;
    }
}
