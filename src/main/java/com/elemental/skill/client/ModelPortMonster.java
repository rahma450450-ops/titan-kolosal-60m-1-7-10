package com.elemental.skill.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/** Makhluk laut: punuk, tentakel di wajah. */
public class ModelPortMonster extends ModelBiped {
    public ModelRenderer hump;
    public ModelRenderer[] tent = new ModelRenderer[4];

    public ModelPortMonster() {
        super(0.0F, 0.0F, 64, 64);
        hump = new ModelRenderer(this, 0, 32);
        hump.addBox(-4.0F, -1.0F, 2.0F, 8, 6, 4);
        bipedBody.addChild(hump);
        for (int i = 0; i < 4; i++) {
            tent[i] = new ModelRenderer(this, 24, 32);
            tent[i].addBox(-0.5F, 0.0F, -0.5F, 1, 5, 1);
            tent[i].setRotationPoint(-2.4F + i * 1.6F, -1.5F, -4.0F);
            bipedHead.addChild(tent[i]);
        }
    }

    @Override
    public void setRotationAngles(float a, float b, float c, float d, float e, float f, Entity en) {
        super.setRotationAngles(a, b, c, d, e, f, en);
        for (int i = 0; i < 4; i++) {
            tent[i].rotateAngleX = -0.2F + MathHelper.sin(c * 0.15F + i) * 0.25F;
            tent[i].rotateAngleZ = MathHelper.cos(c * 0.12F + i * 1.3F) * 0.15F;
        }
        bipedRightArm.rotateAngleX = -1.3F + MathHelper.cos(c * 0.1F) * 0.1F;
        bipedLeftArm.rotateAngleX = -1.3F - MathHelper.cos(c * 0.1F) * 0.1F;
        bipedHead.rotationPointY = 1.0F;
    }
}
