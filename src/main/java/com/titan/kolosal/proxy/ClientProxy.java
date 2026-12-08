package com.titan.kolosal.proxy;

import java.util.Random;

import com.titan.kolosal.TitanConfig;
import com.titan.kolosal.client.ClientEvents;
import com.titan.kolosal.client.fx.TitanFX;
import com.modfx.CameraShake;
import com.titan.kolosal.client.model.ModelTitanKolosal;
import com.titan.kolosal.client.model.ModelTitanRodReis;
import com.titan.kolosal.client.render.RenderTitanKolosal;
import com.titan.kolosal.client.render.RenderTitanRodReis;
import com.titan.kolosal.entity.EntityTitanKolosal;
import com.titan.kolosal.entity.EntityTitanRodReis;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {

    @Override
    public void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityTitanKolosal.class, new RenderTitanKolosal(new ModelTitanKolosal()));
        RenderingRegistry.registerEntityRenderingHandler(EntityTitanRodReis.class, new RenderTitanRodReis(new ModelTitanRodReis()));
        RenderingRegistry.registerEntityRenderingHandler(com.titan.kolosal.entity.EntityTitanYmir.class,
                new RenderTitanKolosal(new com.titan.kolosal.client.model.ModelTitanYmir(), "titan_ymir"));
        CameraShake.init();
        ClientEvents ev = new ClientEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
    }

    private static Random rand() {
        return TitanFX.RAND;
    }

    /** Uap panas: putih kekuningan, naik cepat, sesekali bara kecil menyala di intinya. */
    private static void hotSteam(double x, double y, double z, double mx, double my, double mz, float size, int life) {
        Random r = rand();
        float c = 0.88F + r.nextFloat() * 0.12F;
        TitanFX.spawn(x, y, z, mx, my, mz, size, size * 2.8F, life, c, c * 0.93F, c * 0.84F, 0.62F, 0.92F, 0.022F, false);
        if (r.nextInt(3) == 0) {
            TitanFX.spawn(x, y, z, mx * 0.5D, my * 0.7D, mz * 0.5D, size * 0.45F, size * 0.9F, life / 3,
                    1.0F, 0.55F, 0.18F, 0.5F, 0.9F, 0.01F, true);
        }
    }

    /** Getaran tiap langkah. Lebih lembut kalau kita sendiri yang jadi titannya. */
    private static void stepShake(net.minecraft.entity.Entity titan, double x, double y, double z, float strength, double range) {
        if (!TitanConfig.stepShake) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.thePlayer != null && mc.thePlayer.ridingEntity == titan) strength *= 0.45F;
        CameraShake.addAt(x, y, z, strength, range, 0.045F);
    }

    /** Titik acak di permukaan salah satu bagian tubuh. */
    private static double[] randomBodyPoint(EntityTitanKolosal t) {
        AxisAlignedBB[] parts = t.getPartBoxes();
        AxisAlignedBB b = parts[rand().nextInt(parts.length)];
        Random r = rand();
        return new double[] { b.minX + (b.maxX - b.minX) * r.nextDouble(), b.minY + (b.maxY - b.minY) * r.nextDouble(),
                b.minZ + (b.maxZ - b.minZ) * r.nextDouble() };
    }

    @Override
    public void titanClientTick(EntityTitanKolosal t) {
        Random r = rand();
        if (t.deathTime > 0) {
            deathTick(t);
            return;
        }
        float g = t.getGrowth(0.0F);
        int grow = t.getGrowthTicks();
        if (grow >= EntityTitanKolosal.BLAST_TICK && grow < EntityTitanKolosal.TRANSFORM_TIME) {
            // tubuh terbentuk di tengah uap tebal
            int n = TitanFX.count(7.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rad = 3.0D + r.nextDouble() * 10.0D * g;
                double h = r.nextDouble() * 60.0D * g;
                TitanFX.steam(t.posX + Math.cos(a) * rad, t.posY + h, t.posZ + Math.sin(a) * rad,
                        Math.cos(a) * 0.15D, 0.25D + r.nextDouble() * 0.3D, Math.sin(a) * 0.15D, 2.5F + 3.0F * g, 40 + r.nextInt(30));
            }
            if (r.nextInt(2) == 0 && TitanFX.amount() > 0.0F) {
                double h = r.nextDouble() * 50.0D * g;
                TitanFX.spawn(t.posX + (r.nextDouble() - 0.5D) * 6.0D, t.posY + h, t.posZ + (r.nextDouble() - 0.5D) * 6.0D,
                        0.0D, 0.2D, 0.0D, 3.0F, 6.0F, 18, 1.0F, 0.5F + r.nextFloat() * 0.2F, 0.15F, 0.7F, 0.95F, 0.0F, true);
            }
            return;
        }

        if (t.isSteaming()) {
            int n = TitanFX.count(4.0F);
            for (int i = 0; i < n; i++) {
                double[] p = randomBodyPoint(t);
                double dx = p[0] - t.posX, dz = p[2] - t.posZ;
                double d = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
                TitanFX.steam(p[0], p[1], p[2], dx / d * 0.45D, 0.12D + r.nextDouble() * 0.2D, dz / d * 0.45D,
                        2.5F + r.nextFloat() * 2.0F, 35 + r.nextInt(25));
            }
        } else if (t.ticksExisted % 3 == 0) {
            // uap tipis terus-menerus dari tengkuk & bahu (ciri khas titan kolosal)
            int n = TitanFX.count(1.0F);
            for (int i = 0; i < n; i++) {
                AxisAlignedBB[] parts = t.getPartBoxes();
                AxisAlignedBB b = parts[r.nextInt(3) == 0 ? EntityTitanKolosal.PART_NAPE : 2 + r.nextInt(4)];
                double x = b.minX + (b.maxX - b.minX) * r.nextDouble();
                double z = b.minZ + (b.maxZ - b.minZ) * r.nextDouble();
                TitanFX.steam(x, b.maxY - 1.0D, z, 0.0D, 0.15D + r.nextDouble() * 0.1D, 0.0D, 1.5F + r.nextFloat(), 40 + r.nextInt(20));
            }
        }
    }

    private void deathTick(EntityTitanKolosal t) {
        Random r = rand();
        float f = Math.min(1.0F, t.deathTime / (float) EntityTitanKolosal.FALL_TIME);
        float angle = f * f * (float) Math.PI * 0.5F;
        double yaw = Math.toRadians(t.renderYawOffset);
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        double sa = Math.sin(angle), ca = Math.cos(angle);
        int n = TitanFX.count(6.0F);
        for (int i = 0; i < n; i++) {
            double along = r.nextDouble() * 58.0D;
            double side = (r.nextDouble() - 0.5D) * 8.0D;
            double x = t.posX + rx * sa * along - rz * side;
            double z = t.posZ + rz * sa * along + rx * side;
            double y = t.posY + ca * along + 1.0D;
            TitanFX.steam(x, y, z, (r.nextDouble() - 0.5D) * 0.2D, 0.3D + r.nextDouble() * 0.4D, (r.nextDouble() - 0.5D) * 0.2D,
                    3.0F + r.nextFloat() * 2.5F, 45 + r.nextInt(30));
        }
        if (t.deathTime == EntityTitanKolosal.FALL_TIME) {
            // tubuh menghantam tanah: debu sepanjang badan
            int m = TitanFX.count(70.0F);
            int[] c = groundColor(t.worldObj, t.posX + rx * 25.0D, t.posY, t.posZ + rz * 25.0D);
            for (int i = 0; i < m; i++) {
                double along = r.nextDouble() * 60.0D;
                double a = r.nextDouble() * Math.PI * 2.0D;
                double x = t.posX + rx * along, z = t.posZ + rz * along;
                dust(x, t.posY + 0.5D, z, Math.cos(a) * 0.8D, 0.15D + r.nextDouble() * 0.3D, Math.sin(a) * 0.8D, c, 4.0F);
            }
        }
    }

    private static int[] groundColor(World w, double x, double y, double z) {
        int ix = MathHelper.floor_double(x), iy = MathHelper.floor_double(y) - 1, iz = MathHelper.floor_double(z);
        Block b = w.getBlock(ix, iy, iz);
        int rgb = 0x8a7a66;
        if (b != null) {
            MapColor mc = b.getMapColor(w.getBlockMetadata(ix, iy, iz));
            if (mc != null && mc.colorValue != 0) rgb = mc.colorValue;
        }
        return new int[] { (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255 };
    }

    private static void dust(double x, double y, double z, double mx, double my, double mz, int[] c, float size) {
        Random r = rand();
        float k = (0.7F + r.nextFloat() * 0.25F) / 255.0F;
        // campur dengan abu-abu supaya terlihat seperti debu
        float cr = (c[0] * 0.6F + 150.0F * 0.4F) * k, cg = (c[1] * 0.6F + 140.0F * 0.4F) * k, cb = (c[2] * 0.6F + 125.0F * 0.4F) * k;
        TitanFX.spawn(x, y, z, mx, my, mz, size, size * 2.6F, 40 + r.nextInt(30), cr, cg, cb, 0.6F, 0.9F, 0.004F, false);
    }

    @Override
    public void onTitanEvent(EntityTitanKolosal t, byte id) {
        Random r = rand();
        switch (id) {
        case EntityTitanKolosal.EV_BLAST:
            transformBlast(t);
            break;
        case EntityTitanKolosal.EV_STOMP_L:
        case EntityTitanKolosal.EV_STOMP_R: {
            double[] f = t.getFootPos(id == EntityTitanKolosal.EV_STOMP_L);
            stepShake(t, f[0], f[1], f[2], 0.42F, 150.0D);
            // uap panas mengepul dari telapak kaki yang baru menghantam tanah
            int hs = TitanFX.count(12.0F);
            for (int i = 0; i < hs; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rr = 1.0D + r.nextDouble() * 3.5D;
                hotSteam(f[0] + Math.cos(a) * rr, f[1] + 0.5D + r.nextDouble() * 3.0D, f[2] + Math.sin(a) * rr,
                        Math.cos(a) * 0.12D, 0.32D + r.nextDouble() * 0.3D, Math.sin(a) * 0.12D,
                        1.6F + r.nextFloat() * 1.4F, 40 + r.nextInt(25));
            }
            int[] c = groundColor(t.worldObj, f[0], f[1], f[2]);
            int n = TitanFX.count(14.0F);
            for (int i = 0; i < n; i++) {
                double a = (i / (double) Math.max(1, n)) * Math.PI * 2.0D + r.nextDouble() * 0.3D;
                double sp = 0.5D + r.nextDouble() * 0.35D;
                dust(f[0] + Math.cos(a) * 2.5D, f[1] + 0.3D, f[2] + Math.sin(a) * 2.5D, Math.cos(a) * sp, 0.05D + r.nextDouble() * 0.12D,
                        Math.sin(a) * sp, c, 1.6F + r.nextFloat());
            }
            break;
        }
        case EntityTitanKolosal.EV_SWING_HIT: {
            double yaw = Math.toRadians(t.renderYawOffset);
            double hx = t.posX - Math.sin(yaw) * 11.0D, hz = t.posZ + Math.cos(yaw) * 11.0D;
            int n = TitanFX.count(10.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                TitanFX.steam(hx, t.posY + 4.0D + r.nextDouble() * 20.0D, hz, Math.cos(a) * 0.6D, (r.nextDouble() - 0.3D) * 0.3D,
                        Math.sin(a) * 0.6D, 1.8F, 25 + r.nextInt(15));
            }
            break;
        }
        case EntityTitanKolosal.EV_STEAM: {
            int n = TitanFX.count(40.0F);
            for (int i = 0; i < n; i++) {
                double[] p = randomBodyPoint(t);
                double dx = p[0] - t.posX, dz = p[2] - t.posZ;
                double d = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
                TitanFX.steam(p[0], p[1], p[2], dx / d * 0.9D, 0.2D, dz / d * 0.9D, 3.0F + r.nextFloat() * 2.0F, 40 + r.nextInt(20));
            }
            break;
        }
        default:
            break;
        }
    }

    /** LEDAKAN TRANSFORMASI: petir, bola api, kolom api, awan jamur, dan gelombang kejut. */
    private void transformBlast(EntityTitanKolosal t) {
        Random r = rand();
        World w = t.worldObj;
        double x = t.posX, y = t.posY, z = t.posZ;

        if (TitanConfig.explosionLightning) {
            w.addWeatherEffect(new EntityLightningBolt(w, x, y, z));
            w.addWeatherEffect(new EntityLightningBolt(w, x + (r.nextDouble() - 0.5D) * 6.0D, y, z + (r.nextDouble() - 0.5D) * 6.0D));
        }

        // bola api inti (additive glow)
        int n = TitanFX.count(45.0F);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D, b = (r.nextDouble() - 0.3D) * Math.PI;
            double sp = 0.4D + r.nextDouble() * 1.0D;
            double vx = Math.cos(a) * Math.cos(b) * sp, vy = Math.abs(Math.sin(b)) * sp + 0.2D, vz = Math.sin(a) * Math.cos(b) * sp;
            float hot = r.nextFloat();
            TitanFX.spawn(x, y + 3.0D, z, vx, vy, vz, 3.0F + r.nextFloat() * 2.0F, 10.0F + r.nextFloat() * 6.0F, 22 + r.nextInt(18),
                    1.0F, 0.45F + hot * 0.45F, 0.1F + hot * 0.25F, 0.9F, 0.88F, 0.01F, true);
        }
        // kolom api naik + kepala awan jamur
        n = TitanFX.count(30.0F);
        for (int i = 0; i < n; i++) {
            double ox = (r.nextDouble() - 0.5D) * 5.0D, oz = (r.nextDouble() - 0.5D) * 5.0D;
            TitanFX.spawn(x + ox, y + r.nextDouble() * 8.0D, z + oz, ox * 0.02D, 1.3D + r.nextDouble() * 0.9D, oz * 0.02D,
                    3.0F, 7.0F, 30 + r.nextInt(10), 1.0F, 0.55F, 0.15F, 0.75F, 0.94F, 0.0F, true);
        }
        n = TitanFX.count(36.0F);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double sp = 0.3D + r.nextDouble() * 0.5D;
            float c = 0.35F + r.nextFloat() * 0.25F;
            TitanFX.spawn(x + Math.cos(a) * 4.0D, y + 32.0D + r.nextDouble() * 8.0D, z + Math.sin(a) * 4.0D, Math.cos(a) * sp,
                    0.25D + r.nextDouble() * 0.2D, Math.sin(a) * sp, 6.0F, 15.0F, 80 + r.nextInt(40), c, c * 0.95F, c * 0.9F, 0.7F,
                    0.95F, 0.0F, false);
        }
        // asap gelap tebal di pusat
        n = TitanFX.count(40.0F);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = r.nextDouble() * 6.0D;
            float c = 0.22F + r.nextFloat() * 0.2F;
            TitanFX.spawn(x + Math.cos(a) * rad, y + r.nextDouble() * 20.0D, z + Math.sin(a) * rad, Math.cos(a) * 0.3D,
                    0.3D + r.nextDouble() * 0.5D, Math.sin(a) * 0.3D, 5.0F, 13.0F, 70 + r.nextInt(40), c, c, c, 0.75F, 0.95F, 0.003F, false);
        }
        // gelombang kejut melingkar
        int[] gc = groundColor(w, x, y, z);
        n = TitanFX.count(72.0F);
        for (int i = 0; i < n; i++) {
            double a = (i / (double) Math.max(1, n)) * Math.PI * 2.0D;
            double sp = 1.5D + r.nextDouble() * 0.6D;
            dust(x + Math.cos(a) * 3.0D, y + 0.5D + r.nextDouble(), z + Math.sin(a) * 3.0D, Math.cos(a) * sp, 0.03D, Math.sin(a) * sp, gc,
                    2.5F + r.nextFloat() * 1.5F);
        }
    }

    // ------------------------------------------------------------------ Titan Rod Reis

    @Override
    public void rodReisClientTick(EntityTitanRodReis t) {
        Random r = rand();
        if (TitanFX.amount() <= 0.0F) return;
        AxisAlignedBB[] parts = t.getPartBoxes();

        if (t.deathTime > 0) {
            int n = TitanFX.count(7.0F);
            for (int i = 0; i < n; i++) {
                AxisAlignedBB b = parts[r.nextInt(parts.length)];
                TitanFX.steam(b.minX + (b.maxX - b.minX) * r.nextDouble(), b.maxY,
                        b.minZ + (b.maxZ - b.minZ) * r.nextDouble(),
                        (r.nextDouble() - 0.5D) * 0.2D, 0.3D + r.nextDouble() * 0.35D, (r.nextDouble() - 0.5D) * 0.2D,
                        3.5F + r.nextFloat() * 2.5F, 50 + r.nextInt(30));
            }
            return;
        }

        // uap terus-menerus dari seluruh punggung, lebih deras kalau terluka atau sedang berdiri
        int n = TitanFX.count(t.isSteaming() ? 5.0F : 2.0F);
        for (int i = 0; i < n; i++) {
            AxisAlignedBB b = parts[r.nextInt(parts.length)];
            TitanFX.steam(b.minX + (b.maxX - b.minX) * r.nextDouble(), b.maxY - 1.0D,
                    b.minZ + (b.maxZ - b.minZ) * r.nextDouble(),
                    0.0D, 0.18D + r.nextDouble() * 0.18D, 0.0D, 2.2F + r.nextFloat() * 1.8F, 45 + r.nextInt(25));
        }

        // udara di sekitar kulitnya mendidih: uap naik dari tanah di sekeliling badan
        AxisAlignedBB body = t.bodyBounds();
        double ring = Math.min(10.0D, TitanConfig.rodReisHeatRadius * 0.4D);
        int hn = TitanFX.count(3.0F);
        for (int i = 0; i < hn; i++) {
            double x = body.minX - ring + r.nextDouble() * (body.maxX - body.minX + ring * 2.0D);
            double z = body.minZ - ring + r.nextDouble() * (body.maxZ - body.minZ + ring * 2.0D);
            int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
            if (!t.worldObj.blockExists(ix, 64, iz)) continue;
            double gy = t.worldObj.getHeightValue(ix, iz);
            hotSteam(x, gy + 0.3D, z, 0.0D, 0.22D + r.nextDouble() * 0.2D, 0.0D, 1.4F + r.nextFloat() * 1.2F, 35 + r.nextInt(20));
        }

        // uap panas keluar dari mulut
        if (t.getJawOpen(0.0F) > 0.3F) {
            double[] m = t.getMouthPos();
            int k = TitanFX.count(4.0F);
            for (int i = 0; i < k; i++) {
                TitanFX.steam(m[0], m[1], m[2], (r.nextDouble() - 0.5D) * 0.5D, 0.15D, (r.nextDouble() - 0.5D) * 0.5D,
                        2.0F + r.nextFloat() * 1.5F, 30 + r.nextInt(20));
            }
        }

        // berdiri setinggi 120 m terasa sampai ke tanah
        if (t.standFactor() > 0.05F) {
            CameraShake.addAt(t.posX, t.posY, t.posZ, 0.18F * t.standFactor(), 140.0D, 0.06F);
        }
    }

    private static boolean rodReisLeft;

    @Override
    public void onRodReisEvent(EntityTitanRodReis t, byte id) {
        Random r = rand();
        if (id == EntityTitanRodReis.EV_SLAM) {
            double yaw = Math.toRadians(t.renderYawOffset);
            double cx = t.posX - Math.sin(yaw) * 26.0D;
            double cz = t.posZ + Math.cos(yaw) * 26.0D;
            CameraShake.addAt(cx, t.posY, cz, 1.0F, 220.0D, 0.022F);
            if (TitanFX.amount() <= 0.0F) return;
            int[] c = groundColor(t.worldObj, cx, t.posY, cz);
            int n = TitanFX.count(90.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double sp = 0.8D + r.nextDouble() * 1.1D;
                dust(cx + Math.cos(a) * 4.0D, t.posY + 0.5D + r.nextDouble() * 2.0D, cz + Math.sin(a) * 4.0D,
                        Math.cos(a) * sp, 0.1D + r.nextDouble() * 0.3D, Math.sin(a) * sp, c, 3.5F + r.nextFloat() * 2.5F);
            }
            int m = TitanFX.count(30.0F);
            for (int i = 0; i < m; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                TitanFX.steam(cx + Math.cos(a) * (2.0D + r.nextDouble() * 12.0D), t.posY + r.nextDouble() * 10.0D,
                        cz + Math.sin(a) * (2.0D + r.nextDouble() * 12.0D),
                        Math.cos(a) * 0.4D, 0.45D, Math.sin(a) * 0.4D, 4.0F + r.nextFloat() * 3.0F, 55 + r.nextInt(35));
            }
        } else if (id == EntityTitanRodReis.EV_DRAG) {
            // tiap tarikan = satu langkah tangan, bergantian kiri dan kanan
            rodReisLeft = !rodReisLeft;
            AxisAlignedBB arm = t.getPartBoxes()[rodReisLeft ? 8 : 7];
            double hx = (arm.minX + arm.maxX) * 0.5D, hz = (arm.minZ + arm.maxZ) * 0.5D, hy = t.posY;
            stepShake(t, hx, hy, hz, 0.36F, 170.0D);
            if (TitanFX.amount() <= 0.0F) return;
            int hs = TitanFX.count(18.0F);
            for (int i = 0; i < hs; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rr = 1.5D + r.nextDouble() * 6.0D;
                hotSteam(hx + Math.cos(a) * rr, hy + 0.5D + r.nextDouble() * 4.0D, hz + Math.sin(a) * rr,
                        Math.cos(a) * 0.15D, 0.35D + r.nextDouble() * 0.35D, Math.sin(a) * 0.15D,
                        2.2F + r.nextFloat() * 2.0F, 45 + r.nextInt(30));
            }
            int[] c = groundColor(t.worldObj, t.posX, t.posY, t.posZ);
            int n = TitanFX.count(16.0F);
            double yaw = Math.toRadians(t.renderYawOffset);
            for (int i = 0; i < n; i++) {
                double fwd = r.nextDouble() * 60.0D;
                double side = (r.nextDouble() - 0.5D) * 26.0D;
                double x = t.posX - Math.sin(yaw) * fwd + Math.cos(yaw) * side;
                double z = t.posZ + Math.cos(yaw) * fwd + Math.sin(yaw) * side;
                dust(x, t.posY + 0.4D, z, (r.nextDouble() - 0.5D) * 0.4D, 0.06D + r.nextDouble() * 0.12D,
                        (r.nextDouble() - 0.5D) * 0.4D, c, 1.8F + r.nextFloat() * 1.4F);
            }
        } else if (id == EntityTitanRodReis.EV_RISE) {
            CameraShake.addAt(t.posX, t.posY, t.posZ, 0.45F, 180.0D, 0.012F);
        } else if (id == EntityTitanRodReis.EV_BITE) {
            if (TitanFX.amount() <= 0.0F) return;
            double[] m = t.getMouthPos();
            int n = TitanFX.count(12.0F);
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                TitanFX.steam(m[0], m[1], m[2], Math.cos(a) * 0.7D, 0.2D, Math.sin(a) * 0.7D,
                        2.2F, 25 + r.nextInt(15));
            }
        }
    }
}
