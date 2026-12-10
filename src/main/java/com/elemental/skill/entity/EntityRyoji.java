package com.elemental.skill.entity;

import com.elemental.skill.ESConfig;
import com.elemental.skill.ElementalSkill;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Ryoji Tachibana — pengendali petir Ordo Kurotsuki. */
public class EntityRyoji extends EntityMob implements IBossDisplayData {
    private int skillCd = 60, phase = 0;

    public EntityRyoji(World w) {
        super(w);
        setSize(0.6F, 1.8F);
        experienceValue = 120;
        isImmuneToFire = false;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(260.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.33D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(9.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48.0D);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.8D);
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        if (s == DamageSource.inFire || s == DamageSource.onFire) return false;
        if (s.getEntity() == null && s != DamageSource.outOfWorld && "lightningBolt".equals(s.getDamageType())) return false;
        return super.attackEntityFrom(s, a);
    }

    private void say(String s) {
        if (!ESConfig.bossMessages) return;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.getDistanceSqToEntity(this) < 64 * 64) p.addChatMessage(new ChatComponentText("§5Ryoji Tachibana: §f" + s));
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            if (rand.nextInt(3) == 0) worldObj.spawnParticle("magicCrit", posX + (rand.nextDouble() - 0.5), posY + rand.nextDouble() * 2, posZ + (rand.nextDouble() - 0.5), 0, 0, 0);
            return;
        }
        if (phase == 0 && getHealth() < getMaxHealth() * 0.5F) {
            phase = 1;
            say("Cukup main-mainnya. Rasakan Raijin Mode!");
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.42D);
        }
        EntityLivingBase t = getAttackTarget();
        if (t == null) return;
        if (--skillCd > 0) return;
        skillCd = (phase == 1 ? 40 : 70) + rand.nextInt(30);
        int pick = rand.nextInt(3);
        WorldServer ws = (WorldServer) worldObj;
        if (pick == 0) {
            worldObj.addWeatherEffect(new EntityLightningBolt(worldObj, t.posX, t.posY, t.posZ));
            t.attackEntityFrom(DamageSource.causeMobDamage(this), phase == 1 ? 10 : 7);
            say("Petir, jatuhlah!");
        } else if (pick == 1) {
            double a = rand.nextDouble() * Math.PI * 2;
            double nx = t.posX + Math.cos(a) * 2, nz = t.posZ + Math.sin(a) * 2;
            ws.func_147487_a("magicCrit", posX, posY + 1, posZ, 40, 0.3, 0.6, 0.3, 0.2);
            setPositionAndUpdate(nx, t.posY, nz);
            ws.func_147487_a("magicCrit", nx, t.posY + 1, nz, 40, 0.3, 0.6, 0.3, 0.2);
            playSound(ElementalSkill.MODID + ":zap", 1.0F, 1.2F);
        } else {
            for (int i = 0; i < (phase == 1 ? 6 : 3); i++) {
                double a = i * Math.PI * 2 / (phase == 1 ? 6 : 3);
                worldObj.addWeatherEffect(new EntityLightningBolt(worldObj, posX + Math.cos(a) * 5, posY, posZ + Math.sin(a) * 5));
            }
            for (Object o : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(6, 3, 6))) {
                if (o instanceof EntityLivingBase) ((EntityLivingBase) o).attackEntityFrom(DamageSource.causeMobDamage(this), 6);
            }
            say("Domain Petir!");
        }
    }

    @Override
    public void setAttackTarget(EntityLivingBase e) {
        if (e != null && getAttackTarget() == null) say("Jadi kau yang berani menghalangi Ordo Kurotsuki?");
        super.setAttackTarget(e);
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 2), 0.5F);
        entityDropItem(new ItemStack(ElementalSkill.orb, 1, 3), 0.5F);
        entityDropItem(new ItemStack(ElementalSkill.recordOrdo), 0.5F);
    }

    @Override
    public void onDeath(DamageSource s) {
        say("Mustahil... Ordo... akan... membalas...");
        super.onDeath(s);
    }

    @Override
    protected boolean canDespawn() { return false; }
    @Override
    protected String getHurtSound() { return "game.player.hurt"; }
    @Override
    protected String getDeathSound() { return "game.player.die"; }
}
