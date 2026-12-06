package com.nuklir.client.render;

import org.lwjgl.opengl.GL11;

import com.nuklir.NuklirMod;
import com.nuklir.entity.EntityNukeBlast;
import com.nuklir.proxy.ClientProxy;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/**
 * Bola api dan kubah gelombang kejut. Awan jamurnya sendiri dibuat dari partikel (NukeFX),
 * jadi di sini cuma ada beberapa bola — murah, dan tetap kelihatan megah dari jauh.
 */
@SideOnly(Side.CLIENT)
public class RenderNukeBlast extends Render {
    private static final ResourceLocation TEX = new ResourceLocation(NuklirMod.MODID, "textures/fx/fireball.png");

    public RenderNukeBlast() {
        this.shadowSize = 0.0F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityNukeBlast e = (EntityNukeBlast) entity;
        float age = e.getAge() + pt;
        int fireR = e.getFireballRadius();
        float speed = (float) com.nuklir.NuklirConfig.fireballSpeed;

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        net.minecraft.client.Minecraft.getMinecraft().entityRenderer.disableLightmap(pt);

        // --- bola api: mekar cepat, lalu naik dan mendingin jadi kepala awan jamur
        float grow = Math.min(1.0F, age * speed / fireR);
        float life = Math.max(0.0F, 1.0F - Math.max(0.0F, age - EntityNukeBlast.FIREBALL_HOLD) / 110.0F);
        if (life > 0.0F) {
            double rise = age <= EntityNukeBlast.FIREBALL_HOLD ? fireR * 0.5D
                    : fireR * 0.5D + (ClientProxy.cloudTop(e, pt) - fireR * 0.5D)
                            * Math.min(1.0D, (age - EntityNukeBlast.FIREBALL_HOLD) / 150.0D);
            float radius = fireR * (0.35F + 0.75F * grow) * (0.75F + 0.45F * life);
            float scroll = age * 0.004F;

            GL11.glPushMatrix();
            GL11.glTranslated(0.0D, rise, 0.0D);
            this.bindTexture(TEX);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            // kulit luar: oranye membara
            float heat = 0.25F + 0.75F * life;
            drawSphere(radius, 14, 22, scroll, scroll * 0.6F, 3.0F, 2.0F,
                    1.0F * heat, (0.30F + 0.35F * life) * heat, 0.07F * heat, 0.55F * (0.45F + 0.55F * life), true);
            // inti putih panas
            if (life > 0.25F) {
                float core = (life - 0.25F) / 0.75F;
                drawSphere(radius * 0.72F, 12, 18, -scroll * 1.6F, scroll, 2.0F, 1.0F,
                        1.0F, 0.88F + 0.12F * core, 0.55F * core, 0.75F * core, true);
            }
            GL11.glPopMatrix();
        }

        // --- kubah gelombang kejut (yang mematikan elektronik)
        float emp = e.getEmpRadius();
        float empMax = (float) (e.getDestroyRadius() * com.nuklir.NuklirConfig.empRadiusMultiplier);
        if (emp > 2.0F && emp < empMax) {
            float fade = 1.0F - emp / empMax;
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            drawSphere(emp, 10, 24, 0.0F, 0.0F, 1.0F, 1.0F, 0.72F, 0.86F, 1.0F, 0.1F + 0.22F * fade, false);
            drawSphere(emp * 0.97F, 10, 24, 0.0F, 0.0F, 1.0F, 1.0F, 0.5F, 0.7F, 1.0F, 0.06F + 0.16F * fade, false);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
        }

        net.minecraft.client.Minecraft.getMinecraft().entityRenderer.enableLightmap(pt);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    /** Bola UV sederhana. Dipakai untuk bola api (bertekstur) dan kubah kejut (polos). */
    private static void drawSphere(float radius, int lat, int lon, float uOff, float vOff, float uRep, float vRep,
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

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEX;
    }
}
