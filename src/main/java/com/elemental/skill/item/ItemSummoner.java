package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntityLittleDemon;
import com.elemental.skill.entity.EntityRyoji;
import com.elemental.skill.entity.EntitySoulless;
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

public class ItemSummoner extends Item {
    public static final String[] KEYS = {"ryoji", "tanpa_jiwa", "iblis"};
    @SideOnly(Side.CLIENT) private IIcon[] icons;

    public ItemSummoner() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("es_summon");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) { return "item.es_summon_" + KEYS[Math.min(2, Math.max(0, s.getItemDamage()))]; }

    @Override
    public EnumRarity getRarity(ItemStack s) { return EnumRarity.rare; }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) {
            int m = Math.min(2, Math.max(0, s.getItemDamage()));
            EntityLiving e = m == 0 ? new EntityRyoji(w) : m == 1 ? new EntitySoulless(w) : new EntityLittleDemon(w);
            float yaw = p.rotationYaw * (float) Math.PI / 180F;
            double x = p.posX - MathHelper.sin(yaw) * 6, z = p.posZ + MathHelper.cos(yaw) * 6;
            int y = w.getTopSolidOrLiquidBlock(MathHelper.floor_double(x), MathHelper.floor_double(z));
            e.setLocationAndAngles(x, y + 0.5, z, p.rotationYaw + 180F, 0);
            w.spawnEntityInWorld(e);
            w.playSoundAtEntity(p, m == 1 ? "elementalskill:soulless" : "elementalskill:summon", 1.5F, 1.0F);
            String line = m == 0 ? "§5Ryoji Tachibana: §fKau datang sendirian? Tunjukkan apimu, bocah!"
                : m == 1 ? "§4... §7(sosok berjubah putih bermata hampa melangkah tanpa suara)"
                : "§dIblis Kecil: §fHehehe! Ayo main kejar-kejaran!";
            for (Object o : w.playerEntities) ((EntityPlayer) o).addChatMessage(new ChatComponentText(line));
            if (!p.capabilities.isCreativeMode) s.stackSize--;
        }
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void getSubItems(Item i, CreativeTabs t, List l) { for (int k = 0; k < 3; k++) l.add(new ItemStack(i, 1, k)); }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[3];
        for (int k = 0; k < 3; k++) icons[k] = r.registerIcon(ElementalSkill.MODID + ":summon_" + KEYS[k]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int m) { return icons[Math.min(2, Math.max(0, m))]; }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Klik kanan: panggil " + (s.getItemDamage() == 0 ? "Ryoji Tachibana (boss)" : s.getItemDamage() == 1 ? "Makhluk Tanpa Jiwa (boss)" : "Iblis Kecil"));
    }
}
