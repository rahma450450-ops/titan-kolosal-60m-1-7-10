package com.elemental.skill.item;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import java.util.List;

public class ItemGauntlet extends Item {
    public ItemGauntlet() {
        setMaxStackSize(1);
        setUnlocalizedName("es_gauntlet");
        setTextureName(ElementalSkill.MODID + ":gauntlet");
        setCreativeTab(ElementalSkill.tab);
        setFull3D();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote && p instanceof EntityPlayerMP) {
            ElementData d = ElementData.get(p);
            if (p.isSneaking()) Skills.cycle((EntityPlayerMP) p, d);
            else Skills.cast((EntityPlayerMP) p, d);
        }
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Klik kanan: keluarkan jurus");
        l.add(EnumChatFormatting.GRAY + "Shift + klik kanan: ganti jurus");
        ElementData d = ElementData.get(p);
        Element e = d.el();
        if (e != null) l.add(EnumChatFormatting.YELLOW + e.title + " Lv. " + d.level + EnumChatFormatting.WHITE + " | " + e.skills[Math.min(d.skill, e.skills.length - 1)]);
    }
}
