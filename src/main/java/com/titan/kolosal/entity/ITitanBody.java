package com.titan.kolosal.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

/**
 * Titan yang terlalu besar untuk satu kotak tabrakan: tubuhnya dipecah jadi
 * beberapa kotak supaya bisa dipukul per bagian (termasuk tengkuk).
 */
public interface ITitanBody {
    AxisAlignedBB[] getPartBoxes();

    boolean canPlayerReach(EntityPlayer p);
}
