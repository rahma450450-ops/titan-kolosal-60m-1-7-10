package com.elemental.skill.entity;

import com.elemental.skill.ElementalSkill;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Iblis Kecil: imp pink bersayap, kebal api (menyerap api), menembak bola api. */
public class EntityLittleDemon extends EntityMob {
    private int shootCd = 40;

    public EntityLittleDemon(World w) {
        super(w);
        setSize(0.6F, 1.2F);
        isImmuneToFire = true;
        experienceValue = 12;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.32D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        if (s.isFireDamage()) { heal(a * 0.5F); return false; }
        return super.attackEntityFrom(s, a);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!onGround && motionY < 0) motionY *= 0.6D;
        fallDistance = 0;
        if (worldObj.isRemote) {
            if (rand.nextInt(4) == 0) worldObj.spawnParticle("flame", posX + (rand.nextDouble() - 0.5) * width, posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - 0.5) * width, 0, 0.02, 0);
            return;
        }
        EntityLivingBase t = getAttackTarget();
        if (t != null) {
            if (posY < t.posY + 2.5 && rand.nextInt(6) == 0) motionY = 0.35D;
            if (--shootCd <= 0 && getDistanceToEntity(t) < 20 && canEntityBeSeen(t)) {
                shootCd = 50 + rand.nextInt(30);
                EntityElementBolt b = new EntityElementBolt(worldObj, this, 4);
                double dx = t.posX - posX, dy = t.posY + t.getEyeHeight() - (posY + getEyeHeight()), dz = t.posZ - posZ;
                b.setThrowableHeading(dx, dy, dz, 1.2F, 2.0F);
                worldObj.spawnEntityInWorld(b);
                playSound("mob.ghast.fireball", 0.8F, 1.6F);
            }
        }
    }

    @Override
    protected void fall(float d) {}

    @Override
    protected String getLivingSound() { return ElementalSkill.MODID + ":imp"; }
    @Override
    protected String getHurtSound() { return "mob.bat.hurt"; }
    @Override
    protected String getDeathSound() { return "mob.blaze.death"; }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (rand.nextInt(4) == 0) entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 0), 0.3F);
        if (rand.nextInt(40) == 0) entityDropItem(new ItemStack(ElementalSkill.orb, 1, 0), 0.3F);
        dropItem(net.minecraft.init.Items.blaze_powder, 1 + rand.nextInt(2 + looting));
    }

    @Override
    public boolean getCanSpawnHere() {
        return worldObj.difficultySetting != net.minecraft.world.EnumDifficulty.PEACEFUL && worldObj.checkNoEntityCollision(boundingBox) && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty() && (worldObj.provider.isHellWorld || isValidLightLevel());
    }
}
