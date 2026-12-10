package com.elemental.skill.data;

import com.elemental.skill.ESConfig;
import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public class ESEvents {
    static final String[] TIMERS = {"es_nofall", "es_overcharge", "es_iceblade", "es_tshield", "es_absorb", "es_burnout", "es_silence", "es_bind", "es_frozen", "es_grounded", "es_slam"};

    @SubscribeEvent
    public void construct(EntityEvent.EntityConstructing e) {
        if (e.entity instanceof EntityPlayer) ElementData.register((EntityPlayer) e.entity);
    }

    @SubscribeEvent
    public void clone(PlayerEvent.Clone e) {
        NBTTagCompound tag = new NBTTagCompound();
        ElementData.get(e.original).saveNBTData(tag);
        ElementData nd = ElementData.get(e.entityPlayer);
        nd.loadNBTData(tag);
        nd.energy = nd.maxEnergy();
    }

    @SubscribeEvent
    public void login(PlayerLoggedInEvent e) {
        ElementData d = ElementData.get(e.player);
        d.sync();
        if (d.el() == null) Skills.msg(e.player, "§6[SISTEM] §eSelamat datang di Elemental Skill! Ambil Bola Elemental (crafting atau dari Batu Meteor Elemental) lalu klik kanan untuk membangkitkan elemenmu.");
    }

    @SubscribeEvent
    public void respawn(PlayerRespawnEvent e) { ElementData.get(e.player).sync(); }

    @SubscribeEvent
    public void dim(PlayerChangedDimensionEvent e) { ElementData.get(e.player).sync(); }

    /** Semua timer buff (pemain & NPC) + efek bind / banting / ikatan angin. */
    @SubscribeEvent
    public void living(LivingEvent.LivingUpdateEvent e) {
        EntityLivingBase t = e.entityLiving;
        if (t.worldObj.isRemote) return;
        NBTTagCompound n = t.getEntityData();
        for (String k : TIMERS) {
            int v = n.getInteger(k);
            if (v > 0) {
                n.setInteger(k, v - 1);
                if (k.equals("es_burnout") && v == 1 && t instanceof EntityPlayer) Skills.msg((EntityPlayer) t, EnumChatFormatting.GREEN + "[SISTEM] Burnout Syndrome pulih. Saluran energi kembali normal.");
                if (k.equals("es_slam") && v == 1) slam(t);
            }
        }
        if (n.getInteger("es_nofall") > 0) t.fallDistance = 0;
        if (n.getInteger("es_bind") > 0 && !(t instanceof EntityPlayer)) { t.motionX = 0; t.motionZ = 0; if (t.motionY > 0 && n.getInteger("es_grounded") <= 0) t.motionY = 0; }
        if (n.getInteger("es_grounded") > 0 && t.motionY > 0.05 && t.posY > n.getDouble("es_gy") + 2.5) { t.motionY = 0; }
        if (n.getInteger("es_overcharge") > 0 && t.ticksExisted % 4 == 0) ((WorldServer) t.worldObj).func_147487_a("flame", t.posX, t.posY + 1, t.posZ, 2, 0.3, 0.5, 0.3, 0.01);
        if (n.getInteger("es_iceblade") > 0 && t.ticksExisted % 5 == 0) ((WorldServer) t.worldObj).func_147487_a("snowshovel", t.posX, t.posY + 1, t.posZ, 2, 0.3, 0.5, 0.3, 0.01);
        if (n.getInteger("es_tshield") > 0 && t.ticksExisted % 5 == 0) ((WorldServer) t.worldObj).func_147487_a("magicCrit", t.posX, t.posY + 1, t.posZ, 3, 0.4, 0.6, 0.4, 0.05);
        if (n.getInteger("es_absorb") > 0 && t.ticksExisted % 5 == 0) ((WorldServer) t.worldObj).func_147487_a("portal", t.posX, t.posY + 1, t.posZ, 4, 0.4, 0.6, 0.4, 0.2);
    }

    private void slam(EntityLivingBase t) {
        NBTTagCompound n = t.getEntityData();
        Entity by = t.worldObj.getEntityByID(n.getInteger("es_slamby"));
        t.motionY = -2.4; t.velocityChanged = true;
        t.hurtResistantTime = 0;
        t.attackEntityFrom(by instanceof EntityLivingBase ? Skills.src((EntityLivingBase) by) : net.minecraft.util.DamageSource.magic, n.getFloat("es_slamdmg"));
        ((WorldServer) t.worldObj).func_147487_a("crit", t.posX, t.posY + 1, t.posZ, 30, 0.5, 0.5, 0.5, 0.3);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
        EntityPlayer p = e.player;
        ElementData d = ElementData.get(p);
        if (d.el() == null) return;
        boolean changed = false;
        if (d.cooldown > 0) d.cooldown--;
        for (int i = 0; i < d.cds.length; i++) if (d.cds[i] > 0) { d.cds[i]--; if (d.cds[i] == 0 && i == d.skill) changed = true; }
        boolean burnout = Skills.buffOf(p, "es_burnout") > 0;
        float cap = burnout ? d.maxEnergy() * 0.15F : d.maxEnergy();
        if (d.energy > cap) d.energy = cap;
        else if (!burnout) d.energy = Math.min(cap, d.energy + ESConfig.energyRegen * (1 + d.level * 0.03F));
        // Skill pasif Heat Resistance (Renji Lv.2+)
        if (d.el() == Element.RENJI && d.level >= 2 && p.ticksExisted % 80 == 0) p.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 120, 0, true));
        if (d.floatTicks > 0) { d.floatTicks--; if (p.motionY < -0.05) { p.motionY = -0.05; p.velocityChanged = true; } p.fallDistance = 0; }
        if (changed || p.ticksExisted % 10 == 0) d.sync();
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.entityLiving.getEntityData().getInteger("es_nofall") > 0) e.distance = 0;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        EntityLivingBase t = e.entityLiving;
        if (t.worldObj.isRemote) return;
        Entity atk = e.source.getEntity();
        Entity direct = e.source.getSourceOfDamage();
        NBTTagCompound n = t.getEntityData();
        // Serap Kinetik (Aoi): proyektil & ledakan diserap lalu dipantulkan
        if (n.getInteger("es_absorb") > 0 && (e.source.isProjectile() || e.source.isExplosion() || (direct != null && direct != atk))) {
            e.setCanceled(true);
            if (atk != null) { atk.motionX += (atk.posX - t.posX) * 0.3; atk.motionY += 0.4; atk.motionZ += (atk.posZ - t.posZ) * 0.3; atk.velocityChanged = true; }
            ((WorldServer) t.worldObj).func_147487_a("portal", t.posX, t.posY + 1, t.posZ, 30, 0.5, 0.5, 0.5, 0.5);
            return;
        }
        // Perisai Petir (Ryoji)
        if (n.getInteger("es_tshield") > 0) {
            e.ammount *= 0.6F;
            if (atk instanceof EntityLivingBase && atk == direct && atk.getDistanceToEntity(t) < 5) {
                ((EntityLivingBase) atk).attackEntityFrom(Skills.src(t), 5);
                ((WorldServer) t.worldObj).func_147487_a("magicCrit", atk.posX, atk.posY + 1, atk.posZ, 20, 0.3, 0.5, 0.3, 0.3);
            }
        }
        // Senjata yang dialiri elemen (melee)
        if (atk instanceof EntityLivingBase && atk == direct) {
            NBTTagCompound an = atk.getEntityData();
            if (an.getInteger("es_iceblade") > 0) {
                e.ammount += 5;
                t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 2));
                Skills.buff(t, "es_frozen", 40);
            }
            if (an.getInteger("es_overcharge") > 0) { e.ammount += 3; t.setFire(4); }
            if (an.getInteger("es_burnout") > 0) e.ammount *= 0.7F;
        }
    }

    @SubscribeEvent
    public void death(LivingDeathEvent e) {
        if (e.entityLiving.worldObj.isRemote) return;
        if (e.source.getEntity() instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) e.source.getEntity();
            EntityLivingBase dead = e.entityLiving;
            ElementData d = ElementData.get(p);
            int amt = (int) Math.max(2, dead.getMaxHealth() / 2);
            if (dead instanceof IBossDisplayData) amt *= 4;
            if (d.el() != null) d.addXp(amt);
            if (dead instanceof IMob && !(dead instanceof IBossDisplayData)) {
                float ch = dead.getMaxHealth() >= 40 ? 0.35F : 0.12F;
                if (dead.worldObj.rand.nextFloat() < ch) dead.entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, dead.getMaxHealth() >= 60 ? 1 : 0), 0.5F);
            }
        }
    }
}
