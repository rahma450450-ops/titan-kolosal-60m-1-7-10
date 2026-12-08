package com.titan.kolosal.client.render;

import org.lwjgl.opengl.GL11;

import com.titan.kolosal.TitanKolosalMod;
import com.titan.kolosal.client.model.ModelTitanKolosal;
import com.titan.kolosal.entity.EntityTitanKolosal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;

@SideOnly(Side.CLIENT)
public class RenderTitanKolosal extends RenderLiving {
    private final ResourceLocation TEX;
    private final ResourceLocation GLOW;
    /** 1 unit model = K blok → skala GL = 16 * K. */
    private static final float BASE_SCALE = (float) (16.0D * EntityTitanKolosal.K);

    private final ModelTitanKolosal titanModel;

    public RenderTitanKolosal(ModelTitanKolosal model) {
        this(model, "titan_kolosal");
    }

    /** texName: nama file di textures/entity (tanpa .png); glow memakai texName + "_glow". */
    public RenderTitanKolosal(ModelTitanKolosal model, String texName) {
        super(model, 4.0F);
        this.TEX = new ResourceLocation(TitanKolosalMod.MODID, "textures/entity/" + texName + ".png");
        this.GLOW = new ResourceLocation(TitanKolosalMod.MODID, "textures/entity/" + texName + "_glow.png");
        this.titanModel = model;
        this.setRenderPassModel(model);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
        EntityTitanKolosal t = (EntityTitanKolosal) e;
        Minecraft mc = Minecraft.getMinecraft();
        this.titanModel.hideHead = t.riddenByEntity != null && t.riddenByEntity == mc.renderViewEntity
                && mc.gameSettings.thirdPersonView == 0;
        if (t.deathTime == 0) BossStatus.setBossStatus(t, true);
        super.doRender(e, x, y, z, yaw, pt);
        this.titanModel.hideHead = false;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        float s = BASE_SCALE * ((EntityTitanKolosal) e).getGrowth(pt);
        GL11.glScalef(s, s, s);
    }

    /** Jatuh perlahan ke samping saat mati (raksasa tumbang). */
    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) {
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        if (e.deathTime > 0) {
            float f = (e.deathTime + pt - 1.0F) / EntityTitanKolosal.FALL_TIME;
            if (f > 1.0F) f = 1.0F;
            if (f < 0.0F) f = 0.0F;
            GL11.glRotatef(f * f * 90.0F, 0.0F, 0.0F, 1.0F);
        }
    }

    /** Lapisan mata & mulut menyala (fullbright, additive). */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float pt) {
        EntityTitanKolosal t = (EntityTitanKolosal) e;
        if (pass == 0) {
            float a = 0.55F;
            if (t.isSteaming() || t.getGrowth(pt) < 1.0F) a = 1.0F;
            if (t.deathTime > 0) a = Math.max(0.0F, 1.0F - t.deathTime / 60.0F);
            if (a <= 0.0F) return -1;
            this.bindTexture(GLOW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDepthMask(true);
            int c = 61680;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, c % 65536 / 1.0F, c / 65536 / 1.0F);
            GL11.glColor4f(a, a, a, 1.0F);
            return 1;
        }
        if (pass == 1) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            int b = e.getBrightnessForRender(pt);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, b % 65536 / 1.0F, b / 65536 / 1.0F);
        }
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEX;
    }
}
