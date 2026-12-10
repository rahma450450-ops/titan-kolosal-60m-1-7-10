package com.elemental.skill.client;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.entity.EntityIronWolf;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class RenderBeast extends RenderLiving {
    private final ResourceLocation tex, texGiant;
    private final float scale;

    public RenderBeast(int type, String tex, float scale, float shadow) {
        super(new ModelBeast(type), shadow);
        this.tex = new ResourceLocation(ElementalSkill.MODID, "textures/entity/" + tex + ".png");
        this.texGiant = new ResourceLocation(ElementalSkill.MODID, "textures/entity/" + tex + "_ss.png");
        this.scale = scale;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
        if (e instanceof EntityIronWolf && ((EntityIronWolf) e).isGiant()) BossStatus.setBossStatus((EntityIronWolf) e, true);
        super.doRender(e, x, y, z, yaw, pt);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        float s = scale * (e instanceof EntityIronWolf && ((EntityIronWolf) e).isGiant() ? 4.2F : 1.0F);
        GL11.glScalef(s, s, s);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return e instanceof EntityIronWolf && ((EntityIronWolf) e).isGiant() ? texGiant : tex;
    }
}
