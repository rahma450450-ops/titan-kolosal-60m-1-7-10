package com.nuklir.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;
import com.nuklir.network.PacketNukeState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.ForgeChunkManager;

/**
 * Otak ledakan nuklir. Semua tahap dijalankan satu entity ini.
 *
 * Skala 3 km tetap ringan karena:
 * - Kerusakan berupa sapuan per KOLOM (x,z), tiap kolom diproses sekali saat gelombang lewat.
 *   Urutannya dibuat cincin demi cincin oleh {@link RingWalker}, jadi memori cuma satu cincin
 *   (~19 ribu titik) dan bukan 28 juta kolom sekaligus.
 * - Kolom di chunk yang belum dimuat dilewati gratis (tidak memuat atau membuat chunk baru).
 * - Batas perubahan blok per tick, jadi server tidak pernah berhenti.
 * - Entity dicari dari daftar entity yang dimuat, bukan dengan kotak 6x6 km.
 * - Visual dikirim lewat paket sendiri ke semua pemain dalam jangkauan, bukan lewat
 *   tracking entity yang cuma sejauh jarak pandang.
 */
public class EntityNukeBlast extends Entity {

    /** Lama bola api mekar penuh sebelum mulai naik jadi awan jamur. */
    public static final int FIREBALL_HOLD = 30;

    /** Kecepatan suara: 343 m/detik = 17,15 blok per tick. Dipakai client untuk dentuman yang telat. */
    public static final double SOUND_BLOCKS_PER_TICK = 343.0D / 20.0D;

    private int destroyR, fireballR, craterR, craterD;
    private double waveSpeed, fireballSpeed, empSpeed, empMaxR;
    private double waveH, empH, shownWave;
    private float maxDamage;

    private RingWalker columns;
    private RingWalker empChunks;
    private final Set<Integer> hitEntities = new HashSet<Integer>();

