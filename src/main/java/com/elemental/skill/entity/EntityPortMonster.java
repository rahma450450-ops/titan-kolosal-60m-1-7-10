package com.elemental.skill.entity;

import com.elemental.skill.ElementalSkill;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

/** Monster Pelabuhan: makhluk laut berlendir dari dermaga. */
public class EntityPortMonster extends EntityMob {
    public EntityPortMonster(World w) {
        super(w);
        setSize(0.9F, 2.0F);
        experienceValue = 15;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(45.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.27D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
    }

    @Override
    public boolean canBreatheUnderwater() { return true; }

    @Override
    public boolean isPushedByWater() { return false; }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (isInWater()) {
            EntityLivingBase t = getAttackTarget();
            if (t != null) {
                double dx = t.posX - posX, dy = t.posY - posY, dz = t.posZ - posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.01;
                motionX += dx / l * 0.04; motionY += dy / l * 0.04; motionZ += dz / l * 0.04;
            }
        }
        if (worldObj.isRemote && rand.nextInt(5) == 0) worldObj.spawnParticle("dripWater", posX + (rand.nextDouble() - 0.5), posY + rand.nextDouble() * 2, posZ + (rand.nextDouble() - 0.5), 0, 0, 0);
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean r = super.attackEntityAsMob(e);
        if (r && e instanceof EntityLivingBase) ((EntityLivingBase) e).addPotionEffect(new PotionEffect(Potion.poison.id, 60, 0));
        return r;
    }

    @Override
    protected String getLivingSound() { return ElementalSkill.MODID + ":port"; }
    @Override
    protected String getHurtSound() { return "mob.slime.big"; }
    @Override
    protected String getDeathSound() { return "mob.slime.big"; }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (rand.nextInt(3) == 0) entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, rand.nextInt(6) == 0 ? 1 : 0), 0.3F);
        dropItem(net.minecraft.init.Items.fish, 1 + rand.nextInt(2 + looting));
    }
}
