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
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Titan Kolosal 60 meter.
 *
 * Catatan performa (kenapa ringan):
 * - noClip + "menapak" ke permukaan tanah memakai heightmap: tidak ada cek tabrakan ribuan blok.
 * - Tanpa pathfinding vanilla (PathFinder untuk entity 60 blok sangat berat). AI kustom: putar & jalan lurus.
 * - Cek air/lava dan dorong-dorongan entity dimatikan.
 * - Efek visual dikirim sebagai event 1 byte, partikel dihitung di client.
 */
public class EntityTitanKolosal extends EntityCreature implements IBossDisplayData, ITitanBody {

    public static final float TITAN_HEIGHT = 60.0F;
    /** Ukuran 1 unit model dalam blok (model setinggi 62 unit = 60 blok). */
    public static final double K = 60.0D / 62.0D;

    public static final int BLAST_TICK = 3;
    public static final int TRANSFORM_TIME = 40;
    public static final int SWING_TIME = 24;
    public static final int SWING_HIT = 13;
    public static final int DEATH_TIME = 100;
    public static final int FALL_TIME = 40;
    public static final double STRIDE = 9.0D;

    public static final byte EV_BLAST = 40;
    public static final byte EV_SWING = 41;
    public static final byte EV_STOMP_R = 42;
    public static final byte EV_STOMP_L = 43;
    public static final byte EV_STEAM = 44;
    public static final byte EV_SWING_HIT = 45;

    public static final int PART_NAPE = 6;

    private static final int DW_FLAGS = 16;
    private static final int DW_GROWTH = 17;
    private static final int FLAG_STEAM = 1;
    private static final int FLAG_SHIFTER = 2;

    private int transformTicks = 0;
    private int swingTicks = 0;
    private int attackCooldown = 0;
    private int steamTicks = 0;
    private int steamCooldown = 200;
    private double strideAccum = 0.0D;
    private boolean leftFoot = false;
    private int wanderTicks = 0;
    private float wanderYaw = 0.0F;
    private EntityPlayer pendingRider;
    private EntityPlayer lastRider;

    /** Client-only animasi ayunan. */
    public int clientSwingTicks = 0;

    public EntityTitanKolosal(World world) {
        super(world);
        this.setSize(10.0F, TITAN_HEIGHT);
        this.noClip = true;
        this.isImmuneToFire = true;
        this.experienceValue = 500;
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
        this.dataWatcher.addObject(DW_GROWTH, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(TitanConfig.titanHealth);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(TitanConfig.walkSpeed);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(TitanConfig.titanAttackDamage);
        this.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64.0D);
    }

    // ------------------------------------------------------------------ state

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

    public boolean isShifter() {
        return getTitanFlag(FLAG_SHIFTER);
    }

    public void setShifter(boolean shifter) {
        setTitanFlag(FLAG_SHIFTER, shifter);
        if (shifter) {
            this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(TitanConfig.shifterHealth);
            this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(TitanConfig.shifterSpeed);
            this.setHealth(TitanConfig.shifterHealth);
        }
    }

    public void setPendingRider(EntityPlayer p) {
        this.pendingRider = p;
    }

    public int getGrowthTicks() {
        return this.dataWatcher.getWatchableObjectInt(DW_GROWTH);
    }

    public boolean isTransforming() {
        return getGrowthTicks() < TRANSFORM_TIME;
    }

    /** Skala tubuh 0..1 saat transformasi (titan "tumbuh" keluar dari ledakan). */
    public float getGrowth(float partialTicks) {
        int g = getGrowthTicks();
        if (g >= TRANSFORM_TIME) return 1.0F;
        float t = (g + partialTicks - BLAST_TICK) / (float) (TRANSFORM_TIME - BLAST_TICK - 6);
        if (t <= 0.0F) return 0.04F;
        if (t >= 1.0F) return 1.0F;
        float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        return 0.04F + 0.96F * e;
    }

    public EntityPlayer getRiderPlayer() {
        return this.riddenByEntity instanceof EntityPlayer ? (EntityPlayer) this.riddenByEntity : null;
    }

    /** Progres ayunan tangan 0..1 (client), -1 jika tidak mengayun. */
    @SideOnly(Side.CLIENT)
    public float getSwingProgress(float pt) {
        if (this.clientSwingTicks <= 0) return -1.0F;
        float t = (SWING_TIME - this.clientSwingTicks + pt) / (float) SWING_TIME;
        return Math.min(1.0F, Math.max(0.0F, t));
    }

