package com.nuklir.client.render;

import org.lwjgl.opengl.GL11;

import com.nuklir.NuklirConfig;
import com.nuklir.NuklirMod;
import com.nuklir.client.ClientNuke;
import com.nuklir.client.FarClip;
import com.nuklir.client.NukeClientState;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/**
 * Bola api dan kubah gelombang kejut semua ledakan yang diketahui client.
 * Awan jamur dan dinding apinya dibuat dari partikel (NukeFX).
 */
@SideOnly(Side.CLIENT)
public final class NukeRender {
    private static final ResourceLocation TEX = new ResourceLocation(NuklirMod.MODID, "textures/fx/fireball.png");

    private NukeRender() {
    }

    public static void renderAll(float pt) {
        if (NukeClientState.NUKES.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase view = mc.renderViewEntity;
        if (view == null) return;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
        double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
        double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

        FarClip.begin(30000.0D);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        mc.entityRenderer.disableLightmap(pt);
        for (ClientNuke n : NukeClientState.NUKES.values()) {
            render(mc, n, n.x - cx, n.y - cy, n.z - cz, pt);
        }
        mc.entityRenderer.enableLightmap(pt);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
        FarClip.end();
    }

    private static void render(Minecraft mc, ClientNuke n, double x, double y, double z, float pt) {
        float age = n.age + pt;
        int fireR = n.visFire();
        float speed = (float) NuklirConfig.fireballSpeed;
        float sq = n.sq();
        int hold = n.fireballHold();

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);

        // --- bola api: mekar cepat, lalu naik dan mendingin jadi kepala awan jamur
        float grow = Math.min(1.0F, age * speed / fireR);
        float fadeTicks = 110.0F * sq;
        float life = Math.max(0.0F, 1.0F - Math.max(0.0F, age - hold) / fadeTicks);
        if (life > 0.0F) {
            // kubah: pusat bola hampir di tanah (separuh bawah tertutup tanah), lalu naik pelan
            double k = age <= hold ? 0.0D : Math.min(1.0D, (age - hold) / (150.0D * sq));
            k = k * k * (3.0D - 2.0D * k);
            double rise = fireR * 0.1D + (n.cloudTop(pt) - fireR * 0.1D) * k;
            float radius = fireR * (0.35F + 0.75F * grow) * (0.75F + 0.45F * life);
            float scroll = age * 0.004F;

            GL11.glPushMatrix();
            GL11.glTranslated(0.0D, rise, 0.0D);
            mc.renderEngine.bindTexture(TEX);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            float heat = 0.25F + 0.75F * life;
            // tiga kulit berlapis: bola api tampak pejal dan bergolak, bukan bola tipis
            drawSphere(radius * 1.08F, 16, 26, -scroll * 0.7F, scroll * 0.4F, 2.0F, 1.5F,
                    1.0F * heat, (0.20F + 0.25F * life) * heat, 0.04F * heat, 0.35F * (0.4F + 0.6F * life), true);
            drawSphere(radius, 16, 26, scroll, scroll * 0.6F, 3.0F, 2.0F,
                    1.0F * heat, (0.30F + 0.35F * life) * heat, 0.07F * heat, 0.60F * (0.45F + 0.55F * life), true);
            if (life > 0.25F) {
                float core = (life - 0.25F) / 0.75F;
                drawSphere(radius * 0.72F, 14, 20, -scroll * 1.6F, scroll, 2.0F, 1.0F,
                        1.0F, 0.88F + 0.12F * core, 0.55F * core, 0.80F * core, true);
            }
            GL11.glPopMatrix();
        }

        // --- kubah gelombang kejut (yang mematikan elektronik)
        float emp = n.empAt(pt);
        float empMax = n.empMax;
        if (emp > 2.0F && emp < empMax) {
            float fade = 1.0F - emp / empMax;
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            int seg = emp > 600.0F ? 48 : 24;
            drawSphere(emp, seg / 2, seg, 0.0F, 0.0F, 1.0F, 1.0F, 0.72F, 0.86F, 1.0F, 0.08F + 0.20F * fade, false);
            drawSphere(emp * 0.985F, seg / 2, seg, 0.0F, 0.0F, 1.0F, 1.0F, 0.5F, 0.7F, 1.0F, 0.05F + 0.14F * fade, false);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
        }
        GL11.glPopMatrix();
    }

    /** Bola UV sederhana. Dipakai untuk bola api (bertekstur) dan kubah kejut (polos). */
    static void drawSphere(float radius, int lat, int lon, float uOff, float vOff, float uRep, float vRep,
            float r, float g, float b, float a, boolean textured) {
        if (a <= 0.002F || radius <= 0.0F) return;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(r, g, b, a);
        for (int i = 0; i < lat; i++) {
            double a0 = Math.PI * i / lat - Math.PI / 2.0D;
            double a1 = Math.PI * (i + 1) / lat - Math.PI / 2.0D;
            double y0 = Math.sin(a0) * radius, y1 = Math.sin(a1) * radius;
            double r0 = Math.cos(a0) * radius, r1 = Math.cos(a1) * radius;
            float v0 = vOff + vRep * i / lat, v1 = vOff + vRep * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                double b0 = 2.0D * Math.PI * j / lon, b1 = 2.0D * Math.PI * (j + 1) / lon;
                double s0 = Math.sin(b0), c0 = Math.cos(b0), s1 = Math.sin(b1), c1 = Math.cos(b1);
                float u0 = uOff + uRep * j / lon, u1 = uOff + uRep * (j + 1) / lon;
                if (textured) {
                    t.addVertexWithUV(c0 * r0, y0, s0 * r0, u0, v0);
                    t.addVertexWithUV(c1 * r0, y0, s1 * r0, u1, v0);
                    t.addVertexWithUV(c1 * r1, y1, s1 * r1, u1, v1);
                    t.addVertexWithUV(c0 * r1, y1, s0 * r1, u0, v1);
                } else {
                    t.addVertex(c0 * r0, y0, s0 * r0);
                    t.addVertex(c1 * r0, y0, s1 * r0);
                    t.addVertex(c1 * r1, y1, s1 * r1);
                    t.addVertex(c0 * r1, y1, s0 * r1);
                }
            }
        }
        t.draw();
    }
}
