package com.nuklir.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;
import com.nuklir.block.BlockNukeBomb;
import com.nuklir.block.NukeBombRegistry;
import com.nuklir.block.TileEntityNukeBomb;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/**
 * Klik kanan: nyalakan semua Bom Nuklir dalam jangkauan (bawaan sejuta blok = seluruh dimensi).
 *
 * Bom diambil dari daftar posisi yang disimpan world, jadi bom di chunk yang tidak dimuat pun
 * ketemu. Chunk-nya dimuat sebentar untuk menyalakan bom, lalu bom menahan chunk-nya sendiri
 * selama hitung mundur.
 */
public class ItemDetonator extends Item {
    /** Batas bom per klik, supaya memuat chunk jauh tidak membuat server tersendat. */
    private static final int MAX_PER_CLICK = 64;

    public ItemDetonator() {
        this.maxStackSize = 1;
        this.setMaxDamage(64);
    }

    private static String rangeText() {
        int r = NuklirConfig.detonatorRange;
        if (r >= 1000000) return "seluruh dunia";
        return r >= 1000 ? String.format("%.1f km", r / 1000.0D) : r + " blok";
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote) {
            p.swingItem();
            return stack;
        }
        double range = NuklirConfig.detonatorRange;
        double r2 = range * range;
        NukeBombRegistry reg = NukeBombRegistry.get(w);

        // gabungan: daftar tersimpan + bom yang sedang dimuat (bom lama yang belum tercatat)
        Map<Long, int[]> targets = new LinkedHashMap<Long, int[]>();
        for (Long k : reg.all()) {
            int x = NukeBombRegistry.unpackX(k.longValue()), y = NukeBombRegistry.unpackY(k.longValue());
            int z = NukeBombRegistry.unpackZ(k.longValue());
            targets.put(k, new int[] { x, y, z });
        }
        for (Object o : w.loadedTileEntityList) {
            if (!(o instanceof TileEntityNukeBomb)) continue;
            TileEntityNukeBomb te = (TileEntityNukeBomb) o;
            targets.put(Long.valueOf(NukeBombRegistry.pack(te.xCoord, te.yCoord, te.zCoord)),
                    new int[] { te.xCoord, te.yCoord, te.zCoord });
        }

        int found = 0;
        double farthest = 0.0D;
        for (int[] b : targets.values()) {
            if (found >= MAX_PER_CLICK) break;
            double dx = b[0] + 0.5D - p.posX, dz = b[2] + 0.5D - p.posZ;
            double d2 = dx * dx + dz * dz;
            if (d2 > r2) continue;
            // memuat chunk-nya kalau perlu (server)
            w.getChunkFromChunkCoords(b[0] >> 4, b[2] >> 4);
            if (w.getBlock(b[0], b[1], b[2]) != NuklirMod.blockNuke) {
                reg.remove(b[0], b[1], b[2]); // sudah tidak ada
                continue;
            }
            BlockNukeBomb.prime(w, b[0], b[1], b[2]);
            found++;
            farthest = Math.max(farthest, Math.sqrt(d2));
        }
        if (found > 0) {
            String far = farthest >= 1000.0D ? String.format("%.1f km", farthest / 1000.0D) : (int) farthest + " m";
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "" + found
                    + " bom nuklir dinyalakan (terjauh " + far + "). LARI!"));
            stack.damageItem(1, p);
        } else {
            p.addChatMessage(new ChatComponentText(EnumChatFormatting.GRAY + "Tidak ada bom nuklir dalam jangkauan ("
                    + rangeText() + ")."));
        }
        p.swingItem();
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.rare;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        list.add(EnumChatFormatting.GRAY + "Klik kanan: nyalakan semua bom nuklir");
        list.add(EnumChatFormatting.GRAY + "Jangkauan: " + EnumChatFormatting.GOLD + rangeText());
    }
}
