package com.nuklir.client.fx;

import java.util.ArrayList;
import java.util.Random;

import org.lwjgl.opengl.GL11;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;
import com.nuklir.client.FarClip;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

/**
 * Mesin partikel untuk awan jamur dan gelombang api.
 *
 * Ringan karena: semua partikel digambar dalam dua batch (satu normal, satu additive),
 * satu bind texture, tanpa batas jarak 16 blok seperti partikel vanilla (awan jamur
 * harus kelihatan dari jauh), dan jumlahnya mengikuti setting partikel Minecraft.
 */
@SideOnly(Side.CLIENT)
public class NukeFX {
    private static final ResourceLocation TEX = new ResourceLocation(NuklirMod.MODID, "textures/fx/puff.png");
    /** Dua kolam terpisah: awan jamur raksasa tidak boleh menghabiskan jatah dinding api di dekat pemain. */
    private static final int MAX_CLOUD = 3800, MAX_GROUND = 2800;
    private static final ArrayList<Puff> PUFFS = new ArrayList<Puff>(1024);
    public static final Random RAND = new Random();
    private static int cloudCount, groundCount;
    /** Partikel berikutnya masuk kolam tanah (api, debu, asap gelombang) atau kolam awan. */
    public static boolean groundPool = false;

    private static class Puff {
        double x, y, z, px, py, pz, mx, my, mz;
        float size0, size1;
        float r0, g0, b0, r1, g1, b1, a;
        float drag, lift, spinIn;
        double cx, cz;
        int age, life, variant;
        boolean glow, ground;
    }

    public static float amount() {
        int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
        float m = setting == 0 ? 1.0F : (setting == 1 ? 0.55F : 0.22F);
        return NuklirConfig.particleAmount * m;
    }

    public static int count(float base) {
        float n = base * amount() * NuklirConfig.cloudDensity;
        int i = (int) n;
        if (RAND.nextFloat() < n - i) i++;
        return i;
    }

    public static boolean full() {
        return groundPool ? groundCount >= MAX_GROUND : cloudCount >= MAX_CLOUD;
    }

    public static void spawn(double x, double y, double z, double mx, double my, double mz,
            float size0, float size1, int life, float r0, float g0, float b0, float r1, float g1, float b1,
            float alpha, float drag, float lift, boolean glow) {
        if (full()) return;
        Puff p = new Puff();
        p.ground = groundPool;
        if (p.ground) groundCount++;
        else cloudCount++;
        p.x = p.px = x;
        p.y = p.py = y;
        p.z = p.pz = z;
        p.mx = mx;
        p.my = my;
        p.mz = mz;
        p.size0 = size0;
        p.size1 = size1;
        p.life = Math.max(2, life);
        p.r0 = r0;
        p.g0 = g0;
        p.b0 = b0;
        p.r1 = r1;
        p.g1 = g1;
        p.b1 = b1;
        p.a = alpha;
        p.drag = drag;
        p.lift = lift;
        p.glow = glow;
        p.variant = RAND.nextInt(4);
        PUFFS.add(p);
    }

    /** Partikel yang ditarik berputar ke sebuah sumbu tegak (untuk batang & topi awan jamur). */
    public static void spawnSwirl(double x, double y, double z, double mx, double my, double mz,
            float size0, float size1, int life, float r0, float g0, float b0, float r1, float g1, float b1,
            float alpha, float drag, float lift, boolean glow, double axisX, double axisZ, float pull) {
        int before = PUFFS.size();
        spawn(x, y, z, mx, my, mz, size0, size1, life, r0, g0, b0, r1, g1, b1, alpha, drag, lift, glow);
        if (PUFFS.size() > before) {
            Puff p = PUFFS.get(PUFFS.size() - 1);
            p.cx = axisX;
            p.cz = axisZ;
            p.spinIn = pull;
        }
    }

    public static void clear() {
        PUFFS.clear();
        cloudCount = groundCount = 0;
    }

