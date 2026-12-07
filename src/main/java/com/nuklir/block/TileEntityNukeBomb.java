package com.nuklir.block;

import net.minecraft.tileentity.TileEntity;

/**
 * Penanda saja, tidak nge-tick. Saat dimuat, posisinya dicatat ke {@link NukeBombRegistry}
 * (bom lama dari versi sebelumnya ikut tercatat begitu chunk-nya pernah dimuat).
 */
public class TileEntityNukeBomb extends TileEntity {
    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (this.worldObj != null && !this.worldObj.isRemote) {
            NukeBombRegistry.get(this.worldObj).add(this.xCoord, this.yCoord, this.zCoord);
        }
    }
}
