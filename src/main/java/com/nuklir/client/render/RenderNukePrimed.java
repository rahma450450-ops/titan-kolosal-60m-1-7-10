package com.nuklir.client.render;

import org.lwjgl.opengl.GL11;

import com.nuklir.NuklirMod;
import com.nuklir.entity.EntityNukePrimed;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

@SideOnly(Side.CLIENT)
public class RenderNukePrimed extends Render {
    private final RenderBlocks renderBlocks = new RenderBlocks();

    public RenderNukePrimed() {
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityNukePrimed e = (EntityNukePrimed) entity;
        float fuse = e.getFuse() - pt + 1.0F;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        if (fuse < 10.0F) {
            float s = MathHelper.clamp_float(1.0F - fuse / 10.0F, 0.0F, 1.0F);
            s = s * s * s * s;
            GL11.glScalef(1.0F + s * 0.3F, 1.0F + s * 0.3F, 1.0F + s * 0.3F);
        }
        this.bindEntityTexture(e);
        this.renderBlocks.renderBlockAsItem(NuklirMod.blockNuke, 0, e.getBrightness(pt));

        if (e.getFuse() / 4 % 2 == 0) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, MathHelper.clamp_float(1.0F - fuse / 100.0F, 0.0F, 1.0F) * 0.75F);
            GL11.glPolygonOffset(-3.0F, -3.0F);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            this.renderBlocks.renderBlockAsItem(NuklirMod.blockNuke, 0, 1.0F);
            GL11.glPolygonOffset(0.0F, 0.0F);
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TextureMap.locationBlocksTexture;
    }
}
