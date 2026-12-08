package com.nuklir.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * Daftar posisi semua Bom Nuklir di satu dimensi, disimpan bersama world.
 *
 * Perlu supaya detonator bisa menyalakan bom yang sangat jauh: bom di chunk yang tidak dimuat
 * tidak ada di daftar TileEntity, jadi posisinya harus diingat sendiri.
 */
public class NukeBombRegistry extends WorldSavedData {
    private static final String NAME = "nuklir_bombs";
    private final Set<Long> bombs = new HashSet<Long>();

    public NukeBombRegistry(String name) {
        super(name);
    }

    public static NukeBombRegistry get(World w) {
        NukeBombRegistry r = (NukeBombRegistry) w.perWorldStorage.loadData(NukeBombRegistry.class, NAME);
        if (r == null) {
            r = new NukeBombRegistry(NAME);
            w.perWorldStorage.setData(NAME, r);
        }
        return r;
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x + 30000000) << 34) | ((long) (z + 30000000) << 8) | (long) (y & 255);
    }

    public static int unpackX(long k) {
        return (int) (k >>> 34) - 30000000;
    }

    public static int unpackZ(long k) {
        return (int) ((k >>> 8) & 0x3FFFFFFL) - 30000000;
    }

    public static int unpackY(long k) {
        return (int) (k & 255L);
    }

    public void add(int x, int y, int z) {
        if (this.bombs.add(Long.valueOf(pack(x, y, z)))) this.markDirty();
    }

    public void remove(int x, int y, int z) {
        if (this.bombs.remove(Long.valueOf(pack(x, y, z)))) this.markDirty();
    }

    public List<Long> all() {
        return new ArrayList<Long>(this.bombs);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.bombs.clear();
        int[] xs = tag.getIntArray("X"), ys = tag.getIntArray("Y"), zs = tag.getIntArray("Z");
        int n = Math.min(xs.length, Math.min(ys.length, zs.length));
        for (int i = 0; i < n; i++) this.bombs.add(Long.valueOf(pack(xs[i], ys[i], zs[i])));
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        int n = this.bombs.size(), i = 0;
        int[] xs = new int[n], ys = new int[n], zs = new int[n];
        for (Long k : this.bombs) {
            xs[i] = unpackX(k.longValue());
            ys[i] = unpackY(k.longValue());
            zs[i] = unpackZ(k.longValue());
            i++;
        }
        tag.setIntArray("X", xs);
        tag.setIntArray("Y", ys);
        tag.setIntArray("Z", zs);
    }
}
