package com.nuklir.block;

import com.nuklir.NuklirMod;
import com.nuklir.entity.EntityNukePrimed;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

public class BlockNukeBomb extends Block {
    @SideOnly(Side.CLIENT)
    private IIcon iconTop, iconBottom;

    public BlockNukeBomb() {
        super(net.minecraft.block.material.Material.iron);
        this.setHardness(4.0F);
        this.setResistance(12.0F);
        this.setStepSound(Block.soundTypeMetal);
        this.setBlockTextureName(NuklirMod.MODID + ":nuke_side");
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TileEntityNukeBomb();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon(NuklirMod.MODID + ":nuke_side");
        this.iconTop = reg.registerIcon(NuklirMod.MODID + ":nuke_top");
        this.iconBottom = reg.registerIcon(NuklirMod.MODID + ":nuke_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? this.iconTop : (side == 0 ? this.iconBottom : this.blockIcon);
    }

    /** Nyalakan: ganti blok dengan entity hitung mundur. */
    public static void prime(World world, int x, int y, int z, int fuse, EntityLivingBase igniter) {
        if (world.isRemote) return;
        world.setBlockToAir(x, y, z);
        EntityNukePrimed e = new EntityNukePrimed(world, x + 0.5D, y, z + 0.5D, fuse);
        world.spawnEntityInWorld(e);
        world.playSoundAtEntity(e, "game.tnt.primed", 1.0F, 0.7F);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (world.isBlockIndirectlyGettingPowered(x, y, z)) {
            prime(world, x, y, z, com.nuklir.NuklirConfig.fuseTicks, null);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isBlockIndirectlyGettingPowered(x, y, z)) {
            prime(world, x, y, z, com.nuklir.NuklirConfig.fuseTicks, null);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        ItemStack held = p.getCurrentEquippedItem();
        if (held == null) return false;
        if (held.getItem() == Items.flint_and_steel || held.getItem() == NuklirMod.itemDetonator) {
            prime(world, x, y, z, com.nuklir.NuklirConfig.fuseTicks, p);
            if (held.getItem() == Items.flint_and_steel) held.damageItem(1, p);
            return true;
        }
        return false;
    }

    /** Reaksi berantai: bom lain ikut meledak dengan sumbu pendek acak. */
    @Override
    public void onBlockDestroyedByExplosion(World world, int x, int y, int z, Explosion explosion) {
        if (world.isRemote) return;
        EntityNukePrimed e = new EntityNukePrimed(world, x + 0.5D, y, z + 0.5D,
                20 + world.rand.nextInt(40));
        world.spawnEntityInWorld(e);
    }
}
