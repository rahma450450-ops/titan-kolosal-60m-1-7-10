package com.elemental.skill.entity;

import com.elemental.skill.ESConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** type: 0 api, 1 es, 2 angin, 3 logam, 4 api iblis */
public class EntityElementBolt extends EntityThrowable {
    public EntityElementBolt(World w) { super(w); }

    public EntityElementBolt(World w, EntityLivingBase thrower, int type) {
        super(w, thrower);
        setType(type);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Integer.valueOf(0));
    }

    public int getType() { return dataWatcher.getWatchableObjectInt(20); }
    public void setType(int t) { dataWatcher.updateObject(20, Integer.valueOf(t)); }

    @Override
    protected float getGravityVelocity() { return 0.0F; }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > 60) setDead();
        if (worldObj.isRemote) {
            int t = getType();
            String p = t == 0 || t == 4 ? "flame" : t == 1 ? "snowshovel" : t == 2 ? "cloud" : "crit";
            for (int i = 0; i < 3; i++) worldObj.spawnParticle(p, posX + (rand.nextDouble() - 0.5) * 0.4, posY + (rand.nextDouble() - 0.5) * 0.4, posZ + (rand.nextDouble() - 0.5) * 0.4, 0, 0, 0);
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition m) {
        if (worldObj.isRemote) return;
        int t = getType();
        EntityLivingBase th = getThrower();
        int lvl = 1;
        if (th instanceof EntityPlayer) lvl = com.elemental.skill.data.ElementData.get((EntityPlayer) th).level;
        float dmg = (t == 3 ? 4 : t == 4 ? 5 : 7) + lvl * 0.3F;
        if (th instanceof EntityPlayer) dmg *= ESConfig.skillDamage;
        if (m.entityHit instanceof EntityLivingBase && m.entityHit != th) {
            EntityLivingBase e = (EntityLivingBase) m.entityHit;
            DamageSource src = th instanceof EntityPlayer ? DamageSource.causePlayerDamage((EntityPlayer) th) : th != null ? DamageSource.causeMobDamage(th) : DamageSource.magic;
            e.hurtResistantTime = 0;
            e.attackEntityFrom(src, dmg);
            if (t == 0 || t == 4) e.setFire(4);
            if (t == 1) e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 2));
            if (t == 2) { e.motionX += motionX * 0.6; e.motionY += 0.4; e.motionZ += motionZ * 0.6; e.velocityChanged = true; }
        }
        WorldServer ws = (WorldServer) worldObj;
        String p = t == 0 || t == 4 ? "lava" : t == 1 ? "snowballpoof" : t == 2 ? "cloud" : "crit";
        ws.func_147487_a(p, posX, posY, posZ, 15, 0.3, 0.3, 0.3, 0.05);
        if (t == 0) worldObj.newExplosion(th, posX, posY, posZ, 1.2F, ESConfig.griefing, ESConfig.griefing);
        setDead();
    }
}
