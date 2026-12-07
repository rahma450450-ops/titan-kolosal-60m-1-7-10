package com.nuklir.entity;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;

/** Bom nuklir yang sudah dinyalakan: hitung mundur, lalu memanggil EntityNukeBlast. */
public class EntityNukePrimed extends Entity {
    private static final int DW_FUSE = 20;
    private ForgeChunkManager.Ticket ticket;

    public EntityNukePrimed(World world) {
        super(world);
        this.setSize(0.98F, 0.98F);
        this.yOffset = this.height / 2.0F;
        this.preventEntitySpawning = true;
    }

    public EntityNukePrimed(World world, double x, double y, double z, int fuse) {
        this(world);
        this.setPosition(x, y + this.yOffset, z);
        this.setFuse(fuse);
        this.prevPosX = x;
        this.prevPosY = y;
        this.prevPosZ = z;
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(DW_FUSE, Integer.valueOf(NuklirConfig.defaultFuseTicks()));
    }

    public int getFuse() {
        return this.dataWatcher.getWatchableObjectInt(DW_FUSE);
    }

    public void setFuse(int fuse) {
        this.dataWatcher.updateObject(DW_FUSE, Integer.valueOf(fuse));
    }

    /**
     * Tahan chunk di sekitar bom tetap dimuat selama hitung mundur. Tanpa ini bom yang dinyalakan
     * detonator dari kilometer jauhnya akan membeku karena tidak ada pemain di dekatnya.
     */
    public void holdChunks() {
        if (this.worldObj.isRemote || this.ticket != null) return;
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

    @Override
    public void setDead() {
        if (!this.worldObj.isRemote && this.ticket != null) {
            ForgeChunkManager.releaseTicket(this.ticket);
            this.ticket = null;
        }
        super.setDead();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.motionY -= 0.04D;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98D;
        this.motionY *= 0.98D;
        this.motionZ *= 0.98D;
        if (this.onGround) {
            this.motionX *= 0.7D;
            this.motionZ *= 0.7D;
            this.motionY *= -0.5D;
        }

        int fuse = getFuse() - 1;
        setFuse(fuse);
        if (this.worldObj.isRemote) {
            NuklirMod.proxy.primedClientTick(this);
            return;
        }
        // bunyi makin cepat menjelang meledak
        int beat = fuse < 40 ? 4 : (fuse < 100 ? 10 : (fuse < 400 ? 20 : 40));
        if (fuse % beat == 0 && fuse > 0) {
            this.worldObj.playSoundAtEntity(this, "random.click", 2.0F, fuse < 40 ? 1.8F : 1.2F);
        }
        if (fuse <= 0) {
            // ledakan dibuat dulu (dia menahan chunk-nya sendiri), baru tiket bom dilepas
            EntityNukeBlast blast = new EntityNukeBlast(this.worldObj, this.posX, this.posY - this.yOffset,
                    this.posZ, NuklirConfig.destroyRadius);
            this.worldObj.spawnEntityInWorld(blast);
            this.setDead();
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        setFuse(tag.getShort("Fuse"));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setShort("Fuse", (short) getFuse());
    }
}
