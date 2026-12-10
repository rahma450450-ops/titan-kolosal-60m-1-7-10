package com.elemental.skill.entity;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.Skills;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Bayi iblis 800 derajat: bersayap kelelawar, memakan api, jahil.
 * Beri Es Krim Matcha untuk menjinakkan; Beast Core membuatnya tumbuh sampai 1 meter.
 */
public class EntityLittleDemon extends EntityCreature {
    private String owner = "";
    private int heatCd = 0, sparkCd = 0, chatCd = 0;
    private float lastScale = -1;

    public EntityLittleDemon(World w) {
        super(w);
        setSize(0.45F, 0.9F);
        isImmuneToFire = true;
        experienceValue = 10;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Float.valueOf(0.55F)); // skala tubuh (0.55 bayi -> 1.0 satu meter)
        dataWatcher.addObject(21, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
    }

    public float getGrowth() { return dataWatcher.getWatchableObjectFloat(20); }
    public void setGrowth(float g) { dataWatcher.updateObject(20, Float.valueOf(Math.min(1.0F, Math.max(0.55F, g)))); }
    public boolean isTamed() { return dataWatcher.getWatchableObjectByte(21) != 0; }
    public EntityPlayer getOwner() { return owner.length() == 0 ? null : worldObj.getPlayerEntityByName(owner); }

    private void say(EntityPlayer p, String s) { if (p != null) p.addChatMessage(new ChatComponentText("§dIblis Kecil: §f" + s)); }

    @Override
    public boolean attackEntityFrom(DamageSource s, float a) {
        if (s.isFireDamage()) { heal(a); return false; }
        if (s.getEntity() instanceof EntityPlayer && isTamed()) return false;
        boolean r = super.attackEntityFrom(s, a);
        if (r && s.getEntity() instanceof EntityLivingBase && !isTamed()) {
            EntityLivingBase e = (EntityLivingBase) s.getEntity();
            e.setFire(2);
            if (e instanceof EntityPlayer) say((EntityPlayer) e, "Wleee! Nggak kena~");
        }
        return r;
    }

