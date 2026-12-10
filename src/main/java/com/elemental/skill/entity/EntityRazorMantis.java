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

/** Venomous Razor Mantis (Monster Rank B): belalang sembah 4 meter, sabit bergerigi beracun asam. */
public class EntityRazorMantis extends EntityMob {
    private int leapCd = 60;

    public EntityRazorMantis(World w) {
        super(w);
        setSize(1.4F, 3.4F);
        experienceValue = 25;
        stepHeight = 1.5F;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(70.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.36D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    @Override
    public String getCommandSenderName() { return "Venomous Razor Mantis"; }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) return;
        EntityLivingBase t = getAttackTarget();
        if (t != null && --leapCd <= 0 && onGround && getDistanceToEntity(t) > 4 && getDistanceToEntity(t) < 16) {
            leapCd = 80;
            double dx = t.posX - posX, dz = t.posZ - posZ, l = Math.sqrt(dx * dx + dz * dz);
            motionX = dx / l * 1.3; motionZ = dz / l * 1.3; motionY = 0.7;
            playSound("mob.spider.say", 1.5F, 0.5F);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean r = super.attackEntityAsMob(e);
        if (r && e instanceof EntityLivingBase) ((EntityLivingBase) e).addPotionEffect(new PotionEffect(Potion.poison.id, 100, 1));
        return r;
    }

    @Override
    protected void fall(float d) {}
    @Override
    protected String getLivingSound() { return ElementalSkill.MODID + ":mantis"; }
    @Override
    protected String getHurtSound() { return "mob.spider.say"; }
    @Override
    protected String getDeathSound() { return "mob.spider.death"; }
    @Override
    protected float getSoundPitch() { return 0.6F; }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (rand.nextInt(2) == 0) entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 1), 0.5F);
        dropItem(net.minecraft.init.Items.spider_eye, 1 + rand.nextInt(2 + looting));
    }
}
