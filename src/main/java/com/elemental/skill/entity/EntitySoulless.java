package com.elemental.skill.entity;

import com.elemental.skill.ESConfig;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Makhluk Tanpa Jiwa: sosok tinggi berjubah putih, dagu panjang, mata hampa. */
public class EntitySoulless extends EntityMob implements IBossDisplayData {
    private int tpCd = 80, grabCd = 60, ambient = 0, grabTicks = 0;

    public EntitySoulless(World w) {
        super(w);
        setSize(0.7F, 2.7F);
        experienceValue = 200;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(400.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.28D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(12.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            if (rand.nextInt(2) == 0) worldObj.spawnParticle("smoke", posX + (rand.nextDouble() - 0.5), posY + rand.nextDouble() * 2.6, posZ + (rand.nextDouble() - 0.5), 0, 0.01, 0);
            return;
        }
        if (++ambient >= 160) { ambient = 0; playSound(ElementalSkill.MODID + ":soulless", 2.0F, 0.9F + rand.nextFloat() * 0.2F); }
        EntityLivingBase t = getAttackTarget();
        if (t == null) return;
        WorldServer ws = (WorldServer) worldObj;
        if (--tpCd <= 0 && getDistanceToEntity(t) > 4) {
            tpCd = 100 + rand.nextInt(60);
            float yaw = t.rotationYaw * (float) Math.PI / 180F;
            double bx = t.posX + Math.sin(yaw) * 2.0, bz = t.posZ - Math.cos(yaw) * 2.0;
            ws.func_147487_a("largesmoke", posX, posY + 1.3, posZ, 50, 0.4, 1.0, 0.4, 0.02);
            setPositionAndUpdate(bx, t.posY, bz);
            ws.func_147487_a("largesmoke", bx, t.posY + 1.3, bz, 50, 0.4, 1.0, 0.4, 0.02);
            playSound(ElementalSkill.MODID + ":soulless", 1.5F, 1.4F);
            if (t instanceof EntityPlayer && ESConfig.bossMessages) ((EntityPlayer) t).addChatMessage(new ChatComponentText("§4§o...di belakangmu."));
        }
        if (grabTicks > 0) {
            grabTicks--;
            Skills.anim(this, Skills.P_GRAB, 0xD02A2A);
            float yaw = rotationYaw * (float) Math.PI / 180F;
            t.setPositionAndUpdate(posX - Math.sin(yaw) * 0.9, posY + 0.6, posZ + Math.cos(yaw) * 0.9);
            t.motionX = t.motionY = t.motionZ = 0;
            Skills.buff(t, "es_silence", 10);
            if (grabTicks == 0) {
                // Pisau Jiwa
                t.hurtResistantTime = 0;
                t.attackEntityFrom(DamageSource.causeMobDamage(this).setDamageBypassesArmor(), 18);
                heal(25);
                ws.func_147487_a("reddust", t.posX, t.posY + 1, t.posZ, 40, 0.4, 0.4, 0.4, 0);
                playSound(ElementalSkill.MODID + ":splat", 1.5F, 0.8F);
                grabCd = 160;
            }
            return;
        }
        if (--grabCd <= 0 && getDistanceToEntity(t) < 3.0) {
            grabTicks = 40;
            t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 9));
            t.addPotionEffect(new PotionEffect(Potion.blindness.id, 60, 0));
            t.addPotionEffect(new PotionEffect(Potion.weakness.id, 60, 4));
            if (t instanceof EntityPlayer) {
                ElementData d = ElementData.get((EntityPlayer) t);
                d.energy = 0;
                d.sync();
                ((EntityPlayer) t).addChatMessage(new ChatComponentText("\u00a7c[SISTEM] Lehermu dicengkeram! Seluruh tenaga elemenmu mati!"));
            }
            playSound(ElementalSkill.MODID + ":soulless", 1.5F, 0.6F);
        }
        // tak terdeteksi dari jauh
        if (getDistanceToEntity(t) > 10) addPotionEffect(new PotionEffect(Potion.invisibility.id, 25, 0));
        else removePotionEffect(Potion.invisibility.id);
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean r = super.attackEntityAsMob(e);
        if (r && e instanceof EntityLivingBase) ((EntityLivingBase) e).addPotionEffect(new PotionEffect(Potion.confusion.id, 100, 0));
        return r;
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        entityDropItem(new ItemStack(ElementalSkill.beastCore, 2, 2), 0.5F);
        entityDropItem(new ItemStack(ElementalSkill.orb, 1, 5), 0.5F);
        entityDropItem(new ItemStack(ElementalSkill.recordSoulless), 0.5F);
    }

    @Override
    protected boolean canDespawn() { return false; }
    @Override
    protected String getLivingSound() { return null; }
    @Override
    protected String getHurtSound() { return ElementalSkill.MODID + ":punch"; }
    @Override
    protected String getDeathSound() { return ElementalSkill.MODID + ":soulless"; }
}
