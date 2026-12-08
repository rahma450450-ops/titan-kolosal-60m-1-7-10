package com.titan.kolosal.client.fx;

import java.util.ArrayList;
import java.util.Random;

import org.lwjgl.opengl.GL11;

import com.titan.kolosal.TitanConfig;
import com.titan.kolosal.TitanKolosalMod;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/**
 * Sistem partikel uap/api kustom yang ringan:
 * - satu texture bind + satu batch draw per jenis blend per frame
 * - tanpa batas jarak 16 blok seperti partikel vanilla (penting untuk titan 60 m)
 * - jumlah maksimum dibatasi & mengikuti setting partikel Minecraft + config
 */
@SideOnly(Side.CLIENT)
public class TitanFX {
    private static final ResourceLocation TEX = new ResourceLocation(TitanKolosalMod.MODID, "textures/fx/steam.png");
    private static final int MAX = 900;
    private static final ArrayList<Puff> PUFFS = new ArrayList<Puff>(256);
    public static final Random RAND = new Random();

    private static class Puff {
        double x, y, z, px, py, pz, mx, my, mz;
        float size0, size1, r, g, b, a, drag, lift;
        int age, life, variant;
        boolean glow;
    }

    /** Pengali jumlah partikel: config × setting partikel Minecraft (Semua / Dikurangi / Minimal). */
    public static float amount() {
        int setting = Minecraft.getMinecraft().gameSettings.particleSetting;
        float m = setting == 0 ? 1.0F : (setting == 1 ? 0.5F : 0.2F);
        return TitanConfig.particleAmount * m;
    }

    /** Membulatkan jumlah partikel secara acak supaya rata-ratanya tepat. */
    public static int count(float base) {
        float n = base * amount();
        int i = (int) n;
        if (RAND.nextFloat() < n - i) i++;
        return i;
    }

    public static void spawn(double x, double y, double z, double mx, double my, double mz, float size0, float size1,
            int life, float r, float g, float b, float a, float drag, float lift, boolean glow) {
        if (PUFFS.size() >= MAX) return;
        Puff p = new Puff();
        p.x = p.px = x;
        p.y = p.py = y;
        p.z = p.pz = z;
        p.mx = mx;
        p.my = my;
        p.mz = mz;
        p.size0 = size0;
        p.size1 = size1;
        p.life = Math.max(2, life);
        p.r = r;
        p.g = g;
        p.b = b;
        p.a = a;
        p.drag = drag;
        p.lift = lift;
        p.glow = glow;
        p.variant = RAND.nextInt(4);
        PUFFS.add(p);
    }

    /** Uap putih standar. */
    public static void steam(double x, double y, double z, double mx, double my, double mz, float size, int life) {
        float c = 0.85F + RAND.nextFloat() * 0.15F;
        spawn(x, y, z, mx, my, mz, size, size * 2.4F, life, c, c, c, 0.55F, 0.93F, 0.012F, false);
    }

    public static void clear() {
        PUFFS.clear();
    }

    public static void tick() {
        if (PUFFS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.isGamePaused()) {
            if (mc.theWorld == null) PUFFS.clear();
            return;
        }
        int w = 0;
        for (int i = 0; i < PUFFS.size(); i++) {
            Puff p = PUFFS.get(i);
            p.px = p.x;
            p.py = p.y;
            p.pz = p.z;
            p.age++;
            if (p.age >= p.life) continue;
            p.mx *= p.drag;
            p.my = p.my * p.drag + p.lift;
            p.mz *= p.drag;
            p.x += p.mx;
            p.y += p.my;
            p.z += p.mz;
            PUFFS.set(w++, p);
        }
        for (int i = PUFFS.size() - 1; i >= w; i--) PUFFS.remove(i);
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
        float ryz = ActiveRenderInfo.rotationYZ, rxy = ActiveRenderInfo.rotationXY, rxz = ActiveRenderInfo.rotationXZ;
        float light = 0.3F + 0.7F * mc.theWorld.getSunBrightness(pt);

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
            if (glowPass) GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            else GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            for (int i = 0; i < PUFFS.size(); i++) {
                Puff p = PUFFS.get(i);
                if (p.glow != glowPass) continue;
                float f = (p.age + pt) / p.life;
                if (f > 1.0F) f = 1.0F;
                float s = p.size0 + (p.size1 - p.size0) * f;
                float alpha = p.a * (f < 0.1F ? f / 0.1F : (f > 0.45F ? (1.0F - f) / 0.55F : 1.0F));
                if (alpha <= 0.004F) continue;
                double x = p.px + (p.x - p.px) * pt - cx;
                double y = p.py + (p.y - p.py) * pt - cy;
                double z = p.pz + (p.z - p.pz) * pt - cz;
                float l = p.glow ? 1.0F : light;
                t.setColorRGBA_F(p.r * l, p.g * l, p.b * l, alpha);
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
    }
}
