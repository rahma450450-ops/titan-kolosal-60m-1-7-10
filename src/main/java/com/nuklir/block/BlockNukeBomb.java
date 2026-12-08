package com.nuklir.block;

import com.nuklir.NuklirMod;
import com.nuklir.entity.EntityNukePrimed;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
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

    /** Nyalakan: ganti blok dengan entity hitung mundur, pakai waktu yang diatur di blok itu. */
    public static void prime(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int fuse = com.nuklir.NuklirConfig.fuseTicks(world.getBlockMetadata(x, y, z));
        world.setBlockToAir(x, y, z);
        EntityNukePrimed e = new EntityNukePrimed(world, x + 0.5D, y, z + 0.5D, fuse);
        world.spawnEntityInWorld(e);
        e.holdChunks(); // tetap menghitung mundur walau dinyalakan dari sangat jauh
        world.playSoundAtEntity(e, "game.tnt.primed", 1.0F, 0.7F);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (!world.isRemote) NukeBombRegistry.get(world).add(x, y, z);
        if (world.isBlockIndirectlyGettingPowered(x, y, z)) prime(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isBlockIndirectlyGettingPowered(x, y, z)) prime(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote) NukeBombRegistry.get(world).remove(x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        ItemStack held = p.getCurrentEquippedItem();
        if (held != null && (held.getItem() == Items.flint_and_steel || held.getItem() == NuklirMod.itemDetonator)) {
            prime(world, x, y, z);
            if (held.getItem() == Items.flint_and_steel) held.damageItem(1, p);
            return true;
        }
        // tangan kosong / benda lain: ganti waktu ledak
        if (!world.isRemote) {
            int meta = (world.getBlockMetadata(x, y, z) + 1) % com.nuklir.NuklirConfig.fuseCount();
            world.setBlockMetadataWithNotify(x, y, z, meta, 2);
            int sec = com.nuklir.NuklirConfig.fuseSeconds(meta);
            String label = sec >= 60 ? (sec / 60) + " menit" + (sec % 60 != 0 ? " " + (sec % 60) + " detik" : "") : sec + " detik";
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "Waktu ledak: "
                    + EnumChatFormatting.GOLD + label));
            world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.click", 0.6F, 1.6F);
        }
        return true;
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
