package com.elemental.skill.entity;

import com.elemental.skill.ESConfig;
import com.elemental.skill.data.Skills;
import com.elemental.skill.data.WorldFx;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityElementBolt extends EntityThrowable {
    public static final int FIRE = 0, ICE = 1, WIND = 2, METAL = 3, DEMON = 4, THUNDER = 5, KINETIC = 6, SHADOW = 7, GRAVITY = 8, KUNAI = 9, BLUEFIRE = 10;
    public static final int TYPES = 11;
    private float damage = 6;

    public EntityElementBolt(World w) { super(w); }

    public EntityElementBolt(World w, EntityLivingBase thrower, int type, float damage) {
        super(w, thrower);
        setType(type);
        this.damage = damage;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Integer.valueOf(0));
    }

    public int getType() { return dataWatcher.getWatchableObjectInt(20); }
    public void setType(int t) { dataWatcher.updateObject(20, Integer.valueOf(t)); }

    @Override
    protected float getGravityVelocity() { return getType() == KUNAI ? 0.02F : 0.0F; }

    static String trail(int t) {
        switch (t) {
            case FIRE: case DEMON: return "flame";
            case ICE: return "snowshovel";
            case WIND: return "cloud";
            case METAL: case KUNAI: return "crit";
            case THUNDER: return "magicCrit";
            case KINETIC: case SHADOW: return "smoke";
            case GRAVITY: return "portal";
            default: return "witchMagic";
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted > (getType() == BLUEFIRE ? 14 : 70)) setDead();
        if (worldObj.isRemote) {
            String p = trail(getType());
            for (int i = 0; i < 3; i++) worldObj.spawnParticle(p, posX + (rand.nextDouble() - 0.5) * 0.4, posY + (rand.nextDouble() - 0.5) * 0.4, posZ + (rand.nextDouble() - 0.5) * 0.4, 0, 0, 0);
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition m) {
        if (worldObj.isRemote) return;
        int t = getType();
        EntityLivingBase th = getThrower();
        WorldServer ws = (WorldServer) worldObj;
        if (m.entityHit != null) {
            if (m.entityHit == th) return;
            if (th != null && m.entityHit instanceof EntityLivingBase && !Skills.hostile(th, m.entityHit) && Skills.side(m.entityHit) != 2) return;
            if (m.entityHit instanceof EntityLivingBase) {
                EntityLivingBase e = (EntityLivingBase) m.entityHit;
                DamageSource src = th != null ? Skills.src(th) : DamageSource.magic;
                e.hurtResistantTime = 0;
                e.attackEntityFrom(src, damage);
                switch (t) {
                    case FIRE: case DEMON: case BLUEFIRE: e.setFire(4); break;
                    case ICE: e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 2)); Skills.buff(e, "es_frozen", 60); break;
                    case WIND: e.motionX += motionX * 0.6; e.motionY += 0.4; e.motionZ += motionZ * 0.6; e.velocityChanged = true; break;
                    case SHADOW: case KINETIC: e.addPotionEffect(new PotionEffect(Potion.blindness.id, 30, 0)); e.motionX += motionX * 0.8; e.motionZ += motionZ * 0.8; e.velocityChanged = true; break;
                    case KUNAI: e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 30, 1)); break;
                    default: break;
                }
            }
        }
        if (t == THUNDER) {
            WorldFx.lightning(worldObj, posX, posY, posZ);
            if (th != null) for (EntityLivingBase e : Skills.enemiesOf(th, posX, posY, posZ, 2.5)) { e.hurtResistantTime = 0; e.attackEntityFrom(Skills.src(th), damage * 0.5F); }
        }
        if (t == GRAVITY && th != null) {
            for (EntityLivingBase e : Skills.enemiesOf(th, posX, posY, posZ, 6)) {
                double dx = posX - e.posX, dy = posY - e.posY, dz = posZ - e.posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.1;
                e.motionX += dx / l * 1.2; e.motionY += dy / l * 0.6 + 0.2; e.motionZ += dz / l * 1.2; e.velocityChanged = true;
                e.hurtResistantTime = 0; e.attackEntityFrom(Skills.src(th), damage * 0.6F);
            }
            ws.func_147487_a("portal", posX, posY, posZ, 120, 1.5, 1.5, 1.5, 1.5);
            worldObj.playSoundEffect(posX, posY, posZ, "elementalskill:gravity", 1.0F, 0.8F);
        }
        String p = t == FIRE || t == DEMON ? "lava" : t == ICE ? "snowballpoof" : t == WIND ? "cloud" : t == THUNDER ? "magicCrit" : t == BLUEFIRE ? "witchMagic" : "crit";
        ws.func_147487_a(p, posX, posY, posZ, 15, 0.3, 0.3, 0.3, 0.05);
        if (t == FIRE && th instanceof EntityPlayer) worldObj.newExplosion(th, posX, posY, posZ, 1.2F, ESConfig.griefing, ESConfig.griefing);
        setDead();
    }
}
