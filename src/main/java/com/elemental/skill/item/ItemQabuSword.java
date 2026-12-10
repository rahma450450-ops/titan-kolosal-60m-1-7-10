package com.elemental.skill.item;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.EnumHelper;

import java.util.List;

/** Pedang raksasa baja hitam Qabu Tenci — tanpa elemen, membelah medan gravitasi seperti kertas basah. */
public class ItemQabuSword extends ItemSword {
    public static final ToolMaterial BLACK = EnumHelper.addToolMaterial("ES_BLACKSTEEL", 3, 4000, 8.0F, 10.0F, 5);

    public ItemQabuSword() {
        super(BLACK);
        setUnlocalizedName("es_qabu_sword");
        setTextureName(ElementalSkill.MODID + ":qabu_sword");
        setCreativeTab(ElementalSkill.tab);
    }

    @Override
    public EnumRarity getRarity(ItemStack s) { return EnumRarity.epic; }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        long now = w.getTotalWorldTime();
        if (now - s.getTagCompound().getLong("last") < (p.isSneaking() ? 30 : 50)) return s;
        s.getTagCompound().setLong("last", now);
        WorldServer ws = (WorldServer) w;
        Vec3 l = p.getLookVec();
        if (p.isSneaking()) {
            // Langkah kilat fisik
            Skills.anim(p, Skills.P_DASH, 0x303036);
            p.motionX = l.xCoord * 2.4; p.motionY = 0.25; p.motionZ = l.zCoord * 2.4; p.velocityChanged = true;
            p.getEntityData().setInteger("es_nofall", 40);
            ws.func_147487_a("cloud", p.posX, p.posY + 0.3, p.posZ, 20, 0.3, 0.2, 0.3, 0.05);
            w.playSoundAtEntity(p, "elementalskill:wind", 1.0F, 1.4F);
            return s;
        }
        // Tebasan Baja Hitam: tebasan horizontal yang membelah medan
        Skills.anim(p, Skills.P_SLASH, 0x303036);
        for (EntityLivingBase t : Skills.arc(p, 6, 70)) {
            t.hurtResistantTime = 0;
            t.attackEntityFrom(DamageSource.causePlayerDamage(p), 20);
            t.addVelocity(l.xCoord * 1.6, 0.5, l.zCoord * 1.6);
            t.getEntityData().setInteger("es_absorb", 0);
            t.getEntityData().setInteger("es_tshield", 0);
        }
        p.removePotionEffect(Potion.moveSlowdown.id);
        p.removePotionEffect(Potion.jump.id);
        p.getEntityData().setInteger("es_bind", 0);
        double a0 = Math.atan2(l.zCoord, l.xCoord);
        for (int i = -6; i <= 6; i++) { double a = a0 + i * 0.2; ws.func_147487_a("crit", p.posX + Math.cos(a) * 3.5, p.posY + 1.2, p.posZ + Math.sin(a) * 3.5, 3, 0.1, 0.1, 0.1, 0.1); }
        w.playSoundAtEntity(p, "elementalskill:slash", 1.5F, 0.6F);
        s.damageItem(1, p);
        return s;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean adv) {
        l.add(EnumChatFormatting.GRAY + "Bilah baja murni sepanjang dua meter, tanpa elemen");
        l.add(EnumChatFormatting.GRAY + "Klik kanan: Tebasan Baja Hitam (membelah medan & perisai)");
        l.add(EnumChatFormatting.GRAY + "Shift + klik kanan: Langkah Kilat");
    }
}