    private boolean started, carveDone, empDone, thermalDone;
    private int falloutTicks;
    private ForgeChunkManager.Ticket ticket;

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
        this.destroyR = NuklirConfig.clampRadius(radius);
        this.fireballR = NuklirConfig.fireballRadius(this.destroyR);
        this.craterR = NuklirConfig.craterRadius(this.destroyR);
        this.craterD = NuklirConfig.craterDepth;
        this.waveSpeed = NuklirConfig.waveBlocksPerTick();
        this.fireballSpeed = NuklirConfig.fireballSpeed;
        this.empSpeed = this.waveSpeed * NuklirConfig.empSpeedMultiplier;
        this.empMaxR = this.destroyR * NuklirConfig.empRadiusMultiplier;
        this.maxDamage = NuklirConfig.blastDamage;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double dist) {
        return false; // semua visual digambar dari paket, bukan dari entity ini
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void onUpdate() {
        this.motionX = this.motionY = this.motionZ = 0.0D;
        if (this.worldObj.isRemote) return;

        if (!this.started) {
            this.started = true;
            holdChunks();
            detonate();
        }

        advanceEmp();
        advanceWave();

        if (this.carveDone && this.empDone) {
            this.falloutTicks++;
            if (this.falloutTicks % 20 == 0) applyFallout();
            if (this.falloutTicks > NuklirConfig.falloutSeconds * 20) this.setDead();
        }

        int age = this.ticksExisted;
        if (age <= 3 || age % 10 == 0) sync(false);
    }

    @Override
    public void setDead() {
        if (!this.worldObj.isRemote && !this.isDead) {
            sync(true);
            if (this.ticket != null) {
                ForgeChunkManager.releaseTicket(this.ticket);
                this.ticket = null;
            }
        }
        super.setDead();
    }

    /** Chunk pusat ditahan tetap dimuat, supaya ledakan jalan terus walau pemain ada 3 km jauhnya. */
    private void holdChunks() {
        if (this.ticket != null) return;
        this.ticket = ForgeChunkManager.requestTicket(NuklirMod.instance, this.worldObj, ForgeChunkManager.Type.ENTITY);
        if (this.ticket == null) return;
        this.ticket.bindEntity(this);
        int cx = MathHelper.floor_double(this.posX) >> 4, cz = MathHelper.floor_double(this.posZ) >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                ForgeChunkManager.forceChunk(this.ticket, new ChunkCoordIntPair(cx + dx, cz + dz));
            }
        }
    }

    /** Jangkauan paket visual: awan jamur setinggi 800 m kelihatan dari jauh, apalagi kalau diledakkan pakai detonator. */
    private double syncRange() {
        return Math.max(12000.0D, this.destroyR * 3.0D);
    }

    private void sync(boolean dead) {
        PacketNukeState p = new PacketNukeState();
        p.id = this.getEntityId();
        p.x = this.posX;
        p.y = this.posY;
        p.z = this.posZ;
        p.age = this.ticksExisted;
        p.wave = (float) (this.carveDone ? this.destroyR : this.shownWave);
        p.waveSpeed = (float) (this.carveDone ? 0.0D : this.waveSpeed);
        p.emp = (float) this.empH;
        p.empSpeed = (float) (this.empDone ? 0.0D : this.empSpeed);
        p.empMax = (float) this.empMaxR;
        p.destroyR = this.destroyR;
        p.fireR = this.fireballR;
        p.cloudH = NuklirConfig.cloudHeight;
        p.flags = dead ? PacketNukeState.FLAG_DEAD : 0;
        double r2 = syncRange() * syncRange();
        for (Object o : this.worldObj.playerEntities) {
            if (!(o instanceof EntityPlayerMP)) continue;
            EntityPlayerMP pl = (EntityPlayerMP) o;
            double dx = pl.posX - this.posX, dz = pl.posZ - this.posZ;
            if (dx * dx + dz * dz <= r2) NuklirMod.network.sendTo(p, pl);
        }
    }

    /** Entity hidup yang dimuat, disalin dulu supaya aman diubah selama loop. */
    private List<EntityLivingBase> loadedLiving() {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        for (Object o : this.worldObj.loadedEntityList) {
            if (o instanceof EntityLivingBase && !((Entity) o).isDead) out.add((EntityLivingBase) o);
        }
        return out;
    }

    // ------------------------------------------------------------------ 1. kilatan + radiasi panas

    private void detonate() {
        double x = this.posX, y = this.posY, z = this.posZ;
        this.worldObj.playSoundEffect(x, y, z, "random.explode", 64.0F, 0.22F);
        this.worldObj.playSoundEffect(x, y, z, "ambient.weather.thunder", 64.0F, 0.5F);

        if (this.carveDone) return; // dimuat ulang dari save saat fase fallout

        // radiasi panas: semua yang terlihat langsung dari titik ledak terbakar
        double tr = this.destroyR * NuklirConfig.thermalMultiplier;
        for (EntityLivingBase t : loadedLiving()) {
            double d = t.getDistance(x, y, z);
            if (d > tr) continue;
            // raytrace dimulai dari sisi target (chunk-nya pasti dimuat), dibatasi vanilla 200 langkah
            Vec3 from = Vec3.createVectorHelper(t.posX, t.posY + t.getEyeHeight(), t.posZ);
            Vec3 to = Vec3.createVectorHelper(x, y + 2.0D, z);
            if (this.worldObj.rayTraceBlocks(from, to) != null) continue; // terlindung
            float f = (float) (1.0D - d / tr);
            t.setFire(3 + (int) (25 * f));
            t.attackEntityFrom(NuklirMod.DMG_HEAT, 2.0F + this.maxDamage * 0.25F * f * f);
        }
        this.thermalDone = true;

        if (canBreak()) {
            this.columns = new RingWalker(this.destroyR);
            if (NuklirConfig.emp) {
                this.empChunks = new RingWalker((int) Math.ceil(this.empMaxR / 16.0D) + 1);
            } else {
                this.empDone = true;
            }
        }
    }

    private boolean canBreak() {
        return NuklirConfig.destroyBlocks && this.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing");
    }

    // ------------------------------------------------------------------ 2. gelombang kejut (EMP)

    private void advanceEmp() {
        if (this.empDone) return;
        this.empH = Math.min(this.empMaxR, this.empH + this.empSpeed);
        if (this.empChunks == null) {
            if (this.empH >= this.empMaxR) this.empDone = true;
            return;
        }
        int cx0 = MathHelper.floor_double(this.posX) >> 4;
        int cz0 = MathHelper.floor_double(this.posZ) >> 4;
        int loadedBudget = 8, checks = 6000;
        while (loadedBudget > 0 && checks-- > 0) {
            int ring = this.empChunks.peekRing();
            // titik terdekat chunk di cincin k kira-kira (k - 0,75) x 16 blok dari pusat
            if (ring * 16.0D - 12.0D > this.empH) break;
            if (this.empChunks.done()) break;
            int cx = cx0 + this.empChunks.x(), cz = cz0 + this.empChunks.z();
            this.empChunks.advance();
            if (empChunk(cx, cz)) loadedBudget--;
        }
        if (this.empChunks.done() && this.empH >= this.empMaxR) this.empDone = true;
    }

    /** Hancurkan semua elektronik di satu chunk. Section kosong dilewati total. False = chunk belum dimuat. */
    private boolean empChunk(int cx, int cz) {
        if (!this.worldObj.getChunkProvider().chunkExists(cx, cz)) return false;
        Chunk chunk = this.worldObj.getChunkFromChunkCoords(cx, cz);
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        int bx = cx << 4, bz = cz << 4;
        for (int s = 0; s < sections.length; s++) {
            if (sections[s] == null || sections[s].isEmpty()) continue;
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
        return true;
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

    private void advanceWave() {
        if (this.carveDone) return;
        this.waveH += this.waveH < this.fireballR ? this.fireballSpeed : this.waveSpeed;
        if (this.waveH > this.destroyR) this.waveH = this.destroyR;

        if (this.columns != null) {
            int cx = MathHelper.floor_double(this.posX);
            int cz = MathHelper.floor_double(this.posZ);
            int budget = NuklirConfig.maxBlockOpsPerTick;
            int checks = 120000; // kolom di chunk yang belum dimuat murah, tapi tetap dibatasi
            while (budget > 0 && checks-- > 0) {
                if (this.columns.done()) break;
                int ring = this.columns.peekRing();
                if (ring > this.waveH) break;
                int dx = this.columns.x(), dz = this.columns.z();
                this.columns.advance();
                budget -= carveColumn(cx + dx, cz + dz, Math.sqrt((double) dx * dx + (double) dz * dz));
            }
            // gelombang yang terlihat mengikuti kolom yang benar-benar sudah dihancurkan
            this.shownWave = this.columns.done() ? this.waveH : Math.min(this.waveH, this.columns.peekRing());
            if (this.columns.done() && this.waveH >= this.destroyR) this.carveDone = true;
        } else {
            this.shownWave = this.waveH;
            if (this.waveH >= this.destroyR) this.carveDone = true;
        }

        if (this.ticksExisted % 2 == 0) damageEntitiesInFront();
    }

    /**
     * Hancurkan satu kolom. Mengembalikan jumlah blok yang diubah (0 kalau chunk belum dimuat).
     *
     * Tanah alami dicari dulu: semua yang berdiri di atasnya (pohon, rumah, menara) ikut
     * diratakan sesuai kekuatan gelombang di jarak itu, bukan cuma blok paling atas.
     */
    private int carveColumn(int x, int z, double h) {
        if (!this.worldObj.blockExists(x, 64, z)) return 0;
        float power = 1.0F - (float) (h / this.destroyR);
        if (power <= 0.0F) return 1;

        boolean inFireball = h <= this.fireballR;
        int top = Math.min(255, this.worldObj.getHeightValue(x, z) + 1);
        int ground = findTerrain(x, z, top);
        float hardLimit = inFireball ? Float.MAX_VALUE : (power > 0.8F ? 1000.0F : power * power * 70.0F);

        int dig = 0;
        if (this.craterR > 0 && h < this.craterR) {
            double k = 1.0D - h / this.craterR;
            dig = (int) (this.craterD * Math.sqrt(Math.max(0.0D, k)));
        }
        // bola api menguapkan permukaan tanah juga; di luar itu tanahnya tetap, hanya digosongkan
        int yBottom = Math.max(1, (inFireball || dig > 0) ? ground - dig : ground + 1);

        int ops = 0;
        for (int y = top; y >= yBottom; y--) {
            Block b = this.worldObj.getBlock(x, y, z);
            if (b == Blocks.air || b == Blocks.bedrock) continue;
            float hard = b.getBlockHardness(this.worldObj, x, y, z);
            if (hard < 0.0F || hard > hardLimit) continue;
            this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
            ops++;
        }

        // gosongkan permukaan + sisakan api
        int surface = Math.min(255, Math.max(1, yBottom - 1));
        Block sb = this.worldObj.getBlock(x, surface, z);
        if (power > 0.25F) {
            if (sb == Blocks.grass || sb == Blocks.mycelium || sb == Blocks.dirt) {
                this.worldObj.setBlock(x, surface, z, Blocks.dirt, 1, 2);
                ops++;
            } else if (sb == Blocks.sand && this.rand.nextInt(3) == 0) {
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

    /** Ketinggian blok tanah alami teratas di kolom ini (bukan pohon atau bangunan). */
    private int findTerrain(int x, int z, int top) {
        int min = Math.max(1, top - 160);
        for (int y = top; y >= min; y--) {
            Block b = this.worldObj.getBlock(x, y, z);
            if (b != Blocks.air && isTerrain(b)) return y;
        }
        return min;
    }

    private static boolean isTerrain(Block b) {
        if (b == Blocks.stone || b == Blocks.dirt || b == Blocks.grass || b == Blocks.sand || b == Blocks.gravel
                || b == Blocks.sandstone || b == Blocks.clay || b == Blocks.hardened_clay || b == Blocks.stained_hardened_clay
                || b == Blocks.mycelium || b == Blocks.netherrack || b == Blocks.end_stone || b == Blocks.bedrock
                || b == Blocks.water || b == Blocks.flowing_water || b == Blocks.lava || b == Blocks.flowing_lava
                || b == Blocks.ice || b == Blocks.packed_ice || b == Blocks.snow || b == Blocks.soul_sand
                || b == Blocks.coal_ore || b == Blocks.iron_ore || b == Blocks.gold_ore || b == Blocks.diamond_ore
                || b == Blocks.redstone_ore || b == Blocks.lit_redstone_ore || b == Blocks.lapis_ore
                || b == Blocks.emerald_ore || b == Blocks.quartz_ore || b == Blocks.farmland) {
            return true;
        }
        // blok tanah/batu dari mod lain (bioma tambahan) dianggap tanah juga, kecuali yang punya
        // tile entity (mesin, peti) atau batu bangunan yang biasa dipakai rumah
        net.minecraft.block.material.Material m = b.getMaterial();
        boolean natural = m == net.minecraft.block.material.Material.ground
                || m == net.minecraft.block.material.Material.grass
                || m == net.minecraft.block.material.Material.sand
                || m == net.minecraft.block.material.Material.clay
                || m == net.minecraft.block.material.Material.rock;
        if (!natural || b.hasTileEntity(0)) return false;
        return !(b == Blocks.cobblestone || b == Blocks.mossy_cobblestone || b == Blocks.stonebrick
                || b == Blocks.brick_block || b == Blocks.stone_slab || b == Blocks.double_stone_slab
                || b == Blocks.stone_stairs || b == Blocks.brick_stairs || b == Blocks.stone_brick_stairs
                || b == Blocks.nether_brick || b == Blocks.nether_brick_fence || b == Blocks.nether_brick_stairs
                || b == Blocks.sandstone_stairs || b == Blocks.quartz_block || b == Blocks.quartz_stairs
                || b == Blocks.cobblestone_wall || b == Blocks.furnace || b == Blocks.lit_furnace
                || b == Blocks.obsidian || b == Blocks.iron_block || b == Blocks.gold_block
                || b == Blocks.diamond_block || b == Blocks.emerald_block || b == Blocks.lapis_block
                || b == Blocks.coal_block || b == Blocks.stained_glass || b == Blocks.glowstone);
    }

    private void damageEntitiesInFront() {
        double r = this.shownWave;
        if (r < 1.0D) return;
        double x = this.posX, y = this.posY, z = this.posZ;
        for (EntityLivingBase t : loadedLiving()) {
            if (t.posY < y - r * 0.6D - 8.0D || t.posY > y + r * 0.9D + 8.0D) continue;
            double dx = t.posX - x, dz = t.posZ - z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > r) continue;
            if (!this.hitEntities.add(Integer.valueOf(t.getEntityId()))) continue;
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
        for (EntityLivingBase t : loadedLiving()) {
            if (t instanceof EntityPlayer && ((EntityPlayer) t).capabilities.isCreativeMode) continue;
            if (t.posY < y - 60.0D || t.posY > y + 200.0D) continue;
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
        this.shownWave = this.destroyR;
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
