package com.nuklir.item;

import java.util.List;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;
import com.nuklir.block.BlockNukeBomb;
import com.nuklir.block.TileEntityNukeBomb;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** Klik kanan di udara: nyalakan semua Bom Nuklir dalam radius 64 blok. */
public class ItemDetonator extends Item {
    private static final int RANGE = 64;

    public ItemDetonator() {
        this.maxStackSize = 1;
        this.setMaxDamage(64);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote) {
            p.swingItem();
            return stack;
        }
        // bom punya TileEntity penanda, jadi cukup telusuri daftar TileEntity, bukan jutaan blok
        java.util.ArrayList<TileEntityNukeBomb> targets = new java.util.ArrayList<TileEntityNukeBomb>();
        for (Object o : w.loadedTileEntityList) {
            if (!(o instanceof TileEntityNukeBomb)) continue;
            TileEntityNukeBomb te = (TileEntityNukeBomb) o;
            if (p.getDistance(te.xCoord + 0.5D, te.yCoord + 0.5D, te.zCoord + 0.5D) <= RANGE) targets.add(te);
        }
        int found = 0;
        for (TileEntityNukeBomb te : targets) {
            if (w.getBlock(te.xCoord, te.yCoord, te.zCoord) != NuklirMod.blockNuke) continue;
            BlockNukeBomb.prime(w, te.xCoord, te.yCoord, te.zCoord, NuklirConfig.fuseTicks, p);
            found++;
        }
        if (found > 0) {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "" + found + " bom nuklir dinyalakan. LARI!"));
            stack.damageItem(1, p);
        } else {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + "Tidak ada bom nuklir dalam " + RANGE + " blok."));
        }
        p.swingItem();
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.rare;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.GRAY + "Klik kanan: nyalakan semua bom");
        list.add(EnumChatFormatting.GRAY + "nuklir dalam " + RANGE + " blok");
    }
}