    @Override
    protected void fall(float d) {}

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        float g = getGrowth();
        if (g != lastScale) { lastScale = g; setSize(0.45F * g / 0.55F * 0.55F + 0.1F, 1.0F * g); }
        if (!onGround && motionY < 0) motionY *= 0.55D;
        fallDistance = 0;
        if (worldObj.isRemote) {
            if (rand.nextInt(5) == 0) worldObj.spawnParticle("flame", posX + (rand.nextDouble() - 0.5) * width, posY + rand.nextDouble() * height, posZ + (rand.nextDouble() - 0.5) * width, 0, 0.01, 0);
            return;
        }
        if (heatCd > 0) heatCd--;
        if (sparkCd > 0) sparkCd--;
        if (chatCd > 0) chatCd--;
        // Hawa panas 800 derajat: lepas dari kurungan es / ikatan
        boolean trapped = getEntityData().getInteger("es_bind") > 0;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY), bz = MathHelper.floor_double(posZ);
        for (int dx = -1; dx <= 1 && !trapped; dx++) for (int dz = -1; dz <= 1; dz++) if (worldObj.getBlock(bx + dx, by, bz + dz) == Blocks.ice || worldObj.getBlock(bx + dx, by, bz + dz) == Blocks.packed_ice) trapped = true;
        if (trapped && heatCd <= 0) {
            heatCd = 80;
            for (int dx = -2; dx <= 2; dx++) for (int dy = -1; dy <= 3; dy++) for (int dz = -2; dz <= 2; dz++) {
                if (worldObj.getBlock(bx + dx, by + dy, bz + dz) == Blocks.ice || worldObj.getBlock(bx + dx, by + dy, bz + dz) == Blocks.packed_ice) worldObj.setBlockToAir(bx + dx, by + dy, bz + dz);
            }
            getEntityData().setInteger("es_bind", 0);
            removePotionEffect(2); removePotionEffect(8);
            ((WorldServer) worldObj).func_147487_a("flame", posX, posY + 0.5, posZ, 60, 1, 0.6, 1, 0.08);
            playSound("random.fizz", 1.0F, 1.0F);
        }
        EntityPlayer own = getOwner();
        EntityLivingBase target = getAttackTarget();
        if (isTamed() && own != null) {
            if (target == null || !target.isEntityAlive()) {
                EntityLivingBase t = own.getAITarget() != null ? own.getAITarget() : own.getLastAttacker();
                if (t != null && t.isEntityAlive() && t != this && Skills.hostile(own, t)) setAttackTarget(t); else setAttackTarget(null);
                target = getAttackTarget();
            }
        }
        double gx, gy, gz;
        if (target != null) { gx = target.posX; gy = target.posY + target.height + 0.8; gz = target.posZ; }
        else if (own != null && isTamed()) {
            float yaw = (own.rotationYaw + 90) * (float) Math.PI / 180F;
            gx = own.posX + MathHelper.cos(yaw) * 1.2; gy = own.posY + 1.8; gz = own.posZ + MathHelper.sin(yaw) * 1.2;
            if (getDistanceSqToEntity(own) > 30 * 30) setPositionAndUpdate(own.posX, own.posY + 1.5, own.posZ);
        } else { gx = posX + (rand.nextDouble() - 0.5) * 6; gy = posY + (rand.nextDouble() - 0.4) * 2; gz = posZ + (rand.nextDouble() - 0.5) * 6; }
        double dx = gx - posX, dy = gy - posY, dz = gz - posZ, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l > 0.8) {
            double sp = target != null ? 0.09 : 0.05;
            motionX += dx / l * sp; motionY += dy / l * sp * 1.2; motionZ += dz / l * sp;
            motionX *= 0.9; motionZ *= 0.9;
            rotationYaw = rotationYawHead = renderYawOffset = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90F;
        }
        if (target != null && sparkCd <= 0 && getDistanceToEntity(target) < 16 && canEntityBeSeen(target)) {
            sparkCd = 30 + rand.nextInt(20);
            Skills.anim(this, Skills.P_THROW, 0xFF6020);
            EntityElementBolt b = new EntityElementBolt(worldObj, this, EntityElementBolt.DEMON, 4 + getGrowth() * 6);
            b.setThrowableHeading(target.posX - posX, target.posY + target.getEyeHeight() - posY - 0.5, target.posZ - posZ, 1.3F, 2.0F);
            worldObj.spawnEntityInWorld(b);
            if (getDistanceToEntity(target) < 2.5) { target.attackEntityFrom(DamageSource.causeMobDamage(this), 8 * getGrowth()); target.addVelocity((target.posX - posX) * 0.6, 0.4, (target.posZ - posZ) * 0.6); }
        }
        if (!isTamed() && chatCd <= 0) {
            EntityPlayer p = worldObj.getClosestPlayerToEntity(this, 6);
            if (p != null) {
                chatCd = 400;
                boolean crab = p.getHeldItem() != null && p.getHeldItem().getItem() == ElementalSkill.crabArm;
                say(p, crab ? "Oh! Papa Capit Kepiting datang!" : "Hehehe! Ayo main kejar-kejaran!");
            }
        }
    }

    @Override
    protected boolean isAIEnabled() { return false; }

    @Override
    protected void updateEntityActionState() {}

    @Override
    protected boolean interact(EntityPlayer p) {
        ItemStack s = p.getHeldItem();
        if (worldObj.isRemote) return true;
        if (s != null && s.getItem() == ElementalSkill.matcha) {
            if (!p.capabilities.isCreativeMode) s.stackSize--;
            dataWatcher.updateObject(21, Byte.valueOf((byte) 1));
            owner = p.getCommandSenderName();
            heal(10);
            say(p, "Es krim matcha!! Enak banget! Mulai sekarang aku ikut Papa!");
            ((WorldServer) worldObj).func_147487_a("heart", posX, posY + height, posZ, 6, 0.4, 0.3, 0.4, 0);
            return true;
        }
        if (s != null && s.getItem() == ElementalSkill.beastCore) {
            if (!p.capabilities.isCreativeMode) s.stackSize--;
            setGrowth(getGrowth() + 0.15F);
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40 + 60 * (getGrowth() - 0.55F) / 0.45F);
            heal(20);
            say(p, getGrowth() >= 1.0F ? "Aku sudah satu meter! Sekarang aku bisa ngomong lancar, tahu!" : "Maem~ Kriuk kriuk!");
            playSound("random.burp", 1.0F, 1.4F);
            return true;
        }
        say(p, isTamed() ? "Papa! Main lagi yuk!" : "Mau es krim matcha... kasih dong~");
        return true;
    }

    @Override
    protected String getLivingSound() { return ElementalSkill.MODID + ":imp"; }
    @Override
    protected String getHurtSound() { return "mob.bat.hurt"; }
    @Override
    protected String getDeathSound() { return "mob.blaze.death"; }
    @Override
    protected boolean canDespawn() { return false; }

    @Override
    public void writeEntityToNBT(NBTTagCompound c) {
        super.writeEntityToNBT(c);
        c.setFloat("Growth", getGrowth());
        c.setBoolean("Tamed", isTamed());
        c.setString("Owner", owner);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound c) {
        super.readEntityFromNBT(c);
        setGrowth(c.hasKey("Growth") ? c.getFloat("Growth") : 0.55F);
        dataWatcher.updateObject(21, Byte.valueOf((byte) (c.getBoolean("Tamed") ? 1 : 0)));
        owner = c.getString("Owner");
    }
}
