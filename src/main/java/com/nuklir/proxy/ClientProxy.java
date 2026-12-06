package com.nuklir.proxy;

import java.util.Random;

import com.nuklir.NuklirConfig;
import com.nuklir.client.NukeClientEvents;
import com.nuklir.client.fx.NukeFX;
import com.nuklir.client.render.RenderNukeBlast;
import com.nuklir.client.render.RenderNukePrimed;
import com.nuklir.entity.EntityNukeBlast;
import com.nuklir.entity.EntityNukePrimed;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {

    /** Tinggi puncak awan jamur relatif radius, dan berapa tick untuk mencapainya. */
    private static final int CLOUD_RISE_TICKS = 260;

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityNukeBlast.class, new RenderNukeBlast());
        RenderingRegistry.registerEntityRenderingHandler(EntityNukePrimed.class, new RenderNukePrimed());
        NukeClientEvents ev = new NukeClientEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
    }

    private static Random rand() {
        return NukeFX.RAND;
    }

    /** Warna tanah di suatu titik, untuk debu yang nyambung dengan bioma. */
    public static float[] groundColor(World w, double x, double y, double z) {
        int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
        int iy = Math.max(0, Math.min(255, MathHelper.floor_double(y) - 1));
        int rgb = 0x8a7a66;
        if (w.blockExists(ix, iy, iz)) {
            Block b = w.getBlock(ix, iy, iz);
            MapColor mc = b.getMapColor(w.getBlockMetadata(ix, iy, iz));
            if (mc != null && mc.colorValue != 0) rgb = mc.colorValue;
        }
        return new float[] { ((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F };
    }

    /** Tinggi puncak awan jamur pada umur tertentu. */
    public static double cloudTop(EntityNukeBlast e, float pt) {
        float age = e.getAge() + pt;
        float k = Math.min(1.0F, age / CLOUD_RISE_TICKS);
        k = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
        return e.getFireballRadius() * 0.8D + e.getDestroyRadius() * 1.9D * k;
    }

    @Override
    public void blastClientTick(EntityNukeBlast e) {
        int age = e.getAge();
        World w = e.worldObj;
        Random r = rand();
        int fireR = e.getFireballRadius();
        int destR = e.getDestroyRadius();
        float wave = e.getWaveRadius();

        if (age <= 2) NukeClientEvents.triggerFlash(e);
        if (NukeFX.amount() <= 0.0F) return;

        // --- 1. bola api: gumpalan menyala yang menggelembung
        if (age < 60) {
            float grow = Math.min(1.0F, age / (float) Math.max(1, (int) (fireR / NuklirConfig.fireballSpeed)));
            int n = NukeFX.count(age < 6 ? 36.0F : 10.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double b = Math.acos(2.0D * r.nextDouble() - 1.0D);
                double rad = fireR * grow * (0.6D + r.nextDouble() * 0.5D);
                double px = Math.sin(b) * Math.cos(a), py = Math.cos(b) * 0.8D, pz = Math.sin(b) * Math.sin(a);
                float hot = r.nextFloat();
                NukeFX.spawn(e.posX + px * rad, e.posY + fireR * 0.5D + py * rad, e.posZ + pz * rad,
                        px * 0.35D, 0.25D + py * 0.25D, pz * 0.35D,
                        fireR * 0.22F, fireR * 0.5F, 26 + r.nextInt(18),
                        1.0F, 0.88F, 0.55F, 1.0F, 0.32F + hot * 0.2F, 0.06F,
                        0.85F, 0.9F, 0.012F, true);
            }
        }

        // --- 2. batang awan jamur: asap naik dan tersedot ke tengah
        double top = cloudTop(e, 0.0F);
        if (age > 8 && age < CLOUD_RISE_TICKS + 400) {
            int n = NukeFX.count(age < CLOUD_RISE_TICKS ? 5.0F : 1.5F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rad = fireR * (0.25D + r.nextDouble() * 0.35D);
                double h = r.nextDouble() * top * 0.85D;
                boolean hot = h < fireR * 1.5D && age < 90;
                NukeFX.spawnSwirl(e.posX + Math.cos(a) * rad, e.posY + h, e.posZ + Math.sin(a) * rad,
                        Math.cos(a) * 0.05D, 0.8D + r.nextDouble() * 0.6D, Math.sin(a) * 0.05D,
                        fireR * 0.3F, fireR * 0.55F, 70 + r.nextInt(50),
                        hot ? 1.0F : 0.45F, hot ? 0.55F : 0.4F, hot ? 0.2F : 0.36F,
                        0.3F, 0.28F, 0.26F, hot ? 0.8F : 0.6F, 0.96F, 0.0F, hot,
                        e.posX, e.posZ, 0.035F);
            }
        }

        // --- 3. topi awan jamur: cincin yang menggulung keluar di puncak
        if (age > 26) {
            float capGrow = Math.min(1.0F, (age - 26) / 200.0F);
            double capR = fireR * (1.1D + 1.9D * capGrow);
            int n = NukeFX.count(age < CLOUD_RISE_TICKS ? 7.0F : 2.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rr = capR * (0.55D + r.nextDouble() * 0.6D);
                double hy = top + (r.nextDouble() - 0.35D) * fireR * 1.1D;
                float dark = 0.34F + r.nextFloat() * 0.3F;
                NukeFX.spawnSwirl(e.posX + Math.cos(a) * rr, e.posY + hy, e.posZ + Math.sin(a) * rr,
                        Math.cos(a) * 0.35D, 0.22D + r.nextDouble() * 0.25D, Math.sin(a) * 0.35D,
                        fireR * 0.5F, fireR * 1.1F, 150 + r.nextInt(120),
                        dark + 0.18F, dark + 0.12F, dark, dark * 0.75F, dark * 0.72F, dark * 0.7F,
                        0.62F, 0.975F, 0.002F, false,
                        e.posX, e.posZ, -0.012F);
            }
        }

        // --- 4. gelombang api yang menyapu tanah
        if (wave > 1.0F && wave < destR) {
            int n = NukeFX.count(14.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double px = e.posX + Math.cos(a) * wave;
                double pz = e.posZ + Math.sin(a) * wave;
                if (!w.blockExists(MathHelper.floor_double(px), 64, MathHelper.floor_double(pz))) continue;
                double gy = w.getHeightValue(MathHelper.floor_double(px), MathHelper.floor_double(pz));
                float power = 1.0F - wave / destR;
                float[] gc = groundColor(w, px, gy, pz);
                // dinding api
                if (r.nextInt(3) != 0) {
                    NukeFX.spawn(px, gy + r.nextDouble() * 3.0D, pz,
                            Math.cos(a) * 0.3D, 0.35D + r.nextDouble() * 0.45D, Math.sin(a) * 0.3D,
                            2.0F + r.nextFloat() * 2.0F, 7.0F + r.nextFloat() * 6.0F, 30 + r.nextInt(25),
                            1.0F, 0.7F, 0.25F, 0.9F, 0.2F, 0.04F, 0.55F + 0.3F * power, 0.93F, 0.008F, true);
                }
                // debu tanah terangkat
                NukeFX.spawn(px, gy + r.nextDouble() * 2.0D, pz,
                        Math.cos(a) * (0.5D + r.nextDouble() * 0.4D), 0.12D + r.nextDouble() * 0.3D,
                        Math.sin(a) * (0.5D + r.nextDouble() * 0.4D),
                        2.5F + r.nextFloat() * 2.0F, 9.0F + r.nextFloat() * 7.0F, 60 + r.nextInt(50),
                        gc[0] * 0.9F + 0.15F, gc[1] * 0.9F + 0.14F, gc[2] * 0.85F + 0.12F,
                        0.34F, 0.32F, 0.3F, 0.6F, 0.955F, 0.002F, false);
            }
        }
    }

    @Override
    public void primedClientTick(EntityNukePrimed e) {
        if (NukeFX.amount() <= 0.0F) return;
        Random r = rand();
        int fuse = e.getFuse();
        if (fuse % (fuse < 40 ? 2 : 6) != 0) return;
        NukeFX.spawn(e.posX + (r.nextDouble() - 0.5D) * 0.6D, e.posY + 0.6D, e.posZ + (r.nextDouble() - 0.5D) * 0.6D,
                0.0D, 0.05D, 0.0D, 0.18F, 0.5F, 22, 0.9F, 0.9F, 0.9F, 0.55F, 0.55F, 0.55F, 0.5F, 0.94F, 0.004F, false);
    }
}
