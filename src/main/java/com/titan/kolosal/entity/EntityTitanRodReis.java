package com.titan.kolosal.entity;

import java.util.List;

import com.titan.kolosal.TitanConfig;
import com.titan.kolosal.TitanKolosalMod;
import com.titan.kolosal.item.ItemODMAntiTitanBlade;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Titan Rod Reis: raksasa yang merangkak.
 *
 * Tinggi 40 blok saat merangkak. Sesekali dia menegakkan badan sampai 120 blok,
 * menahan sebentar, lalu menghantamkan seluruh tubuhnya ke tanah.
 *
 * Ringan dengan cara yang sama seperti Titan Kolosal: noClip + menapak permukaan
 * lewat heightmap, AI sendiri tanpa pathfinding, dan perusakan blok dijatah.
 */
public class EntityTitanRodReis extends EntityCreature implements IBossDisplayData, ITitanBody {

    public static final int RISE = 50, HOLD = 30, SLAM = 10, RECOVER = 30;
    public static final int BITE_TIME = 20, BITE_HIT = 10;
    public static final int DEATH_TIME = 110, FALL_TIME = 45;

    public static final byte EV_BITE = 50;
    public static final byte EV_SLAM = 51;
    public static final byte EV_DRAG = 52;
    public static final byte EV_RISE = 53;

    public static final int PART_NAPE = 5;

    private static final int DW_FLAGS = 16;
    private static final int DW_STAND = 17;
    private static final int DW_BITE = 18;
    private static final int DW_SLAM = 19;
    private static final int FLAG_STEAM = 1;

    /** {sisi, maju, setengahX, setengahZ, yBawah, yAtas} tiap bagian tubuh, dalam blok. */
    private static final double[][] PARTS_CRAWL = {
            { 0, -22, 14, 14, 0, 10 }, { 0, 0, 12, 11, 0, 18 }, { 0, 16, 13, 13, 6, 34 },
            { 0, 34, 12, 13, 10, 40 }, { 0, 54, 14, 13, 4, 30 }, { 0, 70, 8, 8, 6, 22 },
            { 0, 86, 9, 12, 0, 20 }, { -16, 76, 7, 18, 0, 14 }, { 16, 76, 7, 18, 0, 14 } };
    private static final double[][] PARTS_STAND = {
            { 0, 0, 12, 10, 0, 42 }, { 0, 1, 12, 11, 37, 53 }, { 0, 2, 12, 11, 50, 66 },
            { 0, 2, 10, 9, 63, 79 }, { 0, 2, 14, 10, 76, 100 }, { 0, -6, 7, 7, 100, 110 },
            { 0, 2, 8, 10, 107, 121 }, { -16, 2, 6, 6, 62, 98 }, { 16, 2, 6, 6, 62, 98 } };

    private int phase; // 0 merangkak, 1 bangkit, 2 menahan, 3 menghantam, 4 pulih
    private int phaseTicks;
    private int standCooldown = 160;
    private int biteTicks, biteCooldown;
    private double crushAccum, dragAccum;
    private int wanderTicks;
    private float wanderYaw;

    // interpolasi di sisi client
    private float clientStand, clientPrevStand, clientSlam, clientPrevSlam, clientJaw, clientPrevJaw;