    public static void tick() {
        if (PUFFS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            clear();
            return;
        }
        if (mc.isGamePaused()) return;
        int w = 0;
        for (int i = 0; i < PUFFS.size(); i++) {
            Puff p = PUFFS.get(i);
            p.px = p.x;
            p.py = p.y;
            p.pz = p.z;
            p.age++;
            if (p.age >= p.life) {
                if (p.ground) groundCount--;
                else cloudCount--;
                continue;
            }
            if (p.spinIn != 0.0F) {
                double dx = p.cx - p.x, dz = p.cz - p.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 0.5D) {
                    p.mx += dx / d * p.spinIn;
                    p.mz += dz / d * p.spinIn;
                    // sedikit memutar supaya gumpalannya menggulung
                    p.mx += -dz / d * p.spinIn * 0.6D;
                    p.mz += dx / d * p.spinIn * 0.6D;
                }
            }
            p.mx *= p.drag;
            p.my = p.my * p.drag + p.lift;
            p.mz *= p.drag;
            p.x += p.mx;
            p.y += p.my;
            p.z += p.mz;
            PUFFS.set(w++, p);
        }
        for (int i = PUFFS.size() - 1; i >= w; i--) {
            PUFFS.remove(i);
        }
    }

    public static void render(float pt) {
        if (PUFFS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase view = mc.renderViewEntity;
        if (view == null || mc.theWorld == null) return;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
        float rx = ActiveRenderInfo.rotationX, rz = ActiveRenderInfo.rotationZ;
        float ryz = ActiveRenderInfo.rotationYZ, rxy = ActiveRenderInfo.rotationXY;
        float rxz = ActiveRenderInfo.rotationXZ;
        float light = 0.32F + 0.68F * mc.theWorld.getSunBrightness(pt);
        Vec3 sky = mc.theWorld.getSkyColor(view, pt);
        float skyR = (float) sky.xCoord, skyG = (float) sky.yCoord, skyB = (float) sky.zCoord;

        FarClip.begin(20000.0D);
        GL11.glPushMatrix();
        mc.entityRenderer.disableLightmap(pt);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.003921569F);
        mc.renderEngine.bindTexture(TEX);
        Tessellator t = Tessellator.instance;

        for (int pass = 0; pass < 2; pass++) {
            boolean glowPass = pass == 1;
            if (glowPass) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            } else {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            t.startDrawingQuads();
            for (int i = 0; i < PUFFS.size(); i++) {
                Puff p = PUFFS.get(i);
                if (p.glow != glowPass) continue;
                float f = (p.age + pt) / p.life;
                if (f > 1.0F) f = 1.0F;
                float s = p.size0 + (p.size1 - p.size0) * f;
                float alpha = p.a * (f < 0.08F ? f / 0.08F : (f > 0.5F ? (1.0F - f) / 0.5F : 1.0F));
                if (alpha <= 0.004F) continue;
                float cr = p.r0 + (p.r1 - p.r0) * f;
                float cg = p.g0 + (p.g1 - p.g0) * f;
                float cb = p.b0 + (p.b1 - p.b0) * f;
                float l = p.glow ? 1.0F : light;
                double x = p.px + (p.x - p.px) * pt - cx;
                double y = p.py + (p.y - p.py) * pt - cy;
                double z = p.pz + (p.z - p.pz) * pt - cz;
                float rr = cr * l, gg = cg * l, bb = cb * l;
                if (!p.glow) {
                    // udara tebal di kejauhan: awan yang berkilometer jauhnya agak memudar ke warna langit
                    double dist = Math.sqrt(x * x + y * y + z * z);
                    float haze = (float) Math.min(0.55D, dist / 9000.0D);
                    if (haze > 0.01F) {
                        rr += (skyR - rr) * haze;
                        gg += (skyG - gg) * haze;
                        bb += (skyB - bb) * haze;
                    }
                }
                t.setColorRGBA_F(rr, gg, bb, alpha);
                float u0 = (p.variant & 1) * 0.5F, v0 = (p.variant >> 1) * 0.5F;
                float u1 = u0 + 0.5F, v1 = v0 + 0.5F;
                t.addVertexWithUV(x - rx * s - ryz * s, y - rxz * s, z - rz * s - rxy * s, u1, v1);
                t.addVertexWithUV(x - rx * s + ryz * s, y + rxz * s, z - rz * s + rxy * s, u1, v0);
                t.addVertexWithUV(x + rx * s + ryz * s, y + rxz * s, z + rz * s + rxy * s, u0, v0);
                t.addVertexWithUV(x + rx * s - ryz * s, y - rxz * s, z + rz * s - rxy * s, u0, v1);
            }
            t.draw();
        }

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.entityRenderer.enableLightmap(pt);
        GL11.glPopMatrix();
        FarClip.end();
    }
}
