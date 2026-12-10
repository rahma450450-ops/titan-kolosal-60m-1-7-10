package com.elemental.skill.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/** Biped 64x64 + tanduk, sayap kelelawar, ekor runcing. */
public class ModelLittleDemon extends ModelBiped {
    public ModelRenderer hornL, hornR, wingL, wingR, tail, tailTip;

    public ModelLittleDemon() {
        super(0.0F, 0.0F, 64, 64);
        hornL = new ModelRenderer(this, 0, 32);
        hornL.addBox(-3.5F, -11.0F, -1.0F, 2, 4, 2);
        hornL.rotateAngleZ = -0.3F;
        bipedHead.addChild(hornL);
        hornR = new ModelRenderer(this, 0, 32);
        hornR.mirror = true;
        hornR.addBox(1.5F, -11.0F, -1.0F, 2, 4, 2);
        hornR.rotateAngleZ = 0.3F;
        bipedHead.addChild(hornR);

        wingL = new ModelRenderer(this, 0, 40);
        wingL.addBox(0.0F, 0.0F, 0.0F, 10, 8, 1);
        wingL.setRotationPoint(1.0F, 1.0F, 2.0F);
        bipedBody.addChild(wingL);
        wingR = new ModelRenderer(this, 0, 40);
        wingR.mirror = true;
        wingR.addBox(-10.0F, 0.0F, 0.0F, 10, 8, 1);
        wingR.setRotationPoint(-1.0F, 1.0F, 2.0F);
        bipedBody.addChild(wingR);

        tail = new ModelRenderer(this, 24, 32);
        tail.addBox(-0.5F, 0.0F, 0.0F, 1, 1, 8);
        tail.setRotationPoint(0.0F, 10.0F, 2.0F);
        tail.rotateAngleX = -0.6F;
        bipedBody.addChild(tail);
        tailTip = new ModelRenderer(this, 24, 42);
        tailTip.addBox(-1.5F, -1.0F, 7.0F, 3, 3, 2);
        tail.addChild(tailTip);
    }

    @Override
    public void setRotationAngles(float a, float b, float c, float d, float e, float f, Entity en) {
        super.setRotationAngles(a, b, c, d, e, f, en);
        float flap = MathHelper.cos(c * 0.9F) * 0.5F;
        wingL.rotateAngleY = -0.5F + flap;
        wingR.rotateAngleY = 0.5F - flap;
        tail.rotateAngleY = MathHelper.sin(c * 0.2F) * 0.4F;
        bipedRightArm.rotateAngleX -= 0.3F;
        bipedLeftArm.rotateAngleX -= 0.3F;
    }
}
