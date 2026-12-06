package com.nuklir.item;

import java.util.List;

import com.nuklir.NuklirConfig;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public class ItemBlockNuke extends ItemBlock {
    public ItemBlockNuke(Block block) {
        super(block);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.GRAY + "Klik kanan tangan kosong: ganti waktu ledak");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < NuklirConfig.fuseCount(); i++) {
            int sec = NuklirConfig.fuseSeconds(i);
            if (i > 0) sb.append(" / ");
            sb.append(sec >= 60 ? (sec / 60) + "m" : sec + "d");
        }
        list.add(EnumChatFormatting.GOLD + sb.toString());
        list.add(EnumChatFormatting.GRAY + "Nyalakan: redstone, pemantik, atau detonator");
    }
}
