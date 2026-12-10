package com.elemental.skill.data;

import com.elemental.skill.ESConfig;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntitySoulless;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public class ESEvents {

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
        if (d.el() == null) {
            Skills.msg(e.player, "§6[SISTEM] §eSelamat datang di Elemental Skill! Ambil Bola Elemental (crafting atau dari Batu Meteor Elemental) lalu klik kanan untuk membangkitkan elemenmu.");
        }
    }

    @SubscribeEvent
    public void respawn(PlayerRespawnEvent e) { ElementData.get(e.player).sync(); }

    @SubscribeEvent
    public void dim(PlayerChangedDimensionEvent e) { ElementData.get(e.player).sync(); }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
        EntityPlayer p = e.player;
        ElementData d = ElementData.get(p);
        if (d.el() == null) return;
        boolean changed = false;
        if (d.cooldown > 0) { d.cooldown--; if (d.cooldown == 0) changed = true; }
        if (d.energy < d.maxEnergy()) { d.energy = Math.min(d.maxEnergy(), d.energy + ESConfig.energyRegen * (1 + d.level * 0.03F)); }
        if (d.noFall > 0) { d.noFall--; p.fallDistance = 0; }
        if (d.floatTicks > 0) {
            d.floatTicks--;
            if (p.motionY < -0.05) { p.motionY = -0.05; p.velocityChanged = true; }
            p.fallDistance = 0;
        }
        if (changed || p.ticksExisted % 10 == 0) d.sync();
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.entityLiving instanceof EntityPlayer) {
            ElementData d = ElementData.get((EntityPlayer) e.entityLiving);
            if (d.noFall > 0 || d.floatTicks > 0) e.distance = 0;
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
            d.addXp(amt);
            if (dead instanceof IMob && !(dead instanceof IBossDisplayData)) {
                float ch = dead.getMaxHealth() >= 40 ? 0.35F : 0.12F;
                if (dead.worldObj.rand.nextFloat() < ch) {
                    int meta = dead.getMaxHealth() >= 60 ? 1 : 0;
                    dead.entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, meta), 0.5F);
                }
            }
        }
    }
}
