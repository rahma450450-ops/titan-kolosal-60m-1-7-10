package com.elemental.skill.client;

import com.elemental.skill.ElementalSkill;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderESMob extends RenderBiped {
    private final ResourceLocation tex;
    private final float scale;
    private final boolean boss;

    public RenderESMob(ModelBiped m, float shadow, String texName, float scale, boolean boss) {
        super(m, shadow * scale);
        this.tex = new ResourceLocation(ElementalSkill.MODID, "textures/entity/" + texName + ".png");
        this.scale = scale;
        this.boss = boss;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
        if (boss && e instanceof IBossDisplayData) BossStatus.setBossStatus((IBossDisplayData) e, true);
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving e) { return tex; }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return tex; }
}