    // ------------------------------------------------------------------ hitbox per bagian tubuh

    // {pusatX, setengahX, atasY, bawahY, pusatZ, setengahZ} dalam unit model (y ke bawah, kaki di y=24)
    private static final double[][] PARTS = new double[][] {
            { -4.0D, 3.2D, -1.0D, 24.0D, 0.0D, 3.2D },     // kaki kanan
            { 4.0D, 3.2D, -1.0D, 24.0D, 0.0D, 3.2D },      // kaki kiri
            { 0.0D, 9.0D, -26.0D, 1.0D, 0.0D, 4.6D },      // badan
            { -12.0D, 3.6D, -27.0D, 11.0D, 0.0D, 3.6D },   // lengan kanan
            { 12.0D, 3.6D, -27.0D, 11.0D, 0.0D, 3.6D },    // lengan kiri
            { 0.0D, 4.6D, -38.0D, -27.5D, -1.5D, 4.6D },   // kepala
            { 0.0D, 3.4D, -30.5D, -23.5D, 4.2D, 2.6D },    // TENGKUK (nape)
    };

    /** Kotak tabrakan tiap bagian tubuh di koordinat dunia (dipakai client raytrace & validasi server). */
    @Override
    public AxisAlignedBB[] getPartBoxes() {
        AxisAlignedBB[] out = new AxisAlignedBB[PARTS.length];
        double g = getGrowth(1.0F) * K;
        double yaw = Math.toRadians(this.renderYawOffset);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double ac = Math.abs(cos), as = Math.abs(sin);
        for (int i = 0; i < PARTS.length; i++) {
            double[] p = PARTS[i];
            double lx = p[0] * g;
            double fwd = -p[4] * g;
            double cx = this.posX + cos * lx - sin * fwd;
            double cz = this.posZ + sin * lx + cos * fwd;
            double hx = p[1] * g, hz = p[5] * g;
            double ex = ac * hx + as * hz;
            double ez = as * hx + ac * hz;
            double y0 = this.posY + (24.0D - p[3]) * g;
            double y1 = this.posY + (24.0D - p[2]) * g;
            out[i] = AxisAlignedBB.getBoundingBox(cx - ex, y0, cz - ez, cx + ex, y1, cz + ez);
        }
        return out;
    }

    public static double distToBox(AxisAlignedBB b, double x, double y, double z) {
        double dx = Math.max(Math.max(b.minX - x, 0.0D), x - b.maxX);
        double dy = Math.max(Math.max(b.minY - y, 0.0D), y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - z, 0.0D), z - b.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double eyeY(Entity e) {
        return e.boundingBox.minY + e.height * 0.85D;
    }

    public boolean isNapeHit(Entity src) {
        AxisAlignedBB nape = getPartBoxes()[PART_NAPE];
        double reach = src instanceof EntityPlayer ? 6.5D : 2.5D;
        return distToBox(nape, src.posX, eyeY(src), src.posZ) <= reach;
    }

    /** Validasi server untuk serangan pemain lewat raytrace kustom. */
    @Override
    public boolean canPlayerReach(EntityPlayer p) {
        double reach = 7.5D;
        ItemStack held = p.getCurrentEquippedItem();
        if (held != null && held.getItem() instanceof ItemODMAntiTitanBlade) reach += 2.5D;
        double ey = eyeY(p);
        for (AxisAlignedBB b : getPartBoxes()) {
            if (distToBox(b, p.posX, ey, p.posZ) <= reach) return true;
        }
        return false;
    }

    /** Posisi telapak kaki di dunia (untuk injakan & debu). */
    public double[] getFootPos(boolean left) {
        double yaw = Math.toRadians(this.renderYawOffset);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double side = (left ? 4.0D : -4.0D) * K;
        double fwd = 2.0D;
        return new double[] { this.posX + rx * side + fx * fwd, this.posY, this.posZ + rz * side + fz * fwd };
    }

    // ------------------------------------------------------------------ performa: matikan fisika berat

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
    public float getEyeHeight() {
        return 55.0F * getGrowth(1.0F);
    }

    @Override
    public int getTotalArmorValue() {
        return 4;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote) {
            if (this.clientSwingTicks > 0) this.clientSwingTicks--;
            TitanKolosalMod.proxy.titanClientTick(this);
            return;
        }
        serverTick();
    }