    public EntityTitanRodReis(World world) {
        super(world);
        this.setSize(22.0F, 40.0F);
        this.noClip = true;
        this.isImmuneToFire = true;
        this.experienceValue = 900;
        this.renderDistanceWeight = 10.0D;
        this.ignoreFrustumCheck = true;
        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, false));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityVillager.class, 30, false));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_FLAGS, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_STAND, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_BITE, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_SLAM, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(TitanConfig.rodReisHealth);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(TitanConfig.rodReisSpeed);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(TitanConfig.rodReisDamage);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(96.0D);
    }

    // ------------------------------------------------------------------ keadaan

    private boolean getTitanFlag(int f) {
        return (this.dataWatcher.getWatchableObjectByte(DW_FLAGS) & f) != 0;
    }

    private void setTitanFlag(int f, boolean on) {
        byte b = this.dataWatcher.getWatchableObjectByte(DW_FLAGS);
        this.dataWatcher.updateObject(DW_FLAGS, Byte.valueOf((byte) (on ? (b | f) : (b & ~f))));
    }

    public boolean isSteaming() {
        return getTitanFlag(FLAG_STEAM);
    }

    /** 0 = merangkak (40 blok), 1 = berdiri penuh (120 blok). */
    @SideOnly(Side.CLIENT)
    public float getStand(float pt) {
        return this.clientPrevStand + (this.clientStand - this.clientPrevStand) * pt;
    }

    @SideOnly(Side.CLIENT)
    public float getSlam(float pt) {
        return this.clientPrevSlam + (this.clientSlam - this.clientPrevSlam) * pt;
    }

    @SideOnly(Side.CLIENT)
    public float getJawOpen(float pt) {
        return this.clientPrevJaw + (this.clientJaw - this.clientPrevJaw) * pt;
    }

    /** Dipakai juga di server untuk menghitung kotak bagian tubuh. */
    public float standFactor() {
        return this.dataWatcher.getWatchableObjectInt(DW_STAND) / 100.0F;
    }

    public boolean isStanding() {
        return standFactor() > 0.5F;
    }

    @Override
    public float getEyeHeight() {
        return 12.0F + 102.0F * standFactor();
    }

    // ------------------------------------------------------------------ kotak bagian tubuh

    @Override
    public AxisAlignedBB[] getPartBoxes() {
        float stand = standFactor();
        double yaw = Math.toRadians(this.renderYawOffset);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);   // kanan
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);  // depan
        double ac = Math.abs(rx), as = Math.abs(rz);
        AxisAlignedBB[] out = new AxisAlignedBB[PARTS_CRAWL.length];
        for (int i = 0; i < out.length; i++) {
            double[] a = PARTS_CRAWL[i], b = PARTS_STAND[i];
            double side = a[0] + (b[0] - a[0]) * stand;
            double fwd = a[1] + (b[1] - a[1]) * stand;
            double hx = a[2] + (b[2] - a[2]) * stand;
            double hz = a[3] + (b[3] - a[3]) * stand;
            double y0 = a[4] + (b[4] - a[4]) * stand;
            double y1 = a[5] + (b[5] - a[5]) * stand;
            double cx = this.posX + rx * side + fx * fwd;
            double cz = this.posZ + rz * side + fz * fwd;
            double ex = ac * hx + as * hz;
            double ez = as * hx + ac * hz;
            out[i] = AxisAlignedBB.getBoundingBox(cx - ex, this.posY + y0, cz - ez, cx + ex, this.posY + y1, cz + ez);
        }
        return out;
    }

    private static double distToBox(AxisAlignedBB b, double x, double y, double z) {
        double dx = Math.max(Math.max(b.minX - x, 0.0D), x - b.maxX);
        double dy = Math.max(Math.max(b.minY - y, 0.0D), y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - z, 0.0D), z - b.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Override
    public boolean canPlayerReach(EntityPlayer p) {
        double reach = 7.5D;
        ItemStack held = p.getCurrentEquippedItem();
        if (held != null && held.getItem() instanceof ItemODMAntiTitanBlade) reach += 2.5D;
        double ey = p.boundingBox.minY + p.height * 0.85D;
        for (AxisAlignedBB b : getPartBoxes()) {
            if (distToBox(b, p.posX, ey, p.posZ) <= reach) return true;
        }
        return false;
    }

    /** Titik mulut, untuk gigitan dan uap. */
    public double[] getMouthPos() {
        AxisAlignedBB h = getPartBoxes()[6];
        return new double[] { (h.minX + h.maxX) / 2.0D, h.minY + (h.maxY - h.minY) * 0.25D, (h.minZ + h.maxZ) / 2.0D };
    }

    // ------------------------------------------------------------------ fisika ringan

    @Override
    public boolean handleWaterMovement() {
        return false;
    }

    @Override
    public boolean handleLavaMovement() {
        return false;
    }

    @Override
    protected void collideWithNearbyEntities() {
    }

    @Override
    public void applyEntityCollision(Entity e) {
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    protected void fall(float distance) {
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public int getTotalArmorValue() {
        return 6;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote) {
            this.clientPrevStand = this.clientStand;
            this.clientPrevSlam = this.clientSlam;
            this.clientPrevJaw = this.clientJaw;
            this.clientStand = this.dataWatcher.getWatchableObjectInt(DW_STAND) / 100.0F;
            this.clientSlam = this.dataWatcher.getWatchableObjectInt(DW_SLAM) / 100.0F;
            int bite = this.dataWatcher.getWatchableObjectInt(DW_BITE);
            float jaw = 0.0F;
            if (bite > 0) {
                jaw = bite > BITE_HIT ? (BITE_TIME - bite) / (float) (BITE_TIME - BITE_HIT) : bite / (float) BITE_HIT;
            } else if (this.clientStand > 0.3F && this.clientSlam < 0.1F) {
                jaw = 0.75F * this.clientStand;
            }
            this.clientJaw = jaw;
            TitanKolosalMod.proxy.rodReisClientTick(this);
            return;
        }
        if (this.getHealth() <= 0.0F) return;

        if (this.ticksExisted % 20 == 0 && this.getHealth() < this.getMaxHealth()) this.heal(4.0F);

        if (this.biteTicks > 0) {
            this.biteTicks--;
            if (this.biteTicks == BITE_HIT) doBite();
        }
        if (this.biteCooldown > 0) this.biteCooldown--;
        if (this.standCooldown > 0) this.standCooldown--;

        updateStandPhase();
        this.dataWatcher.updateObject(DW_BITE, Integer.valueOf(this.biteTicks));

        // selalu beruap; lebih deras kalau terluka
        setTitanFlag(FLAG_STEAM, this.getHealth() < this.getMaxHealth() * 0.7F || this.phase != 0);

        if (this.ticksExisted % 10 == 0) radiateHeat();
        if (this.ticksExisted % 20 == 5) igniteAround();
    }

    // ------------------------------------------------------------------ panas tubuh

    /** Jarak terdekat dari sebuah titik ke kulit titan (0 kalau di dalam badan). */
    public double distanceToBody(double x, double y, double z) {
        double best = Double.MAX_VALUE;
        for (AxisAlignedBB b : getPartBoxes()) {
            double d = distToBox(b, x, y, z);
            if (d < best) best = d;
        }
        return best;
    }

    /** Kotak yang memuat seluruh badan. */
    public AxisAlignedBB bodyBounds() {
        AxisAlignedBB[] p = getPartBoxes();
        double x0 = p[0].minX, y0 = p[0].minY, z0 = p[0].minZ, x1 = p[0].maxX, y1 = p[0].maxY, z1 = p[0].maxZ;
        for (AxisAlignedBB b : p) {
            x0 = Math.min(x0, b.minX); y0 = Math.min(y0, b.minY); z0 = Math.min(z0, b.minZ);
            x1 = Math.max(x1, b.maxX); y1 = Math.max(y1, b.maxY); z1 = Math.max(z1, b.maxZ);
        }
        return AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1);
    }

    /**
     * Rod Reis panas seperti tungku: makin dekat ke kulitnya makin sakit, dan di jarak
     * dekat ikut terbakar. Dua kali per detik, cuma entity di sekitar badan yang dicek.
     */
    private void radiateHeat() {
        double hr = TitanConfig.rodReisHeatRadius;
        if (hr <= 0.0D || TitanConfig.rodReisHeatDamage <= 0.0F) return;
        AxisAlignedBB area = bodyBounds().expand(hr, hr, hr);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, area);
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o instanceof ITitanBody) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t instanceof EntityPlayer && ((EntityPlayer) t).capabilities.disableDamage) continue;
            double d = distanceToBody(t.posX, t.boundingBox.minY + t.height * 0.5D, t.posZ);
            if (d > hr) continue;
            float f = (float) (1.0D - d / hr);
            // dua kali per detik -> setengah damage per detik tiap kali
            float dmg = 0.5F + TitanConfig.rodReisHeatDamage * 0.5F * f * f;
            t.attackEntityFrom(TitanKolosalMod.DMG_HEAT, dmg);
            if (f > 0.4F) t.setFire(2 + (int) (6.0F * f));
        }
    }

    /** Daun, kayu, dan rumput di dekat kulitnya terbakar. Dijatah: 14 percobaan per detik. */
    private void igniteAround() {
        if (!TitanConfig.rodReisIgnite || TitanConfig.rodReisHeatRadius <= 0.0D) return;
        if (!this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        AxisAlignedBB b = bodyBounds();
        double reach = Math.min(10.0D, TitanConfig.rodReisHeatRadius * 0.4D);
        for (int i = 0; i < 14; i++) {
            int x = MathHelper.floor_double(b.minX - reach + this.rand.nextDouble() * (b.maxX - b.minX + reach * 2.0D));
            int z = MathHelper.floor_double(b.minZ - reach + this.rand.nextDouble() * (b.maxZ - b.minZ + reach * 2.0D));
            if (!this.worldObj.blockExists(x, 64, z)) continue;
            int y = this.worldObj.getHeightValue(x, z);
            if (y <= 1 || y >= 255) continue;
            Block below = this.worldObj.getBlock(x, y - 1, z);
            if (this.worldObj.getBlock(x, y, z) != Blocks.air) continue;
            if (below != Blocks.grass && !below.isFlammable(this.worldObj, x, y - 1, z, ForgeDirection.UP)) continue;
            if (distanceToBody(x + 0.5D, y, z + 0.5D) > reach) continue;
            this.worldObj.setBlock(x, y, z, Blocks.fire, 0, 3);
        }
    }

    private void updateStandPhase() {
        float stand;
        float slam = 0.0F;
        if (this.phase == 0) {
            stand = 0.0F;
        } else {
            this.phaseTicks++;
            if (this.phase == 1) {
                stand = Math.min(1.0F, this.phaseTicks / (float) RISE);
                if (this.phaseTicks >= RISE) {
                    this.phase = 2;
                    this.phaseTicks = 0;
                    this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 12.0F, 0.35F);
                }
            } else if (this.phase == 2) {
                stand = 1.0F;
                if (this.phaseTicks >= HOLD) {
                    this.phase = 3;
                    this.phaseTicks = 0;
                }
            } else if (this.phase == 3) {
                stand = 1.0F;
                slam = Math.min(1.0F, this.phaseTicks / (float) SLAM);
                if (this.phaseTicks >= SLAM) {
                    this.phase = 4;
                    this.phaseTicks = 0;
                    doSlam();
                }
            } else {
                stand = Math.max(0.0F, 1.0F - this.phaseTicks / (float) RECOVER);
                slam = Math.max(0.0F, 1.0F - this.phaseTicks / (float) RECOVER);
                if (this.phaseTicks >= RECOVER) {
                    this.phase = 0;
                    this.phaseTicks = 0;
                    this.standCooldown = TitanConfig.rodReisStandCooldown;
                }
            }
        }
        this.dataWatcher.updateObject(DW_STAND, Integer.valueOf((int) (stand * 100.0F)));
        this.dataWatcher.updateObject(DW_SLAM, Integer.valueOf((int) (slam * 100.0F)));
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();

        EntityLivingBase target = this.getAttackTarget();
        if (target != null && (!target.isEntityAlive() || this.getDistanceSqToEntity(target) > 110.0D * 110.0D
                || (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage))) {
            this.setAttackTarget(null);
            target = null;
        }

        if (this.phase != 0) {
            this.moveForward = 0.0F;
            return;
        }

        if (target != null) {
            double dx = target.posX - this.posX, dz = target.posZ - this.posZ;
            double hd = Math.sqrt(dx * dx + dz * dz);
            float want = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            this.rotationYaw = approachYaw(this.rotationYaw, want, 4.0F);
            this.getLookHelper().setLookPositionWithEntity(target, 10.0F, 25.0F);
            this.moveForward = hd > 55.0D ? 1.0F : (hd > 22.0D ? 0.8F : 0.0F);

            float diff = Math.abs(MathHelper.wrapAngleTo180_float(want - this.rotationYaw));
            if (hd < 30.0D && diff < 45.0F && this.biteTicks == 0 && this.biteCooldown == 0) {
                this.biteTicks = BITE_TIME;
                this.biteCooldown = 45;
                this.worldObj.setEntityState(this, EV_BITE);
                this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 9.0F, 0.3F);
            }
            // berdiri lalu menghantam kalau sasaran agak jauh
            if (this.standCooldown == 0 && hd > 18.0D && hd < 80.0D && this.onGround) {
                this.phase = 1;
                this.phaseTicks = 0;
                this.worldObj.setEntityState(this, EV_RISE);
                this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 14.0F, 0.25F);
            }
        } else if (this.wanderTicks > 0) {
            this.wanderTicks--;
            this.rotationYaw = approachYaw(this.rotationYaw, this.wanderYaw, 1.6F);
            this.moveForward = 0.5F;
        } else {
            this.moveForward = 0.0F;
            if (this.rand.nextInt(260) == 0) {
                this.wanderTicks = 80 + this.rand.nextInt(140);
                this.wanderYaw = this.rand.nextFloat() * 360.0F;
            }
        }
    }

    private static float approachYaw(float cur, float target, float max) {
        float d = MathHelper.wrapAngleTo180_float(target - cur);
        if (d > max) d = max;
        if (d < -max) d = -max;
        return cur + d;
    }

    // ------------------------------------------------------------------ gerak

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.worldObj.isRemote) {
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
            float f = Math.min(1.0F, MathHelper.sqrt_double(dx * dx + dz * dz) * 5.0F);
            this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
            return;
        }

        double speed = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
        if (this.phase != 0 || this.getHealth() <= 0.0F) forward = 0.0F;
        if (forward > 1.0F) forward = 1.0F;

        float yaw = this.rotationYaw * (float) Math.PI / 180.0F;
        double tx = -MathHelper.sin(yaw) * forward * speed;
        double tz = MathHelper.cos(yaw) * forward * speed;
        this.motionX += (tx - this.motionX) * 0.2D;
        this.motionZ += (tz - this.motionZ) * 0.2D;

        double ground = findGroundY(this.posX + this.motionX, this.posZ + this.motionZ);
        if (Double.isNaN(ground)) {
            this.motionX = this.motionZ = this.motionY = 0.0D;
        } else if (this.posY > ground + 0.05D) {
            this.motionY = Math.max(this.motionY - 0.1D, -3.0D);
            if (this.posY + this.motionY <= ground) {
                this.motionY = ground - this.posY;
                this.onGround = true;
            } else {
                this.onGround = false;
            }
        } else {
            this.motionY = Math.min(ground - this.posY, 1.0D);
            this.onGround = true;
        }
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        if (this.onGround) this.motionY = 0.0D;

        double moved = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.crushAccum += moved;
        this.dragAccum += moved;
        if (this.dragAccum >= 7.0D) {
            this.dragAccum = 0.0D;
            this.worldObj.setEntityState(this, EV_DRAG);
            this.worldObj.playSoundAtEntity(this, "mob.irongolem.walk", 7.0F, 0.25F);
        }
        if (this.crushAccum >= 4.0D) {
            this.crushAccum = 0.0D;
            crushAhead();
        }
    }

    public double findGroundY(double x, double z) {
        int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
        if (!this.worldObj.blockExists(ix, 64, iz)) return Double.NaN;
        int top = this.worldObj.getHeightValue(ix, iz);
        int min = Math.max(1, top - 48);
        for (int y = top; y >= min; y--) {
            Material m = this.worldObj.getBlock(ix, y, iz).getMaterial();
            if (m.blocksMovement() && m != Material.leaves && m != Material.wood && m != Material.plants
                    && m != Material.vine && m != Material.cactus && m != Material.gourd && m != Material.snow
                    && m != Material.glass && m != Material.cloth) {
                return y + 1.0D;
            }
        }
        return min;
    }

    /** Badan sebesar ini meratakan apa pun yang dirangkaki. Hanya pita di depan, dijatah. */
    private void crushAhead() {
        if (!TitanConfig.trampleBlocks || !this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) return;
        double yaw = Math.toRadians(this.renderYawOffset);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        int ops = 0;
        for (double fwd = 50.0D; fwd <= 96.0D && ops < 1100; fwd += 1.0D) {
            for (double side = -16.0D; side <= 16.0D && ops < 1100; side += 1.0D) {
                int x = MathHelper.floor_double(this.posX + rx * side + fx * fwd);
                int z = MathHelper.floor_double(this.posZ + rz * side + fz * fwd);
                if (!this.worldObj.blockExists(x, 64, z)) continue;
                int top = Math.min(255, this.worldObj.getHeightValue(x, z));
                int bottom = Math.max(1, MathHelper.floor_double(this.posY));
                for (int y = top; y >= bottom && ops < 1100; y--) {
                    Block b = this.worldObj.getBlock(x, y, z);
                    if (isCrushable(b, x, y, z)) {
                        this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
                        ops++;
                    }
                }
            }
        }
    }

    private boolean isCrushable(Block b, int x, int y, int z) {
        Material m = b.getMaterial();
        if (m == Material.air || b == Blocks.bedrock) return false;
        if (m == Material.leaves || m == Material.plants || m == Material.vine || m == Material.glass
                || m == Material.snow || m == Material.cactus || m == Material.gourd || m == Material.web
                || m == Material.cloth || m == Material.craftedSnow) {
            return true;
        }
        float h = b.getBlockHardness(this.worldObj, x, y, z);
        return h >= 0.0F && h <= 3.0F;
    }

    // ------------------------------------------------------------------ serangan

    private void doBite() {
        double[] mouth = getMouthPos();
        this.worldObj.playSoundEffect(mouth[0], mouth[1], mouth[2], "mob.irongolem.throw", 10.0F, 0.3F);
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        DamageSource src = DamageSource.causeMobDamage(this);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, AxisAlignedBB.getBoundingBox(
                mouth[0] - 11.0D, mouth[1] - 11.0D, mouth[2] - 11.0D,
                mouth[0] + 11.0D, mouth[1] + 11.0D, mouth[2] + 11.0D));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o instanceof EntityTitanRodReis) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            t.attackEntityFrom(src, dmg);
            double dx = t.posX - this.posX, dz = t.posZ - this.posZ;
            double d = Math.max(0.2D, Math.sqrt(dx * dx + dz * dz));
            t.motionX += dx / d * 1.8D;
            t.motionY += 0.8D;
            t.motionZ += dz / d * 1.8D;
            t.velocityChanged = true;
        }
    }

    /** Hantaman badan 120 meter ke tanah. */
    private void doSlam() {
        double yaw = Math.toRadians(this.renderYawOffset);
        double cx = this.posX - Math.sin(yaw) * 26.0D;
        double cz = this.posZ + Math.cos(yaw) * 26.0D;
        double r = TitanConfig.rodReisSlamRadius;
        this.worldObj.setEntityState(this, EV_SLAM);
        this.worldObj.playSoundEffect(cx, this.posY, cz, "random.explode", 18.0F, 0.22F);
        this.worldObj.playSoundEffect(cx, this.posY, cz, "mob.irongolem.walk", 12.0F, 0.2F);

        DamageSource src = DamageSource.causeMobDamage(this);
        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() * 1.8F;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, AxisAlignedBB.getBoundingBox(
                cx - r, this.posY - 6.0D, cz - r, cx + r, this.posY + 18.0D, cz + r));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o instanceof EntityTitanRodReis) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            double dx = t.posX - cx, dz = t.posZ - cz;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r) continue;
            float f = (float) (1.0D - d / r);
            t.attackEntityFrom(src, 4.0F + dmg * f);
            if (d < 0.2D) d = 0.2D;
            t.motionX += dx / d * 2.6D * f;
            t.motionY += 0.7D + 1.0D * f;
            t.motionZ += dz / d * 2.6D * f;
            t.velocityChanged = true;
        }

        if (TitanConfig.trampleBlocks && this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) {
            int bx = MathHelper.floor_double(cx), bz = MathHelper.floor_double(cz);
            int by = MathHelper.floor_double(this.posY);
            int ir = (int) r, ops = 0;
            for (int dx = -ir; dx <= ir && ops < 2500; dx++) {
                for (int dz = -ir; dz <= ir && ops < 2500; dz++) {
                    if (dx * dx + dz * dz > ir * ir) continue;
                    int x = bx + dx, z = bz + dz;
                    if (!this.worldObj.blockExists(x, 64, z)) continue;
                    int top = Math.min(255, this.worldObj.getHeightValue(x, z));
                    for (int y = top; y >= Math.max(1, by - 2) && ops < 2500; y--) {
                        Block b = this.worldObj.getBlock(x, y, z);
                        if (isCrushable(b, x, y, z)) {
                            this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
                            ops++;
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (this.isEntityInvulnerable()) return false;
        if (src == DamageSource.inWall || src == DamageSource.fall || src == DamageSource.drown
                || src == DamageSource.cactus || src.isFireDamage()) {
            return false;
        }
        Entity attacker = src.getEntity();
        if (attacker == this) return false;

        if (src != DamageSource.outOfWorld) {
            Entity direct = src.getSourceOfDamage();
            boolean nape = false;
            if (direct != null) {
                AxisAlignedBB n = getPartBoxes()[PART_NAPE];
                double reach = direct instanceof EntityPlayer ? 6.5D : 2.5D;
                nape = distToBox(n, direct.posX, direct.boundingBox.minY + direct.height * 0.85D, direct.posZ) <= reach;
            }
            if (nape) {
                boolean odm = false;
                if (direct instanceof EntityPlayer) {
                    ItemStack held = ((EntityPlayer) direct).getCurrentEquippedItem();
                    odm = held != null && held.getItem() instanceof ItemODMAntiTitanBlade;
                }
                float mult = odm ? 8.0F : (direct instanceof EntityPlayer ? 5.0F : 3.0F);
                amount *= mult;
                if (!this.worldObj.isRemote && attacker instanceof EntityPlayer) {
                    ((EntityPlayer) attacker).addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD
                            + "[TENGKUK KRITIS] " + EnumChatFormatting.RED + "Damage x" + (int) mult));
                }
            } else {
                amount *= src.isExplosion() ? 0.3F : 0.5F;
            }
        }
        return super.attackEntityFrom(src, amount);
    }

    // ------------------------------------------------------------------ mati

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        this.entityDropItem(new ItemStack(Items.bone, 12 + this.rand.nextInt(12 + looting * 4)), 1.0F);
        if (hitByPlayer && this.rand.nextInt(3) <= looting) {
            this.entityDropItem(new ItemStack(TitanKolosalMod.itemTitanSerum), 1.0F);
        }
    }

    @Override
    protected void onDeathUpdate() {
        this.deathTime++;
        if (!this.worldObj.isRemote) {
            if (this.deathTime == 2) setTitanFlag(FLAG_STEAM, true);
            if (this.deathTime == FALL_TIME) {
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.explode", 10.0F, 0.3F);
            }
        }
        if (this.deathTime >= DEATH_TIME) {
            if (!this.worldObj.isRemote && this.recentlyHit > 0
                    && this.worldObj.getGameRules().getGameRuleBooleanValue("doMobLoot")) {
                int xp = this.getExperiencePoints(this.attackingPlayer);
                while (xp > 0) {
                    int j = EntityXPOrb.getXPSplit(xp);
                    xp -= j;
                    this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.posX, this.posY + 1.0D, this.posZ, j));
                }
            }
            this.setDead();
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id >= EV_BITE && id <= EV_RISE) {
            TitanKolosalMod.proxy.onRodReisEvent(this, id);
        } else {
            super.handleHealthUpdate(id);
        }
    }

    // ------------------------------------------------------------------ suara & NBT

    @Override
    protected String getLivingSound() {
        return "mob.enderdragon.growl";
    }

    @Override
    protected String getHurtSound() {
        return "mob.irongolem.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.wither.death";
    }

    @Override
    protected float getSoundVolume() {
        return 7.0F;
    }

    @Override
    protected float getSoundPitch() {
        return 0.3F + this.rand.nextFloat() * 0.1F;
    }

    @Override
    public int getTalkInterval() {
        return 420;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("StandCd", this.standCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.standCooldown = tag.getInteger("StandCd");
        this.phase = 0;
        this.phaseTicks = 0;
    }
}
