package com.nuklir.entity;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Otak ledakan nuklir. Semua tahap dijalankan satu entity ini.
 *
 * Kenapa ringan: kerusakan tidak dihitung sebagai bola (radius 70 = 4,2 juta blok),
 * tapi sebagai sapuan per KOLOM. Tiap kolom (x,z) diproses tepat sekali saat gelombang
 * melewatinya, jadi total kerja = jumlah kolom (sekitar 15.400 untuk radius 70),
 * tersebar ke ratusan tick, dengan batas blok per tick supaya server tidak pernah berhenti.
 */
public class EntityNukeBlast extends Entity {

    private static final int DW_AGE = 20;      // umur (tick) untuk animasi client
    private static final int DW_WAVE = 21;     // radius gelombang api x4
    private static final int DW_EMP = 22;      // radius gelombang kejut x4
    private static final int DW_RADIUS = 23;   // radius kehancuran penuh

    /** Lama bola api mekar penuh sebelum mulai naik jadi awan jamur. */
    public static final int FIREBALL_HOLD = 30;

    private int destroyR, fireballR, craterR, craterD;
    private double waveSpeed, fireballSpeed, empSpeed, empMaxR;
    private double waveH, empH;
    private float maxDamage;

    private long[] columns;
    private int colCount, colIndex;
    private long[] empChunks;
    private int empChunkCount, empChunkIndex;
    private final Set<Integer> hitEntities = new HashSet<Integer>();

    private boolean started, carveDone, empDone, thermalDone;
    private int falloutTicks;

    public EntityNukeBlast(World world) {
        super(world);
        this.noClip = true;
        this.preventEntitySpawning = false;
        this.ignoreFrustumCheck = true;
        this.setSize(1.0F, 1.0F);
        applyConfig(NuklirConfig.destroyRadius);
    }

    public EntityNukeBlast(World world, double x, double y, double z, int radius) {
        this(world);
        applyConfig(radius);
        this.setPosition(x, y, z);
    }

    private void applyConfig(int radius) {
        this.destroyR = Math.max(8, Math.min(192, radius));
        this.fireballR = Math.max(2, Math.min(this.destroyR, NuklirConfig.fireballRadius));
        this.craterR = Math.min(this.destroyR, NuklirConfig.craterRadius);
        this.craterD = NuklirConfig.craterDepth;
        this.waveSpeed = NuklirConfig.waveBlocksPerTick();
        this.fireballSpeed = NuklirConfig.fireballSpeed;
        this.empSpeed = this.waveSpeed * NuklirConfig.empSpeedMultiplier;
        this.empMaxR = this.destroyR * NuklirConfig.empRadiusMultiplier;
        this.maxDamage = NuklirConfig.blastDamage;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(DW_AGE, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_WAVE, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_EMP, Integer.valueOf(0));
        this.dataWatcher.addObject(DW_RADIUS, Integer.valueOf(NuklirConfig.destroyRadius));
    }

    // ------------------------------------------------------------------ dibaca client

    public int getAge() {
        return this.dataWatcher.getWatchableObjectInt(DW_AGE);
    }

    public float getWaveRadius() {
        return this.dataWatcher.getWatchableObjectInt(DW_WAVE) / 4.0F;
    }

    public float getEmpRadius() {
        return this.dataWatcher.getWatchableObjectInt(DW_EMP) / 4.0F;
    }

    public int getDestroyRadius() {
        return this.dataWatcher.getWatchableObjectInt(DW_RADIUS);
    }

