package com.elemental.skill.item;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.EnumHelper;

import java.util.List;

public class ItemCrabArm extends ItemSword {
    public static final ToolMaterial CRAB = EnumHelper.addToolMaterial("ES_CRAB", 2, 1500, 6.0F, 4.0F, 12);

    public ItemCrabArm() {
        super(CRAB);
        setUnlocalizedName("es_crab_arm");
        setTextureName(ElementalSkill.MODID + ":crab_arm");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        long now = w.getTotalWorldTime();
        if (now - s.getTagCompound().getLong("last") < 20) return s;
        s.getTagCompound().setLong("last", now);
        w.playSoundAtEntity(p, "elementalskill:crab", 1.0F, 0.9F + w.rand.nextFloat() * 0.2F);
        EntityLivingBase t = Skills.lookEntity(p, 10);
        if (t == null) return s;
        double dx = p.posX - t.posX, dz = p.posZ - t.posZ, len = Math.sqrt(dx * dx + dz * dz) + 0.01;
        t.motionX = dx / len * 1.4; t.motionY = 0.35; t.motionZ = dz / len * 1.4; t.velocityChanged = true;
        float dmg = 4;
        ElementData d = ElementData.get(p);
        if (d.el() == Element.FIRE && d.level >= 10) {
            dmg += 6 + d.level * 0.3F;
            t.setFire(6);
            if (w instanceof WorldServer) ((WorldServer) w).func_147487_a("flame", t.posX, t.posY + 1, t.posZ, 30, 0.4, 0.4, 0.4, 0.05);
            Skills.msg(p, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "THERMAL OVERCHARGE: CRIMSON CLAW!!");
        }
        t.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
        s.damageItem(1, p);
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Buatan bengkel Qabu Tenci (stiker DISKON)");
        l.add(EnumChatFormatting.GRAY + "Klik kanan: capit & tarik musuh");
        l.add(EnumChatFormatting.GOLD + "Elemen Api Lv.10+: Crimson Claw membara");
    }
}
