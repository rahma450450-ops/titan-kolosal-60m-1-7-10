package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.Hero;
import com.elemental.skill.entity.*;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.List;

/** Gulungan Panggil: semua karakter & monster Musim 1-2. */
public class ItemSummoner extends Item {
    public static final int HEROES = Hero.values().length;
    public static final String[] EXTRA = {"iblis", "tanpa_jiwa", "serigala_besi", "abyssal_wolf", "razor_mantis", "juggernaut", "ordo_riku", "ordo_sora", "ordo_kuro", "ordo_jiro"};
    public static final String[] EXTRA_NAME = {"Iblis Kecil (bayi)", "Makhluk Tanpa Jiwa (boss)", "Serigala Besi (Rank B)", "Abyssal Iron Wolf Lv.100 (Rank SS)", "Venomous Razor Mantis (Rank B)", "Obsidian Juggernaut (Rank A)", "Eksekutif Ordo: Riku (musuh)", "Eksekutif Ordo: Sora (musuh)", "Eksekutif Ordo: Kuro (musuh)", "Eksekutif Ordo: Jiro (musuh)"};
    public static final int COUNT = HEROES + EXTRA.length;
    @SideOnly(Side.CLIENT) private IIcon[] icons;

    public ItemSummoner() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("es_summon");
        setCreativeTab(ElementalSkill.tab);
    }

    public static String key(int m) {
        m = Math.max(0, Math.min(COUNT - 1, m));
        return m < HEROES ? Hero.get(m).key() : EXTRA[m - HEROES];
    }

    public static String title(int m) {
        m = Math.max(0, Math.min(COUNT - 1, m));
        if (m < HEROES) { Hero h = Hero.get(m); return h.display + (h.boss() ? " (boss Ordo Kurotsuki)" : h.civil() ? " (warga)" : " (sekutu)"); }
        return EXTRA_NAME[m - HEROES];
    }

    @Override
    public String getUnlocalizedName(ItemStack s) { return "item.es_summon_" + key(s.getItemDamage()); }

    @Override
    public String getItemStackDisplayName(ItemStack s) { return "Gulungan Panggil: " + title(s.getItemDamage()); }

    @Override
    public EnumRarity getRarity(ItemStack s) { return EnumRarity.rare; }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        int m = Math.max(0, Math.min(COUNT - 1, s.getItemDamage()));
        EntityLiving e;
        String line = null;
        if (m < HEROES) {
            Hero h = Hero.get(m);
            EntityHero eh = new EntityHero(w);
            eh.setHero(h, h.boss());
            eh.getEntityData().setBoolean("es_summoned", true);
            if (!h.boss()) eh.setOwner(p);
            e = eh;
            line = (h.boss() ? "§5" : h.civil() ? "§a" : "§b") + h.display + ": §f" + h.line;
        } else {
            int x = m - HEROES;
            switch (x) {
                case 0: e = new EntityLittleDemon(w); line = "§dIblis Kecil: §fHehehe! Ayo main kejar-kejaran!"; break;
                case 1: e = new EntitySoulless(w); line = "§4... §7(sosok pucat tanpa detak jantung melangkah tanpa suara)"; break;
                case 2: e = new EntityIronWolf(w); break;
                case 3: { EntityIronWolf wo = new EntityIronWolf(w); wo.setGiant(true); e = wo; line = "§4[PERINGATAN DARURAT TINGKAT BENCANA!] Abyssal Iron Wolf - Lv.100 (Rank: SS)"; break; }
                case 4: e = new EntityRazorMantis(w); break;
                case 5: e = new EntityObsidianJuggernaut(w); break;
                default: {
                    EntityHero eh = new EntityHero(w);
                    eh.setHero(new Hero[]{Hero.RIKU, Hero.SORA, Hero.KURO, Hero.JIRO}[x - 6], true);
                    eh.getEntityData().setBoolean("es_summoned", true);
                    e = eh;
                }
            }
        }
        float yaw = p.rotationYaw * (float) Math.PI / 180F;
        double dist = m == HEROES + 3 || m == HEROES + 5 ? 10 : 4;
        double x = p.posX - MathHelper.sin(yaw) * dist, z = p.posZ + MathHelper.cos(yaw) * dist;
        int y = w.getTopSolidOrLiquidBlock(MathHelper.floor_double(x), MathHelper.floor_double(z));
        e.setLocationAndAngles(x, y + 0.2, z, p.rotationYaw + 180F, 0);
        w.spawnEntityInWorld(e);
        w.playSoundAtEntity(p, m == HEROES + 1 ? "elementalskill:soulless" : "elementalskill:summon", 1.2F, 1.0F);
        if (line != null) for (Object o : w.playerEntities) if (((EntityPlayer) o).getDistanceSqToEntity(p) < 64 * 64) ((EntityPlayer) o).addChatMessage(new ChatComponentText(line));
        if (!p.capabilities.isCreativeMode) s.stackSize--;
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item i, CreativeTabs t, List l) { for (int k = 0; k < COUNT; k++) l.add(new ItemStack(i, 1, k)); }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[COUNT];
        for (int k = 0; k < COUNT; k++) icons[k] = r.registerIcon(ElementalSkill.MODID + ":summon/" + key(k));
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int m) { return icons[Math.max(0, Math.min(COUNT - 1, m))]; }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        int m = s.getItemDamage();
        l.add(EnumChatFormatting.GRAY + "Klik kanan: panggil");
        if (m < HEROES && !Hero.get(m).boss()) l.add(EnumChatFormatting.AQUA + "Akan mengikutimu dan bertarung bersamamu");
        if (m < HEROES && Hero.get(m).power != null) l.add(EnumChatFormatting.YELLOW + Hero.get(m).power.title + " Lv." + Hero.get(m).level);
    }
}
