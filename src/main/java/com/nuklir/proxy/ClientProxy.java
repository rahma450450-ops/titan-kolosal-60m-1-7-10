package com.nuklir.proxy;

import java.util.Random;

import com.modfx.CameraShake;
import com.nuklir.NuklirConfig;
import com.nuklir.client.ClientNuke;
import com.nuklir.client.NukeClientEvents;
import com.nuklir.client.NukeClientState;
import com.nuklir.client.fx.NukeFX;
import com.nuklir.client.render.RenderNukeBlast;
import com.nuklir.client.render.RenderNukePrimed;
import com.nuklir.entity.EntityNukeBlast;
import com.nuklir.entity.EntityNukePrimed;
import com.nuklir.network.PacketNukeState;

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

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityNukeBlast.class, new RenderNukeBlast());
        RenderingRegistry.registerEntityRenderingHandler(EntityNukePrimed.class, new RenderNukePrimed());
        CameraShake.init();
        NukeClientEvents ev = new NukeClientEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
    }

    @Override
    public void onNukeState(PacketNukeState msg) {
        NukeClientState.receive(msg);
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

    /** Tinggi tanah; kalau chunk-nya tidak dimuat di client, pakai tinggi titik ledak. */
    private static double groundY(World w, double x, double z, double fallback) {
        int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
        if (!w.blockExists(ix, 64, iz)) return fallback;
        return w.getHeightValue(ix, iz);
    }

    /**
     * Setengah sudut busur lingkaran berjari-jari W (pusat ledakan) yang jaraknya ke pemain
     * paling jauh D. Dinding api 3 km kelilingnya ~19 km; partikel hanya dibuat di busur yang
     * memang bisa dilihat pemain, jadi dindingnya jauh lebih rapat dengan biaya yang sama.
     */
    private static double arcSpan(double dp, double w, double d) {
        if (w <= 0.0D) return 0.0D;
        if (dp < 1.0D) return w <= d ? Math.PI : 0.0D;
        double c = (dp * dp + w * w - d * d) / (2.0D * dp * w);
        if (c <= -1.0D) return Math.PI;
        if (c >= 1.0D) return 0.0D;
        return Math.acos(c);
    }

    /** Semua efek visual dan suara satu ledakan untuk satu tick. */
    public static void nukeTick(ClientNuke n) {
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        Entity view = mc.renderViewEntity;
        if (w == null || view == null) return;
        Random r = rand();
        int age = n.age;
        int fireR = n.cloudR(); // ukuran awan jamur
        int fb = n.visFire();    // ukuran bola api
        int destR = n.destroyR;
        float wave = n.wave;
        float q = n.sq();
        double vdx = view.posX - n.x, vdz = view.posZ - n.z;
        double viewDist = Math.sqrt(vdx * vdx + vdz * vdz);
        double dist3 = view.getDistance(n.x, n.y, n.z);

        // --- kilatan: cahaya sampai duluan
        if (!n.flashDone) {
            n.flashDone = true;
            NukeClientEvents.triggerFlash(n);
        }

        // --- dentuman + gelombang tekanan: datang telat sesuai kecepatan suara (3 km = ~9 detik)
        if (!n.boomPlayed && age >= dist3 / EntityNukeBlast.SOUND_BLOCKS_PER_TICK) {
            n.boomPlayed = true;
            double hear = Math.max(5000.0D, destR * 4.0D);
            if (dist3 < hear) {
                float f = (float) (1.0D - dist3 / hear);
                w.playSound(view.posX, view.posY, view.posZ, "random.explode", 0.45F + 0.55F * f, 0.16F + 0.14F * f, false);
                w.playSound(view.posX, view.posY, view.posZ, "ambient.weather.thunder", 0.5F + 0.5F * f, 0.42F, false);
                if (f > 0.35F) w.playSound(view.posX, view.posY, view.posZ, "random.explode", 1.0F, 0.32F, false);
                if (NuklirConfig.cameraShake) CameraShake.add(0.25F + 0.95F * f, 0.004F + 0.012F * (1.0F - f));
            }
        }

        // --- getaran + suara saat dinding api lewat dekat pemain
        if (wave > 1.0F && wave < destR) {
            double front = Math.abs(viewDist - wave);
            double band = 45.0D + destR * 0.012D;
            if (NuklirConfig.cameraShake && front < band) {
                CameraShake.add((float) (0.32D * (1.0D - front / band)), 0.05F);
            }
            if (front < 90.0D && age >= n.nextFireSound) {
                n.nextFireSound = age + 8;
                w.playSound(view.posX, view.posY, view.posZ, "fire.fire", (float) (1.0D - front / 90.0D), 0.55F, false);
            }
            if (front < 300.0D && age >= n.nextRumble) {
                n.nextRumble = age + 22 + r.nextInt(18);
                w.playSound(view.posX, view.posY, view.posZ, "random.explode",
                        0.15F + 0.55F * (float) (1.0D - front / 300.0D), 0.2F + r.nextFloat() * 0.1F, false);
            }
        }

        if (NukeFX.amount() <= 0.0F) return;
        NukeFX.groundPool = false;

        int rise = n.riseTicks();
        double top = n.cloudTop(0.0F);

        // --- 1. bola api: gumpalan menyala yang menggelembung
        int hold = n.fireballHold();
        if (age < hold + 90 * q) {
            float grow = Math.min(1.0F, age / (float) Math.max(1, (int) (fb / NuklirConfig.fireballSpeed)));
            // kubah putih duduk di tanah, lalu terangkat jadi kepala jamur yang masih menyala
            double lift = age <= hold ? 0.0D : Math.min(1.0D, (age - hold) / (150.0D * q));
            double cy = fb * 0.1D + (top - fb * 0.1D) * lift * lift * (3.0D - 2.0D * lift);
            boolean dome = age <= hold;
            int cnt = NukeFX.count(age < 6 ? 48.0F : (dome ? 14.0F : 9.0F) / q);
            for (int i = 0; i < cnt; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double b = Math.acos(2.0D * r.nextDouble() - 1.0D);
                double rad = fb * grow * (0.55D + r.nextDouble() * 0.55D);
                double px = Math.sin(b) * Math.cos(a), py = Math.cos(b) * 0.8D, pz = Math.sin(b) * Math.sin(a);
                if (dome) py = Math.abs(py) * 1.1D;
                float hot = r.nextFloat() * (float) (1.0D - lift * 0.6D);
                NukeFX.spawn(n.x + px * rad, n.y + cy + py * rad, n.z + pz * rad,
                        px * 0.35D * q, (0.25D + py * 0.25D) * q, pz * 0.35D * q,
                        fb * 0.30F, fb * 0.70F, (int) ((30 + r.nextInt(20)) * q),
                        1.0F, 0.88F, 0.55F, 1.0F, 0.32F + hot * 0.2F, 0.06F,
                        0.9F, 0.9F, 0.012F * q, true);
            }
        }

        // --- 2. batang awan jamur: tiga lapis supaya pekat, tersedot berputar ke poros
        if (age > 6 && age < rise + 700 * q) {
            boolean young = age < rise;
            int cnt = NukeFX.count((young ? 5.0F : 2.5F) / q);
            for (int i = 0; i < cnt; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                int layer = i % 3;
                double rad = fireR * (layer == 0 ? 0.10D + r.nextDouble() * 0.25D
                        : layer == 1 ? 0.35D + r.nextDouble() * 0.33D : 0.65D + r.nextDouble() * 0.45D);
                double h = r.nextDouble() * top * 0.9D;
                boolean hot = (h < fireR * 1.8D && age < 110 * q)
                        || (h > top - fireR * 2.2D && age < rise * 0.7F && layer == 0);
                float grey = 0.20F + 0.13F * layer + r.nextFloat() * 0.08F;
                NukeFX.spawnSwirl(n.x + Math.cos(a) * rad, n.y + h, n.z + Math.sin(a) * rad,
                        Math.cos(a) * 0.05D * q, (0.85D + r.nextDouble() * 0.7D) * q, Math.sin(a) * 0.05D * q,
                        fireR * (0.45F + 0.2F * layer), fireR * (0.85F + 0.3F * layer), (int) ((110 + r.nextInt(90)) * q),
                        hot ? 1.0F : grey + 0.12F, hot ? 0.55F : grey + 0.06F, hot ? 0.2F : grey,
                        grey * 0.80F, grey * 0.74F, grey * 0.68F,
                        hot ? 0.85F : 0.80F, 0.965F, 0.0F, hot,
                        n.x, n.z, 0.03F * q);
            }
        }

        // --- 3. topi awan jamur: kubah terisi penuh + pinggiran menggulung + kerah di bawahnya
        if (age > 22 * q) {
            float capGrow = Math.min(1.0F, (age - 22 * q) / (220.0F * q));
            double capR = fireR * (1.2D + 2.3D * capGrow);
            boolean young = age < rise;
            int cnt = NukeFX.count((young ? 7.0F : 4.0F) / q);
            for (int i = 0; i < cnt; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                int kind = i % 4;
                if (kind == 3) {
                    // kerah: cincin lebar yang melebar di bawah topi
                    double rr = capR * (0.75D + r.nextDouble() * 0.6D);
                    float g = 0.30F + r.nextFloat() * 0.18F;
                    NukeFX.spawnSwirl(n.x + Math.cos(a) * rr, n.y + top - fireR * (1.0D + r.nextDouble() * 0.9D),
                            n.z + Math.sin(a) * rr, Math.cos(a) * 0.3D * q, 0.05D * q, Math.sin(a) * 0.3D * q,
                            fireR * 0.8F, fireR * 1.7F, (int) ((180 + r.nextInt(130)) * q),
                            g + 0.1F, g + 0.07F, g + 0.04F, g * 0.72F, g * 0.70F, g * 0.70F,
                            0.66F, 0.975F, 0.0F, false, n.x, n.z, -0.0010F * q);
                    continue;
                }
                // isi kubah: sebaran merata di dalam lingkaran, condong ke pinggir
                double u = r.nextDouble();
                double rr = capR * Math.sqrt(u) * (kind == 0 ? 0.75D : 1.1D);
                double hy = top + (r.nextDouble() - 0.40D) * fireR * (1.2D - 0.7D * (rr / capR));
                double cx = n.x + Math.cos(a) * rr, cz = n.z + Math.sin(a) * rr;
                // makin tua makin sedikit api di dalam topi (sesuai video: kuning -> oranye -> coklat gelap)
                float fire = Math.max(0.0F, 1.0F - age / (rise * 0.75F));
                if (r.nextFloat() < fire) {
                    float hot = r.nextFloat();
                    NukeFX.spawnSwirl(cx, n.y + hy, cz,
                            Math.cos(a) * 0.30D * q, (0.06D + r.nextDouble() * 0.10D) * q, Math.sin(a) * 0.30D * q,
                            fireR * 0.7F, fireR * 1.4F, (int) ((70 + r.nextInt(60)) * q),
                            1.0F, 0.80F - 0.2F * hot, 0.42F - 0.3F * hot, 0.62F, 0.16F, 0.03F,
                            0.85F, 0.978F, 0.0F, true, n.x, n.z, -0.0016F * q);
                    continue;
                }
                float dark = 0.16F + r.nextFloat() * 0.22F;
                NukeFX.spawnSwirl(cx, n.y + hy, cz,
                        Math.cos(a) * 0.30D * q, (0.06D + r.nextDouble() * 0.10D) * q, Math.sin(a) * 0.30D * q,
                        fireR * 0.8F, fireR * 1.7F, (int) ((140 + r.nextInt(110)) * q),
                        dark + 0.22F, dark + 0.12F, dark + 0.04F, dark * 0.80F, dark * 0.72F, dark * 0.66F,
                        0.88F, 0.978F, 0.0F, false,
                        n.x, n.z, -0.0016F * q);
            }
        }

        // --- 3b. bara menyala di dalam topi gelap
        if (age > rise * 0.35F && age < rise * 2.6F) {
            double capR = fireR * (1.2D + 2.3D * Math.min(1.0F, (age - 22 * q) / (220.0F * q)));
            float fade = 1.0F - (age - rise * 0.35F) / (rise * 2.25F);
            int cnt = NukeFX.count(3.0F * fade / q);
            for (int i = 0; i < cnt; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rr = capR * Math.sqrt(r.nextDouble()) * 0.85D;
                double hy = top + (r.nextDouble() - 0.45D) * fireR * 0.9D;
                float hot = r.nextFloat();
                NukeFX.spawnSwirl(n.x + Math.cos(a) * rr, n.y + hy, n.z + Math.sin(a) * rr,
                        Math.cos(a) * 0.12D * q, 0.04D * q, Math.sin(a) * 0.12D * q,
                        fireR * 0.22F, fireR * (0.45F + 0.3F * hot), (int) ((40 + r.nextInt(50)) * q),
                        1.0F, 0.62F + 0.25F * hot, 0.18F + 0.2F * hot, 0.55F, 0.10F, 0.02F,
                        0.75F * (0.4F + 0.6F * fade), 0.97F, 0.0F, true, n.x, n.z, -0.0016F * q);
            }
        }

        // --- 4. base surge: rok debu tebal yang menggelinding keluar di kaki batang jamur
        if (age > 8 && age < rise * 1.6F) {
            boolean young = age < rise;
            double surgeR = fireR * (0.8D + 2.6D * Math.min(1.0D, age / (rise * 0.8D)));
            int cnt = NukeFX.count((young ? 3.0F : 1.0F) / q);
            for (int i = 0; i < cnt; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rr = surgeR * (0.65D + r.nextDouble() * 0.45D);
                double px = n.x + Math.cos(a) * rr, pz = n.z + Math.sin(a) * rr;
                float g = 0.34F + r.nextFloat() * 0.14F;
                boolean glowEdge = age < hold + 20 * q && r.nextInt(3) == 0;
                NukeFX.spawn(px, n.y + r.nextDouble() * fireR * 0.45D, pz,
                        Math.cos(a) * 0.35D * q, (0.02D + r.nextDouble() * 0.05D) * q, Math.sin(a) * 0.35D * q,
                        fireR * 0.45F, fireR * 1.25F, (int) ((160 + r.nextInt(120)) * q),
                        glowEdge ? 0.95F : g + 0.16F, glowEdge ? 0.45F : g + 0.09F, glowEdge ? 0.15F : g + 0.02F,
                        g * 0.84F, g * 0.78F, g * 0.72F,
                        0.72F, 0.975F, 0.0008F * q, false);
            }
        }

        // --- 5. badai api yang menyapu tanah: hanya di busur yang terlihat pemain
        if (wave > 1.0F && wave < destR) {
            NukeFX.groundPool = true;
            float power = 1.0F - wave / destR;
            double ang0 = Math.atan2(vdz, vdx);
            double nearSpan = arcSpan(viewDist, wave, 200.0D);
            if (nearSpan > 0.0D) {
                int cnt = NukeFX.count(48.0F);
                double depth = Math.min(40.0D, Math.max(8.0D, wave * 0.18D));
                for (int i = 0; i < cnt; i++) {
                    double a = ang0 + (r.nextDouble() * 2.0D - 1.0D) * nearSpan;
                    // dinding dibuat tebal: titik tersebar di pita beberapa blok di belakang front
                    double band = wave - r.nextDouble() * depth;
                    double px = n.x + Math.cos(a) * band;
                    double pz = n.z + Math.sin(a) * band;
                    int ix = MathHelper.floor_double(px), iz = MathHelper.floor_double(pz);
                    if (!w.blockExists(ix, 64, iz)) continue;
                    double gy = w.getHeightValue(ix, iz);
                    double ca = Math.cos(a), sa = Math.sin(a);
                    int kind = i % 6;
                    if (kind <= 2) {
                        // lidah api rapat setinggi rumah
                        float sz = 3.5F + r.nextFloat() * 4.5F;
                        NukeFX.spawn(px, gy + r.nextDouble() * 12.0D, pz,
                                ca * 0.30D, 0.6D + r.nextDouble() * 0.9D, sa * 0.30D,
                                sz, sz * 3.2F, 40 + r.nextInt(30),
                                1.0F, 0.74F, 0.30F, 0.85F, 0.16F, 0.03F,
                                0.66F + 0.3F * power, 0.935F, 0.01F, true);
                    } else if (kind == 3) {
                        // pilar api tinggi yang menjulang dari dinding
                        float sz = 6.0F + r.nextFloat() * 4.0F;
                        NukeFX.spawn(px, gy + 10.0D + r.nextDouble() * 15.0D, pz,
                                ca * 0.2D, 0.9D + r.nextDouble() * 0.8D, sa * 0.2D,
                                sz, sz * 3.0F, 45 + r.nextInt(30),
                                1.0F, 0.66F, 0.22F, 0.75F, 0.12F, 0.02F,
                                0.55F + 0.3F * power, 0.94F, 0.012F, true);
                    } else if (kind == 4) {
                        // kanopi asap hitam pekat yang menggulung di atas api
                        float g = 0.16F + r.nextFloat() * 0.14F;
                        NukeFX.spawn(px, gy + 8.0D + r.nextDouble() * 24.0D, pz,
                                ca * 0.22D, 0.35D + r.nextDouble() * 0.45D, sa * 0.22D,
                                6.0F + r.nextFloat() * 5.0F, 24.0F + r.nextFloat() * 16.0F, 110 + r.nextInt(70),
                                g + 0.1F, g + 0.06F, g + 0.02F, g * 0.8F, g * 0.8F, g * 0.8F,
                                0.70F, 0.965F, 0.0F, false);
                    } else {
                        // debu tanah terangkat di kaki gelombang
                        float[] gc = groundColor(w, px, gy, pz);
                        NukeFX.spawn(px, gy + r.nextDouble() * 3.0D, pz,
                                ca * (0.55D + r.nextDouble() * 0.45D), 0.14D + r.nextDouble() * 0.32D,
                                sa * (0.55D + r.nextDouble() * 0.45D),
                                4.0F + r.nextFloat() * 3.0F, 15.0F + r.nextFloat() * 10.0F, 85 + r.nextInt(60),
                                gc[0] * 0.9F + 0.15F, gc[1] * 0.9F + 0.14F, gc[2] * 0.85F + 0.12F,
                                0.32F, 0.30F, 0.28F, 0.68F, 0.96F, 0.002F, false);
                    }
                }
            }

            // jauh: dinding api raksasa di cakrawala, kelihatan mendekat dari kilometer jauhnya
            if (wave > 220.0F) {
                double farSpan = arcSpan(viewDist, wave, 2600.0D);
                if (farSpan > nearSpan) {
                    int cnt = NukeFX.count(10.0F);
                    for (int i = 0; i < cnt; i++) {
                        double off = nearSpan + r.nextDouble() * (farSpan - nearSpan);
                        double a = ang0 + (r.nextBoolean() ? off : -off);
                        double band = wave - r.nextDouble() * 30.0D;
                        double px = n.x + Math.cos(a) * band, pz = n.z + Math.sin(a) * band;
                        double gy = groundY(w, px, pz, n.y);
                        if (i % 2 == 0) {
                            float sz = 20.0F + r.nextFloat() * 20.0F;
                            NukeFX.spawn(px, gy + 10.0D + r.nextDouble() * 30.0D, pz,
                                    0.0D, 0.8D + r.nextDouble() * 0.6D, 0.0D,
                                    sz, sz * 2.4F, 60 + r.nextInt(30),
                                    1.0F, 0.62F, 0.22F, 0.8F, 0.14F, 0.03F,
                                    0.55F + 0.3F * power, 0.95F, 0.01F, true);
                        } else {
                            float g = 0.16F + r.nextFloat() * 0.12F;
                            NukeFX.spawn(px, gy + 30.0D + r.nextDouble() * 90.0D, pz,
                                    0.0D, 0.4D + r.nextDouble() * 0.4D, 0.0D,
                                    40.0F + r.nextFloat() * 30.0F, 120.0F + r.nextFloat() * 60.0F, 150 + r.nextInt(70),
                                    g + 0.08F, g + 0.05F, g + 0.02F, g * 0.8F, g * 0.8F, g * 0.8F,
                                    0.58F, 0.97F, 0.0F, false);
                        }
                    }
                }
            }
            NukeFX.groundPool = false;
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
