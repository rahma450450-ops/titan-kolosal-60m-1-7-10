package com.titan.kolosal.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Pedang ODM: dash ke arah pandangan, jangkauan +2.5 blok ke titan, tengkuk x8. */
public class ItemODMAntiTitanBlade extends ItemSword {
    public ItemODMAntiTitanBlade(ToolMaterial m) {
        super(m);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        NBTTagCompound tag = s.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            s.setTagCompound(tag);
        }
        long now = w.getTotalWorldTime();
        if (now - tag.getLong("tkDash") < 12L && now >= tag.getLong("tkDash")) return s;
        tag.setLong("tkDash", now);

        Vec3 l = p.getLookVec();
        p.motionX = l.xCoord * 2.2D;
        p.motionY = Math.max(0.7D, l.yCoord * 2.2D + 0.4D);
        p.motionZ = l.zCoord * 2.2D;
        p.fallDistance = 0.0F;
        if (!w.isRemote) {
            p.velocityChanged = true;
            p.getEntityData().setLong("tkSafeFall", now + 60L);
            w.playSoundAtEntity(p, "fireworks.launch", 1.0F, 1.3F);
            s.damageItem(2, p);
        }
        return s;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.AQUA + "Klik kanan: dash ODM");
        list.add(EnumChatFormatting.GOLD + "Tebas tengkuk titan: damage x8");
    }
}
