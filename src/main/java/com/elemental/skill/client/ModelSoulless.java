package com.elemental.skill.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/** Sosok tinggi kurus: dagu panjang, jubah putih menjuntai, lengan panjang. */
public class ModelSoulless extends ModelBiped {
    public ModelRenderer chin, robe, armExtL, armExtR;

    public ModelSoulless() {
        super(0.0F, 0.0F, 64, 64);
        chin = new ModelRenderer(this, 32, 32);
        chin.addBox(-2.0F, 0.0F, -4.0F, 4, 3, 2);
        bipedHead.addChild(chin);
        robe = new ModelRenderer(this, 0, 44);
        robe.addBox(-4.5F, 6.0F, -2.5F, 9, 12, 5);
        bipedBody.addChild(robe);
        armExtR = new ModelRenderer(this, 48, 32);
        armExtR.addBox(-3.0F, 9.0F, -2.0F, 4, 6, 4);
        bipedRightArm.addChild(armExtR);
        armExtL = new ModelRenderer(this, 48, 32);
        armExtL.mirror = true;
        armExtL.addBox(-1.0F, 9.0F, -2.0F, 4, 6, 4);
        bipedLeftArm.addChild(armExtL);
    }

    @Override
    public void setRotationAngles(float a, float b, float c, float d, float e, float f, Entity en) {
        super.setRotationAngles(a, b, c, d, e, f, en);
        bipedRightArm.rotateAngleX = -0.15F + MathHelper.cos(c * 0.05F) * 0.08F + MathHelper.cos(a * 0.4F) * b * 0.4F;
        bipedLeftArm.rotateAngleX = -0.15F - MathHelper.cos(c * 0.05F) * 0.08F - MathHelper.cos(a * 0.4F) * b * 0.4F;
        bipedRightArm.rotateAngleZ = 0.08F;
        bipedLeftArm.rotateAngleZ = -0.08F;
        bipedHead.rotateAngleZ = MathHelper.sin(c * 0.03F) * 0.12F;
        bipedRightLeg.rotateAngleX *= 0.4F;
        bipedLeftLeg.rotateAngleX *= 0.4F;
    }
}
