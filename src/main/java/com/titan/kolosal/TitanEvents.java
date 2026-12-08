package com.titan.kolosal;

import com.titan.kolosal.entity.EntityTitanKolosal;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

public class TitanEvents {

    /** Pemain di dalam titan terlindung dari sesak blok, ledakan, jatuh, api, dan serangan titan. */
    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent e) {
        EntityLivingBase v = e.entityLiving;
        if (!(v.ridingEntity instanceof EntityTitanKolosal)) return;
        DamageSource s = e.source;
        Entity src = s.getEntity();
        if (s == DamageSource.inWall || s == DamageSource.fall || s == DamageSource.drown || s.isExplosion()
                || s.isFireDamage() || src instanceof EntityTitanKolosal || src == v.ridingEntity) {
            e.setCanceled(true);
        }
    }

    /** Tidak ada fall damage setelah keluar dari titan / dash ODM. */
    @SubscribeEvent
    public void onLivingFall(LivingFallEvent e) {
        long until = e.entityLiving.getEntityData().getLong("tkSafeFall");
        if (until != 0L && e.entityLiving.worldObj.getTotalWorldTime() <= until) {
            e.distance = 0.0F;
            e.setCanceled(true);
        }
    }
}
