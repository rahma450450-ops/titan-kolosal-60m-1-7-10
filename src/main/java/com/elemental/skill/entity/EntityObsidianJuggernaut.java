package com.elemental.skill.entity;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Obsidian Juggernaut (Monster Rank A): beruang 7 meter berlapis obsidian membara. */
public class EntityObsidianJuggernaut extends EntityMob {
    private int slamCd = 100;

    public EntityObsidianJuggernaut(World w) {
        super(w);
        setSize(2.6F, 3.6F);
        isImmuneToFire = true;
        experienceValue = 60;
        stepHeight = 1.5F;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(260.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.27D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(16.0D);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    @Override
    public String getCommandSenderName() { return "Obsidian Juggernaut"; }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        boolean frozen = getEntityData().getInteger("es_frozen") > 0 || (getActivePotionEffect(Potion.moveSlowdown) != null && getActivePotionEffect(Potion.moveSlowdown).getAmplifier() >= 2);
        if (s.isFireDamage() && !frozen) return false;
        if (frozen && (s.isFireDamage() || (s.getEntity() != null && s.getEntity().getEntityData().getInteger("es_overcharge") > 0))) {
            a = a * 3 + 10;
            getEntityData().setInteger("es_frozen", 0);
            if (!worldObj.isRemote) {
                ((WorldServer) worldObj).func_147487_a("blockcrack_49_0", posX, posY + 2, posZ, 60, 1.2, 1.5, 1.2, 0.2);
                if (s.getEntity() instanceof EntityPlayer) ((EntityPlayer) s.getEntity()).addChatMessage(new ChatComponentText("§6Lapisan obsidian retak parah karena perubahan suhu mendadak!"));
            }
        } else if (!s.isUnblockable()) a *= 0.6F;
        return super.attackEntityFrom(s, a);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            if (rand.nextInt(3) == 0) worldObj.spawnParticle("lava", posX + (rand.nextDouble() - 0.5) * width, posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - 0.5) * width, 0, 0, 0);
            return;
        }
        EntityLivingBase t = getAttackTarget();
        if (t != null && --slamCd <= 0 && getDistanceToEntity(t) < 7) {
            slamCd = 120;
            for (EntityLivingBase e : Skills.enemiesOf(this, posX, posY, posZ, 7)) {
                e.attackEntityFrom(DamageSource.causeMobDamage(this), 12);
                e.addVelocity((e.posX - posX) * 0.2, 0.7, (e.posZ - posZ) * 0.2);
            }
            ((WorldServer) worldObj).func_147487_a("blockcrack_49_0", posX, posY + 0.2, posZ, 80, 3, 0.2, 3, 0.2);
            playSound("random.explode", 1.5F, 0.6F);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        boolean r = super.attackEntityAsMob(e);
        if (r) { e.setFire(4); e.addVelocity((e.posX - posX) * 0.4, 0.5, (e.posZ - posZ) * 0.4); }
        return r;
    }

    @Override
    protected String getLivingSound() { return ElementalSkill.MODID + ":juggernaut"; }
    @Override
    protected String getHurtSound() { return "dig.stone"; }
    @Override
    protected String getDeathSound() { return "mob.irongolem.death"; }
    @Override
    protected float getSoundPitch() { return 0.5F; }
    @Override
    protected float getSoundVolume() { return 2.0F; }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        entityDropItem(new ItemStack(ElementalSkill.beastCore, 1, 2), 0.5F);
        dropItem(net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.obsidian), 2 + rand.nextInt(3 + looting));
    }
}
