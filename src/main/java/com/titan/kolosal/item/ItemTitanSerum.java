package com.titan.kolosal.item;

import java.util.List;

import com.titan.kolosal.entity.EntityTitanKolosal;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** Pemain berubah menjadi Titan Kolosal, didahului ledakan transformasi. */
public class ItemTitanSerum extends Item {
    public ItemTitanSerum() {
        this.maxStackSize = 8;
    }

    public static void transform(World w, EntityPlayer p) {
        EntityTitanKolosal t = new EntityTitanKolosal(w);
        t.setShifter(true);
        t.setLocationAndAngles(p.posX, p.boundingBox.minY, p.posZ, p.rotationYaw, 0.0F);
        t.rotationYawHead = t.renderYawOffset = p.rotationYaw;
        t.setPendingRider(p);
        t.setCustomNameTag(EnumChatFormatting.GOLD + "Titan Kolosal " + EnumChatFormatting.WHITE + "(" + p.getCommandSenderName() + ")");
        w.spawnEntityInWorld(t);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote) {
            if (p.ridingEntity != null) {
                p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "Turun dulu sebelum berubah!"));
                return stack;
            }
            transform(w, p);
            if (!p.capabilities.isCreativeMode) stack.stackSize--;
        }
        p.swingItem();
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.epic;
    }

    @Override
    public boolean hasEffect(ItemStack s, int pass) {
        return true;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.GOLD + "Klik kanan: BERUBAH jadi Titan Kolosal");
        list.add(EnumChatFormatting.GRAY + "WASD jalan, klik kiri pukul,");
        list.add(EnumChatFormatting.GRAY + "klik kanan uap panas, Shift keluar");
    }
}