    public int getFireballRadius() {
        return Math.max(2, Math.min(getDestroyRadius(), NuklirConfig.fireballRadius));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double dist) {
        return dist < 65536.0D * 16.0D;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBeAttackedWithItem() {
        return false;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void onUpdate() {
        this.motionX = this.motionY = this.motionZ = 0.0D;
        if (this.worldObj.isRemote) {
            NuklirMod.proxy.blastClientTick(this);
            return;
        }

        int age = this.ticksExisted;
        this.dataWatcher.updateObject(DW_AGE, Integer.valueOf(age));
        this.dataWatcher.updateObject(DW_RADIUS, Integer.valueOf(this.destroyR));

        if (!this.started) {
            this.started = true;
            detonate();
        }

        advanceEmp();
        advanceWave();

        if (this.carveDone && this.empDone) {
            this.falloutTicks++;
            if (this.falloutTicks % 20 == 0) applyFallout();
            if (this.falloutTicks > NuklirConfig.falloutSeconds * 20) this.setDead();
        } else if (age % 25 == 0) {
            rumble();
        }
    }

    // ------------------------------------------------------------------ 1. kilatan + radiasi panas

    private void detonate() {
        double x = this.posX, y = this.posY, z = this.posZ;
        this.worldObj.playSoundEffect(x, y, z, "random.explode", 64.0F, 0.22F);
        this.worldObj.playSoundEffect(x, y, z, "ambient.weather.thunder", 64.0F, 0.5F);
        this.worldObj.playSoundEffect(x, y, z, "random.explode", 48.0F, 0.4F);

        if (this.carveDone) return; // dimuat ulang dari save saat fase fallout

        // radiasi panas: semua yang terlihat langsung dari titik ledak terbakar
        double tr = this.destroyR * NuklirConfig.thermalMultiplier;
        Vec3 center = Vec3.createVectorHelper(x, y + 2.0D, z);
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(x - tr, y - tr, z - tr, x + tr, y + tr, z + tr));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase)) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            double d = t.getDistance(x, y, z);
            if (d > tr) continue;
            Vec3 to = Vec3.createVectorHelper(t.posX, t.posY + t.getEyeHeight(), t.posZ);
            if (this.worldObj.rayTraceBlocks(center, to) != null) continue; // terlindung
            float f = (float) (1.0D - d / tr);
            t.setFire(3 + (int) (25 * f));
            t.attackEntityFrom(NuklirMod.DMG_HEAT, 2.0F + this.maxDamage * 0.25F * f * f);
        }
        this.thermalDone = true;

        if (canBreak()) {
            buildColumnOrder();
            buildEmpChunkOrder();
        }
    }

    private boolean canBreak() {
        return NuklirConfig.destroyBlocks && this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing");
    }

    private void rumble() {
        double a = this.rand.nextDouble() * Math.PI * 2.0D;
        double r = Math.max(4.0D, this.waveH);
        this.worldObj.playSoundEffect(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r,
                "random.explode", 20.0F, 0.2F + this.rand.nextFloat() * 0.15F);
    }

    // ------------------------------------------------------------------ 2. gelombang kejut (EMP)

    /** Urutan chunk dari pusat ke luar, disortir sekali. */
    private void buildEmpChunkOrder() {
        if (!NuklirConfig.emp) {
            this.empDone = true;
            return;
        }
        int cr = (int) Math.ceil(this.empMaxR / 16.0D) + 1;
        int cx0 = MathHelper.floor_double(this.posX) >> 4;
        int cz0 = MathHelper.floor_double(this.posZ) >> 4;
        long[] tmp = new long[(2 * cr + 1) * (2 * cr + 1)];
        int n = 0;
        for (int dx = -cr; dx <= cr; dx++) {
            for (int dz = -cr; dz <= cr; dz++) {
                // jarak ke titik terdekat chunk dari pusat ledakan
                double px = Math.max(Math.abs(dx * 16.0D + 8.0D - (this.posX - (cx0 << 4))) - 8.0D, 0.0D);
                double pz = Math.max(Math.abs(dz * 16.0D + 8.0D - (this.posZ - (cz0 << 4))) - 8.0D, 0.0D);
                double d = Math.sqrt(px * px + pz * pz);
                if (d > this.empMaxR) continue;
                tmp[n++] = pack(d, dx, dz);
            }
        }
        Arrays.sort(tmp, 0, n);
        this.empChunks = tmp;
        this.empChunkCount = n;
        this.empChunkIndex = 0;
    }

    private void advanceEmp() {
        if (this.empDone) return;
        this.empH = Math.min(this.empMaxR, this.empH + this.empSpeed);
        this.dataWatcher.updateObject(DW_EMP, Integer.valueOf((int) (this.empH * 4.0F)));
        if (this.empChunks == null) {
            if (this.empH >= this.empMaxR) this.empDone = true;
            return;
        }

        int cx0 = MathHelper.floor_double(this.posX) >> 4;
        int cz0 = MathHelper.floor_double(this.posZ) >> 4;
        int budget = 8;
        while (this.empChunkIndex < this.empChunkCount && budget > 0) {
            long key = this.empChunks[this.empChunkIndex];
            if (unpackDist(key) > this.empH) break;
            this.empChunkIndex++;
            budget--;
            empChunk(cx0 + unpackX(key), cz0 + unpackZ(key));
        }
        if (this.empChunkIndex >= this.empChunkCount && this.empH >= this.empMaxR) this.empDone = true;
    }

    /** Hancurkan semua elektronik di satu chunk. Section kosong dilewati total. */
    private void empChunk(int cx, int cz) {
        if (!this.worldObj.getChunkProvider().chunkExists(cx, cz)) return;
        Chunk chunk = this.worldObj.getChunkFromChunkCoords(cx, cz);
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        int bx = cx << 4, bz = cz << 4;
        for (int s = 0; s < sections.length; s++) {
            if (sections[s] == null) continue;
            int y0 = s << 4;
            for (int y = y0; y < y0 + 16; y++) {
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        Block b = chunk.getBlock(lx, y, lz);
                        if (b == Blocks.air || !isElectronic(b)) continue;
                        this.worldObj.setBlock(bx + lx, y, bz + lz, Blocks.air, 0, 2);
                    }
                }
            }
        }
    }

    private static boolean isElectronic(Block b) {
        if (b == Blocks.redstone_wire || b == Blocks.redstone_torch || b == Blocks.unlit_redstone_torch
                || b == Blocks.unpowered_repeater || b == Blocks.powered_repeater
                || b == Blocks.unpowered_comparator || b == Blocks.powered_comparator
                || b == Blocks.redstone_lamp || b == Blocks.lit_redstone_lamp || b == Blocks.redstone_block
                || b == Blocks.daylight_detector || b == Blocks.dispenser || b == Blocks.dropper
                || b == Blocks.hopper || b == Blocks.piston || b == Blocks.sticky_piston
                || b == Blocks.piston_head || b == Blocks.piston_extension || b == Blocks.noteblock
                || b == Blocks.lever || b == Blocks.stone_button || b == Blocks.wooden_button
                || b == Blocks.stone_pressure_plate || b == Blocks.wooden_pressure_plate
                || b == Blocks.light_weighted_pressure_plate || b == Blocks.heavy_weighted_pressure_plate
                || b == Blocks.tripwire || b == Blocks.tripwire_hook || b == Blocks.golden_rail
                || b == Blocks.detector_rail || b == Blocks.activator_rail) {
            return true;
        }
        return NuklirMod.isExtraEmpBlock(b);
    }

    // ------------------------------------------------------------------ 3. gelombang api

    /**
     * Urutan kolom (x,z) dari pusat ke luar, disortir SEKALI saat meledak.
     * Jarak ditaruh di bit atas supaya Arrays.sort langsung mengurutkan menurut jarak.
     */
    private void buildColumnOrder() {
        int r = this.destroyR;
        long[] tmp = new long[(2 * r + 1) * (2 * r + 1)];
        int n = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                tmp[n++] = pack(d, dx, dz);
            }
        }
        Arrays.sort(tmp, 0, n);
        this.columns = tmp;
        this.colCount = n;
        this.colIndex = 0;
    }

    private void advanceWave() {
        if (this.carveDone) return;
        this.waveH += this.waveH < this.fireballR ? this.fireballSpeed : this.waveSpeed;
        if (this.waveH > this.destroyR) this.waveH = this.destroyR;

        if (this.columns != null) {
            int cx = MathHelper.floor_double(this.posX);
            int cz = MathHelper.floor_double(this.posZ);
            int budget = NuklirConfig.maxBlockOpsPerTick;
            while (this.colIndex < this.colCount && budget > 0) {
                long key = this.columns[this.colIndex];
                double d = unpackDist(key);
                if (d > this.waveH) break;
                this.colIndex++;
                budget -= carveColumn(cx + unpackX(key), cz + unpackZ(key), d);
            }
            // gelombang yang terlihat mengikuti kolom yang benar-benar sudah dihancurkan
            double shown = this.colIndex < this.colCount
                    ? Math.min(this.waveH, unpackDist(this.columns[this.colIndex]))
                    : this.waveH;
            this.dataWatcher.updateObject(DW_WAVE, Integer.valueOf((int) (shown * 4.0F)));
            if (this.colIndex >= this.colCount && this.waveH >= this.destroyR) this.carveDone = true;
        } else {
            this.dataWatcher.updateObject(DW_WAVE, Integer.valueOf((int) (this.waveH * 4.0F)));
            if (this.waveH >= this.destroyR) this.carveDone = true;
        }

        if (this.ticksExisted % 2 == 0) damageEntitiesInFront();
    }

    /** Hancurkan satu kolom sekaligus. Mengembalikan jumlah blok yang diubah. */
    private int carveColumn(int x, int z, double h) {
        if (!this.worldObj.blockExists(x, 64, z)) return 1;
        float power = 1.0F - (float) (h / this.destroyR);
        if (power <= 0.0F) return 1;

        int ground = this.worldObj.getTopSolidOrLiquidBlock(x, z);
        int heightMap = this.worldObj.getHeightValue(x, z);
        boolean inFireball = h <= this.fireballR;

        // seberapa tinggi di atas tanah yang dibersihkan, dan sekeras apa blok yang masih sanggup bertahan
        int clearUp = inFireball ? (int) (this.fireballR * 1.6D) : (int) (this.destroyR * 0.55D * Math.pow(power, 0.8D));
        float hardLimit = inFireball ? Float.MAX_VALUE : (power > 0.8F ? 1000.0F : power * power * 70.0F);

        int dig = 0;
        if (this.craterR > 0 && h < this.craterR) {
            double k = 1.0D - h / this.craterR;
            dig = (int) (this.craterD * Math.sqrt(Math.max(0.0D, k)));
        }

        int yTop = Math.min(255, Math.max(heightMap, ground + clearUp));
        int yBottom = Math.max(1, ground - dig);
        int ops = 0;
        for (int y = yTop; y >= yBottom; y--) {
            Block b = this.worldObj.getBlock(x, y, z);
            if (b == Blocks.air || b == Blocks.bedrock) continue;
            float hard = b.getBlockHardness(this.worldObj, x, y, z);
            if (hard < 0.0F || hard > hardLimit) continue;
            this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
            ops++;
        }

        // gosongkan permukaan baru + sisakan api
        int surface = Math.min(255, Math.max(1, yBottom - 1));
        Block top = this.worldObj.getBlock(x, surface, z);
        if (power > 0.25F) {
            if (top == Blocks.grass || top == Blocks.mycelium || top == Blocks.dirt) {
                this.worldObj.setBlock(x, surface, z, Blocks.dirt, 1, 2);
                ops++;
            } else if (top == Blocks.sand && this.rand.nextInt(3) == 0) {
                this.worldObj.setBlock(x, surface, z, Blocks.gravel, 0, 2);
                ops++;
            }
        }
        if (!inFireball && power > 0.1F && this.rand.nextDouble() < NuklirConfig.fireChance * power) {
            int fy = surface + 1;
            if (fy < 255 && this.worldObj.getBlock(x, fy, z) == Blocks.air
                    && this.worldObj.getBlock(x, surface, z).getMaterial().isSolid()) {
                this.worldObj.setBlock(x, fy, z, Blocks.fire, 0, 2);
                ops++;
            }
        }
        return Math.max(1, ops);
    }

    private void damageEntitiesInFront() {
        double r = this.waveH;
        if (r < 1.0D) return;
        double x = this.posX, y = this.posY, z = this.posZ;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(x - r, y - r * 0.6D, z - r, x + r, y + r * 0.9D, z + r));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase)) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (!this.hitEntities.add(Integer.valueOf(t.getEntityId()))) continue;
            double dx = t.posX - x, dz = t.posZ - z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r) {
                this.hitEntities.remove(Integer.valueOf(t.getEntityId()));
                continue;
            }
            float f = (float) Math.max(0.0D, 1.0D - d / this.destroyR);
            t.attackEntityFrom(NuklirMod.DMG_BLAST, 2.0F + this.maxDamage * f * f);
            t.setFire(4 + (int) (20 * f));
            if (d < 0.2D) d = 0.2D;
            t.motionX += dx / d * 3.0D * f;
            t.motionY += 0.6D + 1.4D * f;
            t.motionZ += dz / d * 3.0D * f;
            t.velocityChanged = true;
        }
    }

    // ------------------------------------------------------------------ 5. radiasi sisa

    private void applyFallout() {
        double r = this.destroyR * NuklirConfig.radiationMultiplier;
        if (r <= 0.0D || NuklirConfig.falloutSeconds <= 0) return;
        double x = this.posX, y = this.posY, z = this.posZ;
        List<?> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this,
                AxisAlignedBB.getBoundingBox(x - r, y - 40.0D, z - r, x + r, y + 60.0D, z + r));
        for (Object o : list) {
            if (!(o instanceof EntityLivingBase)) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t instanceof EntityPlayer && ((EntityPlayer) t).capabilities.isCreativeMode) continue;
            double dx = t.posX - x, dz = t.posZ - z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r) continue;
            float f = (float) (1.0D - d / r);
            t.attackEntityFrom(NuklirMod.DMG_RAD, 1.0F + 3.0F * f);
            t.addPotionEffect(new PotionEffect(Potion.confusion.id, 140, 0));
            t.addPotionEffect(new PotionEffect(Potion.weakness.id, 200, f > 0.6F ? 1 : 0));
            t.addPotionEffect(new PotionEffect(Potion.hunger.id, 200, 1));
            if (f > 0.45F) t.addPotionEffect(new PotionEffect(Potion.wither.id, 80, 0));
            if (f > 0.75F) t.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 200, 1));
        }
    }

    // ------------------------------------------------------------------ kemasan jarak+offset dalam satu long

    private static long pack(double dist, int dx, int dz) {
        long q = (long) (dist * 64.0D) & 0xFFFFFL;
        return (q << 22) | ((long) (dx + 512) << 11) | (long) (dz + 512);
    }

    private static double unpackDist(long key) {
        return ((key >> 22) & 0xFFFFFL) / 64.0D;
    }

    private static int unpackX(long key) {
        return (int) ((key >> 11) & 0x7FFL) - 512;
    }

    private static int unpackZ(long key) {
        return (int) (key & 0x7FFL) - 512;
    }

    // ------------------------------------------------------------------ NBT

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        applyConfig(tag.getInteger("R"));
        this.waveH = tag.getDouble("WaveH");
        this.empH = tag.getDouble("EmpH");
        this.falloutTicks = tag.getInteger("Fallout");
        this.started = tag.getBoolean("Started");
        this.thermalDone = tag.getBoolean("Thermal");
        // kerusakan blok tidak dilanjutkan setelah world dimuat ulang, hanya zona radiasinya
        this.carveDone = true;
        this.empDone = true;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("R", this.destroyR);
        tag.setDouble("WaveH", this.waveH);
        tag.setDouble("EmpH", this.empH);
        tag.setInteger("Fallout", this.falloutTicks);
        tag.setBoolean("Started", this.started);
        tag.setBoolean("Thermal", this.thermalDone);
    }
}
