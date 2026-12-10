package com.elemental.skill.client;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntityElementBolt;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderElementBolt extends Render {
    private static final ResourceLocation[] TEX = new ResourceLocation[EntityElementBolt.TYPES];
    static {
        String[] n = {"bolt_api", "bolt_es", "bolt_angin", "bolt_logam", "bolt_iblis", "bolt_petir", "bolt_kinetik", "bolt_bayangan", "bolt_gravitasi", "bolt_kunai", "bolt_api_biru"};
        for (int i = 0; i < n.length; i++) TEX[i] = new ResourceLocation(ElementalSkill.MODID, "textures/entity/" + n[i] + ".png");
    }

    public RenderElementBolt() { shadowSize = 0.0F; }

    @Override
    public void doRender(Entity en, double x, double y, double z, float yaw, float pt) {
        EntityElementBolt b = (EntityElementBolt) en;
        int t = Math.max(0, Math.min(EntityElementBolt.TYPES - 1, b.getType()));
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        bindTexture(TEX[t]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, t == 7 || t == 8 || t == 6 || t == 9 ? GL11.GL_ONE_MINUS_SRC_ALPHA : GL11.GL_ONE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        float s = (t == 3 || t == 9 ? 0.45F : t == 8 ? 1.3F : t == 5 ? 1.1F : 0.9F) * (1.0F + 0.12F * (float) Math.sin((b.ticksExisted + pt) * 0.8F));
        GL11.glRotatef(180F - renderManager.playerViewY, 0F, 1F, 0F);
        GL11.glRotatef(-renderManager.playerViewX, 1F, 0F, 0F);
        GL11.glRotatef((b.ticksExisted + pt) * 25F, 0F, 0F, 1F);
        GL11.glScalef(s, s, s);
        Tessellator tes = Tessellator.instance;
        tes.startDrawingQuads();
        tes.setBrightness(240);
        tes.addVertexWithUV(-0.5, -0.5, 0, 0, 1);
        tes.addVertexWithUV(0.5, -0.5, 0, 1, 1);
        tes.addVertexWithUV(0.5, 0.5, 0, 1, 0);
        tes.addVertexWithUV(-0.5, 0.5, 0, 0, 0);
        tes.draw();
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEX[0]; }
}
