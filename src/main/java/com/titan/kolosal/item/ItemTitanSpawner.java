package com.titan.kolosal.item;

import java.util.List;

import com.titan.kolosal.entity.EntityTitanKolosal;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Memanggil Titan Kolosal liar 28 blok di depan pemain (supaya tidak kena ledakan). */
public class ItemTitanSpawner extends Item {
    public ItemTitanSpawner() {
        this.maxStackSize = 16;
    }

    public static EntityTitanKolosal spawnWildTitan(World w, double px, double py, double pz, float yaw) {
        double r = Math.toRadians(yaw);
        double x = px - Math.sin(r) * 28.0D;
        double z = pz + Math.cos(r) * 28.0D;
        int y = w.getTopSolidOrLiquidBlock(MathHelper.floor_double(x), MathHelper.floor_double(z));
        if (y <= 0) y = MathHelper.floor_double(py);
        EntityTitanKolosal t = new EntityTitanKolosal(w);
        t.setLocationAndAngles(x, y, z, yaw + 180.0F, 0.0F);
        t.rotationYawHead = t.renderYawOffset = yaw + 180.0F;
        w.spawnEntityInWorld(t);
        return t;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (!w.isRemote) {
            spawnWildTitan(w, p.posX, p.posY, p.posZ, p.rotationYaw);
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "Titan Kolosal 60M telah muncul! Incar TENGKUK-nya!"));
            if (!p.capabilities.isCreativeMode) stack.stackSize--;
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
        list.add(EnumChatFormatting.GRAY + "Klik kanan: panggil titan liar");
        list.add(EnumChatFormatting.DARK_RED + "Muncul 28 blok di depanmu");
    }
}
