package com.elemental.skill.entity;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Serigala Besi (Rank B) — dan Abyssal Iron Wolf (Lv.100, Rank SS) versi raksasa.
 * Baja menyerap panas: api biasa lemah, tapi Thermal Shock (beku lalu dibakar) meretakkan pelatnya.
 */
public class EntityIronWolf extends EntityMob implements IBossDisplayData {
    private int chargeCd = 80, beamCd = 160, beamTicks = 0;

    public EntityIronWolf(World w) {
        super(w);
        setSize(0.9F, 1.0F);
        experienceValue = 12;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.34D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    public boolean isGiant() { return dataWatcher.getWatchableObjectByte(20) != 0; }

    public void setGiant(boolean g) {
        dataWatcher.updateObject(20, Byte.valueOf((byte) (g ? 1 : 0)));
        if (g) {
            setSize(3.2F, 4.2F);
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(600.0D);
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(18.0D);
            getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
            getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
            setHealth(600);
            experienceValue = 300;
        }
    }

    @Override
    public String getCommandSenderName() { return isGiant() ? "Abyssal Iron Wolf (Lv.100 SS)" : "Serigala Besi"; }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        boolean frozen = getEntityData().getInteger("es_frozen") > 0 || (getActivePotionEffect(Potion.moveSlowdown) != null && getActivePotionEffect(Potion.moveSlowdown).getAmplifier() >= 2);
        if (s.isFireDamage() || (s.getEntity() != null && s.getEntity().isBurning() && s.getEntity() == s.getSourceOfDamage())) {
            if (frozen) {
                a *= 3.0F;
                getEntityData().setInteger("es_frozen", 0);
                if (!worldObj.isRemote) {
                    ((WorldServer) worldObj).func_147487_a("explode", posX, posY + height / 2, posZ, 10, width / 2, height / 2, width / 2, 0.05);
                    playSound("random.anvil_land", 1.2F, 0.6F);
                    if (s.getEntity() instanceof EntityPlayer) ((EntityPlayer) s.getEntity()).addChatMessage(new ChatComponentText("§6THERMAL SHOCK! §fPelat baja retak karena perubahan suhu ekstrem!"));
                }
            } else if (s.isFireDamage()) a *= 0.4F;
        }
        return super.attackEntityFrom(s, a);
    }

    @Override
    public boolean isBurning() { return false; }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        extinguish();
        if (isGiant() && width < 3.0F) setSize(3.2F, 4.2F);
        if (worldObj.isRemote) return;
        EntityLivingBase t = getAttackTarget();
        if (t == null) return;
        if (--chargeCd <= 0 && getDistanceToEntity(t) > 5 && getDistanceToEntity(t) < 24) {
            chargeCd = isGiant() ? 70 : 100;
            double dx = t.posX - posX, dz = t.posZ - posZ, l = Math.sqrt(dx * dx + dz * dz);
            motionX = dx / l * (isGiant() ? 2.2 : 1.4); motionZ = dz / l * (isGiant() ? 2.2 : 1.4); motionY = 0.4;
            playSound("mob.wolf.growl", isGiant() ? 3.0F : 1.0F, isGiant() ? 0.5F : 0.8F);
        }
        if (isGiant()) {
            if (beamTicks > 0) {
                beamTicks--;
                ((WorldServer) worldObj).func_147487_a("reddust", posX, posY + height * 0.7, posZ, 20, 1, 0.5, 1, 0);
                if (beamTicks == 0) {
                    for (EntityLivingBase e : Skills.enemiesOf(this, t.posX, t.posY, t.posZ, 4)) { e.hurtResistantTime = 0; e.attackEntityFrom(DamageSource.causeMobDamage(this), 24); }
                    worldObj.newExplosion(this, t.posX, t.posY, t.posZ, 3.0F, false, false);
                }
            } else if (--beamCd <= 0 && canEntityBeSeen(t)) {
                beamCd = 200;
                beamTicks = 40;
                playSound("mob.wither.spawn", 2.0F, 1.5F);
            }
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean r = super.attackEntityAsMob(e);
        if (r && isGiant()) e.addVelocity((e.posX - posX) * 0.5, 0.8, (e.posZ - posZ) * 0.5);
        return r;
    }

    @Override
    protected String getLivingSound() { return "mob.wolf.growl"; }
    @Override
    protected String getHurtSound() { return "random.anvil_land"; }
    @Override
    protected String getDeathSound() { return "mob.irongolem.death"; }
    @Override
    protected float getSoundPitch() { return isGiant() ? 0.5F : 0.8F; }
    @Override
    protected float getSoundVolume() { return isGiant() ? 3.0F : 1.0F; }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        dropItem(net.minecraft.init.Items.iron_ingot, (isGiant() ? 12 : 1) + rand.nextInt(2 + looting));
        if (isGiant()) { entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 3), 0.5F); entityDropItem(new ItemStack(ElementalSkill.recordFight), 0.5F); }
        else if (rand.nextInt(3) == 0) entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 1), 0.5F);
    }

    @Override
    protected boolean canDespawn() { return !isGiant(); }

    @Override
    public void writeEntityToNBT(NBTTagCompound c) { super.writeEntityToNBT(c); c.setBoolean("Giant", isGiant()); }

    @Override
    public void readEntityFromNBT(NBTTagCompound c) {
        float hp = getHealth();
        super.readEntityFromNBT(c);
        if (c.getBoolean("Giant")) { setGiant(true); setHealth(c.getFloat("HealF") > 0 ? c.getFloat("HealF") : hp); }
    }
}
