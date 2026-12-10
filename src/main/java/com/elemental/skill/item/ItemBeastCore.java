package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.List;

public class ItemBeastCore extends Item {
    public static final String[] RANK = {"c", "b", "a", "s"};
    public static final int[] XP = {60, 300, 1500, 6000};
    @SideOnly(Side.CLIENT) private IIcon[] icons;

    public ItemBeastCore() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setUnlocalizedName("es_core");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) { return "item.es_core_" + RANK[Math.min(3, Math.max(0, s.getItemDamage()))]; }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) {
            ElementData d = ElementData.get(p);
            if (d.el() == null) { Skills.msg(p, EnumChatFormatting.RED + "[SISTEM] Bangkitkan elemen dulu sebelum menyerap Beast Core."); return s; }
            int m = Math.min(3, Math.max(0, s.getItemDamage()));
            d.addXp(XP[m]);
            Skills.msg(p, EnumChatFormatting.GREEN + "[SISTEM] Beast Core Rank " + RANK[m].toUpperCase() + " diserap (+" + XP[m] + " XP)");
            w.playSoundAtEntity(p, "elementalskill:absorb", 1.0F, 1.0F);
            if (!p.capabilities.isCreativeMode) s.stackSize--;
        }
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item i, CreativeTabs t, List l) { for (int k = 0; k < 4; k++) l.add(new ItemStack(i, 1, k)); }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[4];
        for (int k = 0; k < 4; k++) icons[k] = r.registerIcon(ElementalSkill.MODID + ":core_" + RANK[k]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int m) { return icons[Math.min(3, Math.max(0, m))]; }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Klik kanan: serap (+" + XP[Math.min(3, Math.max(0, s.getItemDamage()))] + " XP elemen)");
        l.add(EnumChatFormatting.GRAY + "4 Rank C = 1 Rank B, 4 Rank B = 1 Rank A");
    }
}
