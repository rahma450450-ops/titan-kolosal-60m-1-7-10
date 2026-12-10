package com.elemental.skill.item;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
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

/**
 * Lengan capit besi bekas mesin pabrik buatan Qabu Tenci (stiker DISKON).
 * Klik kanan: Capit Beko (jepit & tahan). Shift + klik kanan: Hantaman Capit /
 * Crab Flare Crusher (Api) / Crimson Claw Smash (Api + Thermal Overcharge).
 */
public class ItemCrabArm extends ItemSword {
    public static final ToolMaterial CRAB = EnumHelper.addToolMaterial("ES_CRAB", 2, 1500, 6.0F, 4.0F, 12);

    public ItemCrabArm() {
        super(CRAB);
        setUnlocalizedName("es_crab_arm");
        setTextureName(ElementalSkill.MODID + ":crab_arm");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public void onUpdate(ItemStack s, World w, Entity holder, int slot, boolean held) {
        if (w.isRemote || !s.hasTagCompound() || !(holder instanceof EntityPlayer)) return;
        NBTTagCompound tag = s.getTagCompound();
        int grab = tag.getInteger("grabT");
        if (grab <= 0) return;
        Entity t = w.getEntityByID(tag.getInteger("grabId"));
        if (!held || !(t instanceof EntityLivingBase) || !t.isEntityAlive()) { tag.setInteger("grabT", 0); return; }
        tag.setInteger("grabT", grab - 1);
        EntityPlayer p = (EntityPlayer) holder;
        double x = p.posX + p.getLookVec().xCoord * 1.8, z = p.posZ + p.getLookVec().zCoord * 1.8;
        t.motionX = (x - t.posX) * 0.5; t.motionZ = (z - t.posZ) * 0.5; t.motionY = (p.posY + 0.3 - t.posY) * 0.3;
        t.velocityChanged = true;
        t.fallDistance = 0;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = s.getTagCompound();
        long now = w.getTotalWorldTime();
        if (now - tag.getLong("last") < 16) return s;
        tag.setLong("last", now);
        ElementData d = ElementData.get(p);
        boolean fire = d.el() == Element.RENJI;
        boolean hot = fire && Skills.buffOf(p, "es_overcharge") > 0 && d.level >= 10;
        WorldServer ws = (WorldServer) w;
        if (!p.isSneaking()) {
            // Capit Beko
            EntityLivingBase t = Skills.lookEntity(p, 10);
            w.playSoundAtEntity(p, "elementalskill:crab", 1.0F, 0.9F + w.rand.nextFloat() * 0.2F);
            Skills.anim(p, Skills.P_GRAB, 0xC04030);
            if (t == null) return s;
            tag.setInteger("grabId", t.getEntityId());
            tag.setInteger("grabT", 50);
            t.attackEntityFrom(DamageSource.causePlayerDamage(p), 3);
            Skills.msg(p, EnumChatFormatting.GRAY + "Capit Beko! " + EnumChatFormatting.DARK_GRAY + "(capit beko memang susah lepas)");
            return s;
        }
        // Hantaman Capit / Crab Flare Crusher / Crimson Claw Smash
        Entity grabbed = tag.getInteger("grabT") > 0 ? w.getEntityByID(tag.getInteger("grabId")) : null;
        EntityLivingBase t = grabbed instanceof EntityLivingBase ? (EntityLivingBase) grabbed : Skills.lookEntity(p, 5);
        tag.setInteger("grabT", 0);
        Skills.anim(p, Skills.P_PUNCH, hot ? 0xFF3010 : 0xC04030);
        if (t == null) return s;
        float dmg;
        String name;
        if (hot) { dmg = 22 + d.level * 0.5F; name = "CRIMSON CLAW SMASH!!"; t.setFire(8); }
        else if (fire) { dmg = 14 + d.level * 0.35F; name = "CRAB FLARE... CRUSHER!!"; t.setFire(4); }
        else { dmg = 9; name = "Hantaman Capit!"; }
        t.hurtResistantTime = 0;
        t.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
        t.addVelocity(p.getLookVec().xCoord * 1.5, 0.5, p.getLookVec().zCoord * 1.5);
        ws.func_147487_a(fire ? "flame" : "crit", t.posX, t.posY + 1, t.posZ, 40, 0.4, 0.4, 0.4, 0.1);
        ws.func_147487_a("largeexplode", t.posX, t.posY + 1, t.posZ, 1, 0, 0, 0, 0);
        w.playSoundAtEntity(p, "elementalskill:punch", 1.4F, 0.8F);
        Skills.msg(p, (fire ? EnumChatFormatting.RED : EnumChatFormatting.WHITE) + "" + EnumChatFormatting.BOLD + name);
        s.damageItem(2, p);
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Buatan bengkel Qabu Tenci (stiker DISKON)");
        l.add(EnumChatFormatting.GRAY + "Klik kanan: Capit Beko (jepit & tahan)");
        l.add(EnumChatFormatting.GRAY + "Shift + klik kanan: Hantaman Capit");
        l.add(EnumChatFormatting.GOLD + "Elemen Api: Crab Flare Crusher");
        l.add(EnumChatFormatting.RED + "Api Lv.10 + Thermal Overcharge: Crimson Claw Smash");
    }
}
