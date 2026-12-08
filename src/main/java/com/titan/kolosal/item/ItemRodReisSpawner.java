package com.titan.kolosal.item;

import java.util.List;

import com.titan.kolosal.entity.EntityTitanRodReis;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Memanggil Titan Rod Reis 40 blok di depan pemain. */
public class ItemRodReisSpawner extends Item {
    public ItemRodReisSpawner() {
        this.maxStackSize = 16;
    }

    public static EntityTitanRodReis spawn(World w, double px, double py, double pz, float yaw) {
        double r = Math.toRadians(yaw);
        double x = px - Math.sin(r) * 40.0D;
        double z = pz + Math.cos(r) * 40.0D;
        int y = w.getTopSolidOrLiquidBlock(MathHelper.floor_double(x), MathHelper.floor_double(z));
        if (y <= 0) y = MathHelper.floor_double(py);
        EntityTitanRodReis t = new EntityTitanRodReis(w);
        t.setLocationAndAngles(x, y, z, yaw + 180.0F, 0.0F);
        t.rotationYawHead = t.renderYawOffset = yaw + 180.0F;
        w.spawnEntityInWorld(t);
        return t;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote) {
            spawn(w, p.posX, p.posY, p.posZ, p.rotationYaw);
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.DARK_RED
                    + "Titan Rod Reis merangkak keluar! Jangan sampai dia berdiri."));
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
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.GRAY + "Klik kanan: panggil Titan Rod Reis");
        list.add(EnumChatFormatting.GOLD + "Merangkak 40 m, berdiri 120 m");
        list.add(EnumChatFormatting.DARK_RED + "Berdiri lalu menghantam tanah");
    }
}
