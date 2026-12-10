package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntityElementBolt;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.List;

/** Kunai ninja Rukno (murid Qabu dari Kota Bawah Tanah). */
public class ItemKunai extends Item {
    public ItemKunai() {
        setMaxStackSize(32);
        setUnlocalizedName("es_kunai");
        setTextureName(ElementalSkill.MODID + ":kunai");
        setCreativeTab(ElementalSkill.tab);
        setFull3D();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        if (p.isSneaking()) {
            if (p.getActivePotionEffect(Potion.invisibility) == null) {
                p.addPotionEffect(new PotionEffect(Potion.invisibility.id, 120, 0));
                p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 120, 1));
                ((WorldServer) w).func_147487_a("smoke", p.posX, p.posY + 1, p.posZ, 30, 0.3, 0.6, 0.3, 0.02);
            }
            return s;
        }
        EntityElementBolt b = new EntityElementBolt(w, p, EntityElementBolt.KUNAI, 7);
        b.setThrowableHeading(p.getLookVec().xCoord, p.getLookVec().yCoord, p.getLookVec().zCoord, 2.2F, 0.5F);
        w.spawnEntityInWorld(b);
        w.playSoundAtEntity(p, "random.bow", 0.7F, 1.7F);
        if (!p.capabilities.isCreativeMode) s.stackSize--;
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Klik kanan: lempar kunai");
        l.add(EnumChatFormatting.GRAY + "Shift + klik kanan: kamuflase ninja");
    }
}