    private void serverTick() {
        // --- transformasi
        if (this.transformTicks < TRANSFORM_TIME) {
            this.transformTicks++;
            this.dataWatcher.updateObject(DW_GROWTH, Integer.valueOf(this.transformTicks));
            if (this.transformTicks == BLAST_TICK) doTransformBlast();
            if (this.transformTicks == BLAST_TICK + 2) mountPendingRider();
            if (this.transformTicks == TRANSFORM_TIME - 6) {
                this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 12.0F, 0.4F);
            }
        }

        // --- penunggang (mode pemain berubah jadi titan)
        EntityPlayer rider = getRiderPlayer();
        if (this.lastRider != null && rider != this.lastRider) onRiderLeft(this.lastRider);
        this.lastRider = rider;

        if (this.getHealth() <= 0.0F) return;

        if (isShifter() && rider == null && this.pendingRider == null && this.ticksExisted > 20) {
            // pemain keluar → titan menguap
            this.worldObj.playSoundAtEntity(this, "random.fizz", 8.0F, 0.4F);
            this.setHealth(0.0F);
            return;
        }

        if (this.ticksExisted % 20 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(isShifter() ? 6.0F : 3.0F); // regenerasi titan
        }

        // --- ayunan tangan
        if (this.swingTicks > 0) {
            this.swingTicks--;
            if (this.swingTicks == SWING_TIME - SWING_HIT) doSwingHit();
        }
        if (this.attackCooldown > 0) this.attackCooldown--;

