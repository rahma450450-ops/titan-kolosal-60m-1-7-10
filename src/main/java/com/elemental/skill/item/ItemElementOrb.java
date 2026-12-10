package com.elemental.skill.item;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.List;

public class ItemElementOrb extends Item {
    public static final String[] KEYS = keys();
    static String[] keys() { String[] k = new String[Element.values().length]; for (int i = 0; i < k.length; i++) k[i] = Element.values()[i].nameId; return k; }
    @SideOnly(Side.CLIENT) private IIcon[] icons;

    public ItemElementOrb() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("es_orb");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) { return "item.es_orb_" + KEYS[Math.min(KEYS.length - 1, Math.max(0, s.getItemDamage()))]; }

    @Override
    public EnumRarity getRarity(ItemStack s) { return EnumRarity.epic; }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) {
            Element e = Element.get(s.getItemDamage());
            ElementData d = ElementData.get(p);
            if (d.el() == e) {
                d.addXp(d.xpNeeded() / 2 + 20);
                Skills.msg(p, EnumChatFormatting.GOLD + "[SISTEM] " + EnumChatFormatting.YELLOW + "Energi Bola Elemental diserap! XP " + e.title + " bertambah.");
            } else if (d.el() != null && !p.isSneaking()) {
                Skills.msg(p, EnumChatFormatting.RED + "[SISTEM] Kamu sudah punya elemen " + d.el().title + ". Tahan Shift + klik kanan untuk mengganti (level kembali ke 1).");
                return s;
            } else {
                d.setElement(e);
                Skills.msg(p, EnumChatFormatting.GOLD + "[SISTEM] " + EnumChatFormatting.WHITE + "Elemen dibangkitkan: " + EnumChatFormatting.YELLOW + e.title + " (Lv. 1)");
                Skills.msg(p, EnumChatFormatting.GRAY + "Pakai Sarung Tangan Elemental: klik kanan = jurus, Shift + klik kanan = ganti jurus.");
                w.playSoundAtEntity(p, "elementalskill:awaken", 1.0F, 1.0F);
            }
            if (!p.capabilities.isCreativeMode) s.stackSize--;
        }
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        Element e = Element.get(s.getItemDamage());
        if (e != null) {
            l.add(EnumChatFormatting.YELLOW + e.title + EnumChatFormatting.GRAY + " (" + e.owner + ")");
            l.add(EnumChatFormatting.GRAY + "Jurus: " + e.skills.length);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item i, CreativeTabs t, List l) {
        for (int k = 0; k < KEYS.length; k++) l.add(new ItemStack(i, 1, k));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[KEYS.length];
        for (int k = 0; k < KEYS.length; k++) icons[k] = r.registerIcon(ElementalSkill.MODID + ":orb_" + KEYS[k]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int m) { return icons[Math.min(icons.length - 1, Math.max(0, m))]; }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) { return true; }
}
