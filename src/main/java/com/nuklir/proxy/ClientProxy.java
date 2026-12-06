package com.nuklir.proxy;

import java.util.Random;

import com.nuklir.NuklirConfig;
import com.modfx.CameraShake;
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
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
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
        CameraShake.init();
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

        if (age <= 2) {
            NukeClientEvents.triggerFlash(e);
            if (NuklirConfig.cameraShake) {
                CameraShake.addAt(e.posX, e.posY, e.posZ, 1.1F, destR * 7.0D, 0.006F);
            }
        }
        // getaran saat dinding api lewat dekat pemain
        if (NuklirConfig.cameraShake && wave > 1.0F && wave < destR) {
            Entity view = Minecraft.getMinecraft().renderViewEntity;
            if (view != null) {
                double dx = view.posX - e.posX, dz = view.posZ - e.posZ;
                double front = Math.abs(Math.sqrt(dx * dx + dz * dz) - wave);
                if (front < 45.0D) CameraShake.add((float) (0.30D * (1.0D - front / 45.0D)), 0.05F);
            }
        }
        if (NukeFX.amount() <= 0.0F) return;

        // --- 1. bola api: gumpalan menyala yang menggelembung
        if (age < 70) {
            float grow = Math.min(1.0F, age / (float) Math.max(1, (int) (fireR / NuklirConfig.fireballSpeed)));
            int n = NukeFX.count(age < 6 ? 48.0F : 13.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double b = Math.acos(2.0D * r.nextDouble() - 1.0D);
                double rad = fireR * grow * (0.55D + r.nextDouble() * 0.55D);
                double px = Math.sin(b) * Math.cos(a), py = Math.cos(b) * 0.8D, pz = Math.sin(b) * Math.sin(a);
                float hot = r.nextFloat();
                NukeFX.spawn(e.posX + px * rad, e.posY + fireR * 0.5D + py * rad, e.posZ + pz * rad,
                        px * 0.35D, 0.25D + py * 0.25D, pz * 0.35D,
                        fireR * 0.30F, fireR * 0.70F, 30 + r.nextInt(20),
                        1.0F, 0.88F, 0.55F, 1.0F, 0.32F + hot * 0.2F, 0.06F,
                        0.9F, 0.9F, 0.012F, true);
            }
        }

        double top = cloudTop(e, 0.0F);

        // --- 2. batang awan jamur: tiga lapis supaya pekat, tersedot ke poros
        if (age > 6 && age < CLOUD_RISE_TICKS + 700) {
            boolean young = age < CLOUD_RISE_TICKS;
            int n = NukeFX.count(young ? 13.0F : 4.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                int layer = i % 3;
                double rad = fireR * (layer == 0 ? 0.10D + r.nextDouble() * 0.22D
                        : layer == 1 ? 0.30D + r.nextDouble() * 0.28D : 0.55D + r.nextDouble() * 0.40D);
                double h = r.nextDouble() * top * 0.9D;
                boolean hot = h < fireR * 1.8D && age < 110;
                float grey = 0.30F + 0.22F * layer + r.nextFloat() * 0.1F;
                NukeFX.spawnSwirl(e.posX + Math.cos(a) * rad, e.posY + h, e.posZ + Math.sin(a) * rad,
                        Math.cos(a) * 0.05D, 0.85D + r.nextDouble() * 0.7D, Math.sin(a) * 0.05D,
                        fireR * (0.45F + 0.2F * layer), fireR * (0.85F + 0.3F * layer), 110 + r.nextInt(90),
                        hot ? 1.0F : grey + 0.16F, hot ? 0.55F : grey + 0.1F, hot ? 0.2F : grey,
                        grey * 0.78F, grey * 0.76F, grey * 0.74F,
                        hot ? 0.85F : 0.78F, 0.965F, 0.0F, hot,
                        e.posX, e.posZ, 0.03F);
            }
        }

        // --- 3. topi awan jamur: kubah terisi penuh + pinggiran menggulung + kerah di bawahnya
        if (age > 22) {
            float capGrow = Math.min(1.0F, (age - 22) / 220.0F);
            double capR = fireR * (1.2D + 2.3D * capGrow);
            boolean young = age < CLOUD_RISE_TICKS;
            int n = NukeFX.count(young ? 20.0F : 6.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                int kind = i % 4;
                if (kind == 3) {
                    // kerah: cincin lebar yang melebar di bawah topi
                    double rr = capR * (0.75D + r.nextDouble() * 0.6D);
                    float g = 0.30F + r.nextFloat() * 0.18F;
                    NukeFX.spawnSwirl(e.posX + Math.cos(a) * rr, e.posY + top - fireR * (1.0D + r.nextDouble() * 0.9D),
                            e.posZ + Math.sin(a) * rr, Math.cos(a) * 0.3D, 0.05D, Math.sin(a) * 0.3D,
                            fireR * 0.8F, fireR * 1.7F, 180 + r.nextInt(130),
                            g + 0.1F, g + 0.07F, g + 0.04F, g * 0.72F, g * 0.70F, g * 0.70F,
                            0.62F, 0.975F, 0.0F, false, e.posX, e.posZ, -0.008F);
                    continue;
                }
                // isi kubah: sebaran merata di dalam lingkaran, condong ke pinggir
                double u = r.nextDouble();
                double rr = capR * Math.sqrt(u) * (kind == 0 ? 0.75D : 1.1D);
                double hy = top + (r.nextDouble() - 0.30D) * fireR * (1.5D - 0.8D * (rr / capR));
                float dark = 0.36F + r.nextFloat() * 0.30F;
                NukeFX.spawnSwirl(e.posX + Math.cos(a) * rr, e.posY + hy, e.posZ + Math.sin(a) * rr,
                        Math.cos(a) * 0.30D, 0.20D + r.nextDouble() * 0.22D, Math.sin(a) * 0.30D,
                        fireR * 0.8F, fireR * 1.7F, 220 + r.nextInt(170),
                        dark + 0.20F, dark + 0.14F, dark + 0.02F, dark * 0.72F, dark * 0.70F, dark * 0.68F,
                        0.80F, 0.978F, 0.0015F, false,
                        e.posX, e.posZ, -0.014F);
            }
        }

        // --- 4. badai api yang menyapu tanah: dinding api tebal + ekor + kanopi asap + debu
        if (wave > 1.0F && wave < destR) {
            float power = 1.0F - wave / destR;
            int n = NukeFX.count(30.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                // dinding dibuat tebal: titik tersebar di pita selebar beberapa blok di belakang front
                double band = wave - r.nextDouble() * Math.max(6.0D, wave * 0.18D);
                double px = e.posX + Math.cos(a) * band;
                double pz = e.posZ + Math.sin(a) * band;
                int ix = MathHelper.floor_double(px), iz = MathHelper.floor_double(pz);
                if (!w.blockExists(ix, 64, iz)) continue;
                double gy = w.getHeightValue(ix, iz);
                float[] gc = groundColor(w, px, gy, pz);
                int kind = i % 5;
                if (kind <= 2) {
                    // lidah api, tinggi dan rapat
                    float sz = 2.6F + r.nextFloat() * 2.6F;
                    NukeFX.spawn(px, gy + r.nextDouble() * 7.0D, pz,
                            Math.cos(a) * 0.30D, 0.5D + r.nextDouble() * 0.8D, Math.sin(a) * 0.30D,
                            sz, sz * 3.2F, 36 + r.nextInt(28),
                            1.0F, 0.74F, 0.30F, 0.85F, 0.16F, 0.03F,
                            0.62F + 0.3F * power, 0.935F, 0.01F, true);
                } else if (kind == 3) {
                    // kanopi asap gelap yang menggulung di atas api
                    float g = 0.20F + r.nextFloat() * 0.16F;
                    NukeFX.spawn(px, gy + 5.0D + r.nextDouble() * 9.0D, pz,
                            Math.cos(a) * 0.22D, 0.35D + r.nextDouble() * 0.4D, Math.sin(a) * 0.22D,
                            4.0F + r.nextFloat() * 3.0F, 15.0F + r.nextFloat() * 9.0F, 95 + r.nextInt(70),
                            g + 0.1F, g + 0.06F, g + 0.02F, g * 0.8F, g * 0.8F, g * 0.8F,
                            0.62F, 0.965F, 0.0F, false);
                } else {
                    // debu tanah terangkat di kaki gelombang
                    NukeFX.spawn(px, gy + r.nextDouble() * 2.5D, pz,
                            Math.cos(a) * (0.55D + r.nextDouble() * 0.45D), 0.14D + r.nextDouble() * 0.32D,
                            Math.sin(a) * (0.55D + r.nextDouble() * 0.45D),
                            3.2F + r.nextFloat() * 2.4F, 12.0F + r.nextFloat() * 8.0F, 80 + r.nextInt(60),
                            gc[0] * 0.9F + 0.15F, gc[1] * 0.9F + 0.14F, gc[2] * 0.85F + 0.12F,
                            0.32F, 0.30F, 0.28F, 0.66F, 0.96F, 0.002F, false);
                }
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
