package com.nuklir.block;

import net.minecraft.tileentity.TileEntity;

/** Penanda saja, supaya detonator bisa menemukan bom tanpa memindai jutaan blok. Tidak nge-tick. */
public class TileEntityNukeBomb extends TileEntity {
    @Override
    public boolean canUpdate() {
        return false;
    }
}
