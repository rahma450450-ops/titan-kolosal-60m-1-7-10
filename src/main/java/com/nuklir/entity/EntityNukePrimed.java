package com.nuklir.entity;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Bom nuklir yang sudah dinyalakan: hitung mundur, lalu memanggil EntityNukeBlast. */
public class EntityNukePrimed extends Entity {
    private static final int DW_FUSE = 20;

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
            this.setDead();
            EntityNukeBlast blast = new EntityNukeBlast(this.worldObj, this.posX, this.posY - this.yOffset,
                    this.posZ, NuklirConfig.destroyRadius);
            this.worldObj.spawnEntityInWorld(blast);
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