        // --- uap panas
        if (this.steamTicks > 0) {
            this.steamTicks--;
            if (this.steamTicks % 10 == 0) applySteamWave();
            if (this.steamTicks == 0) {
                setTitanFlag(FLAG_STEAM, false);
                this.steamCooldown = isShifter() ? 160 : 320;
            }
        } else if (this.steamCooldown > 0) {
            this.steamCooldown--;
        } else if (!isShifter() && this.getAttackTarget() != null && this.getHealth() < this.getMaxHealth() * 0.85F) {
            startSteam();
        }
    }

    private void mountPendingRider() {
        EntityPlayer p = this.pendingRider;
        this.pendingRider = null;
        if (p == null || p.isDead || p.worldObj != this.worldObj || p.ridingEntity != null) return;
        p.mountEntity(this);
        p.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "[Titan Kolosal] " + EnumChatFormatting.YELLOW
                + "WASD: jalan | Klik kiri: pukul | Klik kanan: uap panas | Shift: keluar"));
    }

    private void onRiderLeft(EntityPlayer p) {
        if (p.isDead || p.worldObj != this.worldObj) return;
        double yaw = Math.toRadians(this.rotationYaw);
        double x = this.posX - Math.sin(yaw) * 7.0D;
        double z = this.posZ + Math.cos(yaw) * 7.0D;
        double gy = findGroundY(x, z);
        if (Double.isNaN(gy)) gy = this.posY;
        p.fallDistance = 0.0F;
        p.getEntityData().setLong("tkSafeFall", this.worldObj.getTotalWorldTime() + 100L);
        p.setPositionAndUpdate(x, gy + 0.2D, z);
    }

    @Override
    protected void updateAITasks() {
        if (isTransforming() || isShifter() || this.riddenByEntity != null) {
            this.moveForward = 0.0F;
            this.moveStrafing = 0.0F;
            return;
        }
        super.updateAITasks();

        EntityLivingBase target = this.getAttackTarget();
        if (target != null && target.ridingEntity instanceof EntityTitanKolosal && target.ridingEntity != this) {
            this.setAttackTarget((EntityLivingBase) target.ridingEntity);
            target = this.getAttackTarget();
        }
        if (target != null && (!target.isEntityAlive() || this.getDistanceSqToEntity(target) > 96.0D * 96.0D
                || (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage))) {
            this.setAttackTarget(null);
            target = null;
        }

        if (target != null) {
            double dx = target.posX - this.posX, dz = target.posZ - this.posZ;
            double hd = Math.sqrt(dx * dx + dz * dz);
            float want = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            this.rotationYaw = approachYaw(this.rotationYaw, want, 5.0F);
            this.getLookHelper().setLookPositionWithEntity(target, 10.0F, 30.0F);
            this.moveForward = hd > 9.0D ? 1.0F : 0.0F;
            if (hd < 17.0D && this.swingTicks == 0 && this.attackCooldown == 0 && target.posY < this.posY + 52.0D) {
                float diff = MathHelper.wrapAngleTo180_float(want - this.rotationYaw);
                if (Math.abs(diff) < 40.0F) {
                    startSwing();
                    this.attackCooldown = SWING_TIME + 26;
                }
            }
        } else if (this.wanderTicks > 0) {
            this.wanderTicks--;
            this.rotationYaw = approachYaw(this.rotationYaw, this.wanderYaw, 2.0F);
            this.moveForward = 0.6F;
        } else {
            this.moveForward = 0.0F;
            if (this.rand.nextInt(240) == 0) {
                this.wanderTicks = 60 + this.rand.nextInt(120);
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

    // ------------------------------------------------------------------ gerak (ringan)

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.worldObj.isRemote) {
            updateLimbSwing();
            return;
        }
        EntityPlayer rider = getRiderPlayer();
        double speed;
        if (rider != null) {
            this.rotationYaw = approachYaw(this.rotationYaw, rider.rotationYaw, 10.0F);
            this.rotationYawHead = this.rotationYaw;
            this.renderYawOffset = this.rotationYaw;
            this.rotationPitch = 0.0F;
            strafe = rider.moveStrafing * 0.4F;
            forward = rider.moveForward;
            if (forward < 0.0F) forward *= 0.5F;
            speed = TitanConfig.shifterSpeed;
        } else {
            speed = this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
        }
        if (isTransforming() || this.getHealth() <= 0.0F
                || (rider == null && this.swingTicks > SWING_TIME - SWING_HIT - 4)) {
            strafe = 0.0F;
            forward = 0.0F;
        }

        float len = MathHelper.sqrt_float(strafe * strafe + forward * forward);
        if (len > 1.0F) {
            strafe /= len;
            forward /= len;
        }
        float yaw = this.rotationYaw * (float) Math.PI / 180.0F;
        float sin = MathHelper.sin(yaw), cos = MathHelper.cos(yaw);
        double tx = (strafe * cos - forward * sin) * speed;
        double tz = (forward * cos + strafe * sin) * speed;
        this.motionX += (tx - this.motionX) * 0.2D;
        this.motionZ += (tz - this.motionZ) * 0.2D;

        double ground = findGroundY(this.posX + this.motionX, this.posZ + this.motionZ);
        if (Double.isNaN(ground)) {
            // chunk belum dimuat: diam di tempat
            this.motionX = 0.0D;
            this.motionZ = 0.0D;
            this.motionY = 0.0D;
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

        if (this.onGround) {
            this.strideAccum += Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
            if (this.strideAccum >= STRIDE) {
                this.strideAccum = 0.0D;
                doStomp(this.leftFoot);
                this.leftFoot = !this.leftFoot;
            }
        }
    }

    private void updateLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float f = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
        if (f > 1.0F) f = 1.0F;
        this.limbSwingAmount += (f - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    /**
     * Tinggi permukaan tanah. Murah: mulai dari heightmap lalu turun maksimal 48 blok,
     * melewati daun, kayu, tanaman, salju tipis, dan air (titan berjalan di dasar air).
     */
    public double findGroundY(double x, double z) {
        int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
        if (!this.worldObj.blockExists(ix, 64, iz)) return Double.NaN;
        int top = this.worldObj.getHeightValue(ix, iz);
        int min = Math.max(1, top - 48);
        for (int y = top; y >= min; y--) {
            Block b = this.worldObj.getBlock(ix, y, iz);
            Material m = b.getMaterial();
            if (m.blocksMovement() && m != Material.leaves && m != Material.wood && m != Material.plants
                    && m != Material.vine && m != Material.cactus && m != Material.gourd && m != Material.snow
                    && m != Material.glass && m != Material.cloth) {
                return y + 1.0D;
            }
        }
        return min;
    }

    // ------------------------------------------------------------------ serangan & efek

    private void doTransformBlast() {
        double cx = this.posX, cy = this.posY, cz = this.posZ;
        this.worldObj.setEntityState(this, EV_BLAST);
        this.worldObj.playSoundEffect(cx, cy, cz, "random.explode", 16.0F, 0.5F);
        this.worldObj.playSoundEffect(cx, cy, cz, "random.explode", 16.0F, 0.35F);

        float radius = TitanConfig.explosionRadius;
        DamageSource src = new EntityDamageSource("titanBlast", this).setExplosion();
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(cx - radius, cy - radius * 0.5D, cz - radius, cx + radius, cy + radius, cz + radius));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o instanceof EntityTitanKolosal) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t == this.pendingRider || t == this.riddenByEntity) continue;
            double dx = t.posX - cx, dy = t.posY - cy, dz = t.posZ - cz;
            double h = Math.sqrt(dx * dx + dz * dz);
            double d = Math.sqrt(h * h + dy * dy * 0.25D);
            if (d > radius) continue;
            float f = (float) (1.0D - d / radius);
            t.attackEntityFrom(src, 4.0F + TitanConfig.explosionDamage * f);
            if (f > 0.4F) t.setFire(4);
            if (h < 0.1D) h = 0.1D;
            t.motionX += dx / h * 2.2D * f;
            t.motionY += 0.5D + 0.9D * f;
            t.motionZ += dz / h * 2.2D * f;
            t.velocityChanged = true;
        }

        if (TitanConfig.craterRadius > 0 && this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) {
            makeCrater(MathHelper.floor_double(cx), MathHelper.floor_double(cy), MathHelper.floor_double(cz), TitanConfig.craterRadius);
        }
    }

    private void makeCrater(int bx, int by, int bz, int r) {
        double rv = Math.max(2.0D, r * 0.55D);
        int rvi = (int) Math.ceil(rv);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double hd = (dx * dx + dz * dz) / (double) (r * r);
                if (hd > 1.15D) continue;
                for (int dy = -rvi; dy <= rvi + 2; dy++) {
                    double v = dy < 0 ? (dy * dy) / (rv * rv) : 0.0D;
                    if (hd + v > 1.0D + this.rand.nextDouble() * 0.15D) continue;
                    int x = bx + dx, y = by + dy, z = bz + dz;
                    if (y <= 1 || y >= 255) continue;
                    Block b = this.worldObj.getBlock(x, y, z);
                    if (b.getMaterial() == Material.air || b.getMaterial().isLiquid()) continue;
                    float hard = b.getBlockHardness(this.worldObj, x, y, z);
                    if (hard < 0.0F || hard >= 50.0F) continue;
                    this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
                }
            }
        }
        // bibir kawah gosong
        int rr = r + 3;
        for (int dx = -rr; dx <= rr; dx++) {
            for (int dz = -rr; dz <= rr; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d < r - 1 || d > rr || this.rand.nextInt(3) == 0) continue;
                int x = bx + dx, z = bz + dz;
                int y = this.worldObj.getTopSolidOrLiquidBlock(x, z) - 1;
                if (y <= 1) continue;
                Block b = this.worldObj.getBlock(x, y, z);
                if (b == Blocks.grass || b == Blocks.dirt || b == Blocks.mycelium) {
                    this.worldObj.setBlock(x, y, z, Blocks.dirt, 1, 2);
                } else if (b == Blocks.sand) {
                    this.worldObj.setBlock(x, y, z, Blocks.gravel, 0, 2);
                }
            }
        }
    }

    private void startSwing() {
        this.swingTicks = SWING_TIME;
        this.worldObj.setEntityState(this, EV_SWING);
        if (this.rand.nextInt(3) == 0) this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 6.0F, 0.45F);
    }

    private void doSwingHit() {
        double yaw = Math.toRadians(this.renderYawOffset);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double reach = 11.0D;
        double hx = this.posX + fx * reach, hz = this.posZ + fz * reach;
        double hy;
        EntityPlayer rider = getRiderPlayer();
        EntityLivingBase target = this.getAttackTarget();
        if (rider != null) {
            hy = this.posY + 30.0D - (rider.rotationPitch / 90.0D) * 28.0D;
        } else if (target != null) {
            hy = Math.max(this.posY, Math.min(this.posY + 45.0D, target.posY));
        } else {
            hy = this.posY + 15.0D;
        }
        this.worldObj.setEntityState(this, EV_SWING_HIT);
        this.worldObj.playSoundEffect(hx, hy, hz, "mob.irongolem.throw", 10.0F, 0.35F);
        this.worldObj.playSoundEffect(hx, hy, hz, "random.explode", 3.0F, 0.6F);

        float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        if (isShifter()) dmg *= 1.3F;
        DamageSource src = DamageSource.causeMobDamage(this);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(hx - 8.0D, hy - 9.0D, hz - 8.0D, hx + 8.0D, hy + 9.0D, hz + 8.0D));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o == this.riddenByEntity) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t.ridingEntity instanceof EntityTitanKolosal) continue;
            t.attackEntityFrom(src, dmg);
            if (!(t instanceof EntityTitanKolosal)) {
                t.motionX += fx * 2.4D;
                t.motionY += 0.9D;
                t.motionZ += fz * 2.4D;
                t.velocityChanged = true;
            }
        }
    }

    private void startSteam() {
        this.steamTicks = 80;
        setTitanFlag(FLAG_STEAM, true);
        this.worldObj.setEntityState(this, EV_STEAM);
        this.worldObj.playSoundAtEntity(this, "random.fizz", 10.0F, 0.35F);
        this.worldObj.playSoundAtEntity(this, "mob.enderdragon.growl", 8.0F, 0.5F);
    }

    private void applySteamWave() {
        this.worldObj.playSoundAtEntity(this, "random.fizz", 6.0F, 0.4F + this.rand.nextFloat() * 0.1F);
        double r = 24.0D;
        DamageSource src = new EntityDamageSource("titanSteam", this);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(this.posX - r, this.posY - 4.0D, this.posZ - r, this.posX + r, this.posY + 64.0D, this.posZ + r));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o == this.riddenByEntity || o instanceof EntityTitanKolosal) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t.ridingEntity instanceof EntityTitanKolosal) continue;
            double dx = t.posX - this.posX, dz = t.posZ - this.posZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r) continue;
            if (d < 0.1D) d = 0.1D;
            t.attackEntityFrom(src, 4.0F);
            t.setFire(3);
            t.motionX += dx / d * 1.3D;
            t.motionY += 0.45D;
            t.motionZ += dz / d * 1.3D;
            t.velocityChanged = true;
        }
    }

    private void doStomp(boolean left) {
        double[] f = getFootPos(left);
        this.worldObj.setEntityState(this, left ? EV_STOMP_L : EV_STOMP_R);
        this.worldObj.playSoundEffect(f[0], f[1], f[2], "mob.irongolem.walk", 8.0F, 0.3F);
        this.worldObj.playSoundEffect(f[0], f[1], f[2], "random.explode", 1.2F, 0.3F);

        DamageSource src = DamageSource.causeMobDamage(this);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(f[0] - 4.5D, f[1] - 1.0D, f[2] - 4.5D, f[0] + 4.5D, f[1] + 5.0D, f[2] + 4.5D));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase) || o == this.riddenByEntity || o instanceof EntityTitanKolosal) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            t.attackEntityFrom(src, 12.0F);
            t.motionY += 0.6D;
            t.velocityChanged = true;
        }

        if (TitanConfig.trampleBlocks && this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing")) {
            int fx = MathHelper.floor_double(f[0]), fy = MathHelper.floor_double(f[1]), fz = MathHelper.floor_double(f[2]);
            int broken = 0;
            for (int x = fx - 3; x <= fx + 3; x++) {
                for (int z = fz - 3; z <= fz + 3; z++) {
                    for (int y = fy; y <= fy + 9 && broken < 150; y++) {
                        Block b = this.worldObj.getBlock(x, y, z);
                        if (isTrampleable(b, x, y, z)) {
                            this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
                            broken++;
                        }
                    }
                }
            }
        }
    }

    private boolean isTrampleable(Block b, int x, int y, int z) {
        Material m = b.getMaterial();
        if (m == Material.air) return false;
        if (m == Material.leaves || m == Material.plants || m == Material.vine || m == Material.glass
                || m == Material.snow || m == Material.cactus || m == Material.gourd || m == Material.web
                || m == Material.cloth || m == Material.craftedSnow) {
            return true;
        }
        if (m == Material.wood) {
            float h = b.getBlockHardness(this.worldObj, x, y, z);
            return h >= 0.0F && h <= 2.5F;
        }
        return false;
    }

    /** Aksi dari pemain yang menjadi titan (dikirim lewat packet). */
    public void handleRiderAction(EntityPlayer p, int action) {
        if (this.riddenByEntity != p || isTransforming() || this.getHealth() <= 0.0F) return;
        if (action == 1) {
            if (this.swingTicks == 0 && this.attackCooldown == 0) {
                startSwing();
                this.attackCooldown = SWING_TIME + 2;
            }
        } else if (action == 2) {
            if (this.steamTicks == 0 && this.steamCooldown == 0) startSteam();
        }
    }

    // ------------------------------------------------------------------ damage

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (this.isEntityInvulnerable() || isTransforming()) return false;
        if (src == DamageSource.inWall || src == DamageSource.fall || src == DamageSource.drown
                || src == DamageSource.cactus || src.isFireDamage()) {
            return false;
        }
        Entity attacker = src.getEntity();
        if (attacker == this || (attacker != null && attacker == this.riddenByEntity)) return false;

        if (src != DamageSource.outOfWorld && !(attacker instanceof EntityTitanKolosal)) {
            Entity direct = src.getSourceOfDamage();
            if (direct != null && isNapeHit(direct)) {
                boolean odm = false;
                if (direct instanceof EntityPlayer) {
                    ItemStack held = ((EntityPlayer) direct).getCurrentEquippedItem();
                    odm = held != null && held.getItem() instanceof ItemODMAntiTitanBlade;
                }
                float mult = odm ? 8.0F : (direct instanceof EntityPlayer ? 5.0F : 3.0F);
                amount *= mult;
                if (!this.worldObj.isRemote) {
                    AxisAlignedBB n = getPartBoxes()[PART_NAPE];
                    this.worldObj.playSoundEffect((n.minX + n.maxX) / 2, (n.minY + n.maxY) / 2, (n.minZ + n.maxZ) / 2,
                            "mob.irongolem.hit", 6.0F, 0.5F);
                    if (attacker instanceof EntityPlayer) {
                        ((EntityPlayer) attacker).addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD
                                + "[TENGKUK KRITIS] " + EnumChatFormatting.RED + "Damage x" + (int) mult));
                    }
                }
            } else {
                amount *= src.isExplosion() ? 0.25F : 0.45F;
                if (isSteaming()) amount *= 0.6F;
            }
        }
        return super.attackEntityFrom(src, amount);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        if (isShifter()) return;
        this.entityDropItem(new ItemStack(Items.bone, 8 + this.rand.nextInt(8 + looting * 4)), 1.0F);
        if (hitByPlayer && this.rand.nextInt(4) <= looting) {
            this.entityDropItem(new ItemStack(TitanKolosalMod.itemTitanSerum), 1.0F);
        }
    }

    @Override
    protected void onDeathUpdate() {
        this.deathTime++;
        if (!this.worldObj.isRemote) {
            if (this.deathTime == 1 && this.riddenByEntity != null) this.riddenByEntity.mountEntity(null);
            if (this.deathTime == 2) setTitanFlag(FLAG_STEAM, true);
            if (this.deathTime == FALL_TIME) {
                this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.explode", 10.0F, 0.4F);
            }
        }
        if (this.deathTime >= DEATH_TIME) {
            if (!this.worldObj.isRemote && !isShifter() && this.recentlyHit > 0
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
    public void updateRiderPosition() {
        if (this.riddenByEntity == null) return;
        double yaw = Math.toRadians(this.rotationYaw);
        double g = getGrowth(1.0F);
        double fwd = 5.0D * g, up = 55.0D * g;
        this.riddenByEntity.setPosition(this.posX - Math.sin(yaw) * fwd,
                this.posY + up + this.riddenByEntity.getYOffset(), this.posZ + Math.cos(yaw) * fwd);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id >= EV_BLAST && id <= EV_SWING_HIT) {
            if (id == EV_SWING) this.clientSwingTicks = SWING_TIME;
            TitanKolosalMod.proxy.onTitanEvent(this, id);
        } else {
            super.handleHealthUpdate(id);
        }
    }

    // ------------------------------------------------------------------ suara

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
        return 6.0F;
    }

    @Override
    protected float getSoundPitch() {
        return 0.4F + this.rand.nextFloat() * 0.1F;
    }

    @Override
    public int getTalkInterval() {
        return 500;
    }

    // ------------------------------------------------------------------ NBT

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Shifter", isShifter());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setTitanFlag(FLAG_SHIFTER, tag.getBoolean("Shifter"));
        // titan yang dimuat dari save tidak meledak lagi
        this.transformTicks = TRANSFORM_TIME;
        this.dataWatcher.updateObject(DW_GROWTH, Integer.valueOf(TRANSFORM_TIME));
    }
}
