package com.nuklir.client;

import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Supaya awan jamur dan dinding api setinggi/sejauh kilometer tidak terpotong.
 *
 * Minecraft memotong semua yang lebih jauh dari ~2x render distance (far plane kamera).
 * Cara utama: GL_DEPTH_CLAMP. Proyeksi kamera TIDAK diubah, jadi kedalaman benda dekat
 * tetap persis sama dengan dunia (gunung tetap menutupi awan di belakangnya), dan benda di
 * luar far plane tidak dibuang melainkan dijepit ke kedalaman paling jauh, yaitu tetap
 * tertutup oleh semua blok tapi kelihatan di langit.
 *
 * Kalau kartu grafis tidak mendukung depth clamp (jarang sekali), far plane proyeksi
 * dijauhkan saja. Kedalaman di jarak dekat jadi sedikit meleset, tapi awannya tetap tampil.
 */
@SideOnly(Side.CLIENT)
public final class FarClip {
    private static final int GL_DEPTH_CLAMP = 0x864F;
    private static final FloatBuffer BUF = BufferUtils.createFloatBuffer(16);
    private static int support = -1;
    private static boolean usedClamp, usedProjection, fogWasOn;

    private FarClip() {
    }

    private static boolean depthClamp() {
        if (support < 0) {
            support = 0;
            try {
                ContextCapabilities c = GLContext.getCapabilities();
                if (c.OpenGL32 || c.GL_ARB_depth_clamp || c.GL_NV_depth_clamp) support = 1;
            } catch (Throwable t) {
                support = 0;
            }
        }
        return support == 1;
    }

    /** Mulai menggambar benda yang bisa sejauh {@code farDistance} blok. */
    public static void begin(double farDistance) {
        fogWasOn = GL11.glIsEnabled(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_FOG);
        usedClamp = depthClamp();
        usedProjection = false;
        if (usedClamp) {
            GL11.glEnable(GL_DEPTH_CLAMP);
            return;
        }
        BUF.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, BUF);
        float a = BUF.get(10), b = BUF.get(14);
        if (Math.abs(a - 1.0F) < 1.0E-6F || Math.abs(a + 1.0F) < 1.0E-6F) return; // bukan proyeksi perspektif
        float n = b / (a - 1.0F), f = b / (a + 1.0F);
        float far = (float) Math.max(f, farDistance);
        if (n <= 0.0F || far <= n) return;
        BUF.put(10, -(far + n) / (far - n));
        BUF.put(14, -2.0F * far * n / (far - n));
        BUF.rewind();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadMatrix(BUF);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        usedProjection = true;
    }

    public static void end() {
        if (usedClamp) GL11.glDisable(GL_DEPTH_CLAMP);
        if (usedProjection) {
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
        }
        if (fogWasOn) GL11.glEnable(GL11.GL_FOG);
        usedClamp = usedProjection = false;
    }
}
