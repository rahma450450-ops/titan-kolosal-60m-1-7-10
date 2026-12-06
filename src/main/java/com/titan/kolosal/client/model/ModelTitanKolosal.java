package com.titan.kolosal.client.model;

import com.titan.kolosal.entity.EntityTitanKolosal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

/**
 * Model Titan Kolosal. Tinggi 62 unit (kaki di y=24, puncak kepala di y=-38).
 * Texture 128x128 unit (file PNG 512x512 = 4 piksel per unit, detail tinggi tanpa menambah kotak).
 * Layout UV harus sama dengan tools/generate_assets.py.
 */
@SideOnly(Side.CLIENT)
public class ModelTitanKolosal extends ModelBase {
    public ModelRenderer head, jaw, neck, chest, abdomen, pelvis;
    public ModelRenderer rightArm, rightShoulder, rightForearm, rightHand;
    public ModelRenderer leftArm, leftShoulder, leftForearm, leftHand;
    public ModelRenderer rightThigh, rightShin, rightFoot;
    public ModelRenderer leftThigh, leftShin, leftFoot;

    /** Disembunyikan saat pemain melihat dari dalam kepala titan (orang pertama). */
    public boolean hideHead = false;
    private float partialTicks = 0.0F;

    public ModelTitanKolosal() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        head = new ModelRenderer(this, 0, 0);
        head.addBox(-4.5F, -9.0F, -5.5F, 9, 9, 9);
        head.setRotationPoint(0.0F, -29.0F, -0.5F);

        jaw = new ModelRenderer(this, 36, 0);
        jaw.addBox(-4.0F, -1.5F, -4.5F, 8, 3, 7);
        jaw.setRotationPoint(0.0F, 0.0F, -1.0F);
        head.addChild(jaw);

        neck = new ModelRenderer(this, 66, 0);
        neck.addBox(-3.0F, -29.0F, -1.5F, 6, 4, 6);

        chest = new ModelRenderer(this, 0, 18);
        chest.addBox(-9.0F, -26.0F, -4.5F, 18, 14, 9);

        abdomen = new ModelRenderer(this, 54, 18);
        abdomen.addBox(-7.0F, -12.0F, -3.5F, 14, 9, 7);

        pelvis = new ModelRenderer(this, 0, 41);
        pelvis.addBox(-7.5F, -3.0F, -4.0F, 15, 4, 8);

        rightArm = arm(-11.5F, false);
        rightShoulder = (ModelRenderer) rightArm.childModels.get(0);
        rightForearm = (ModelRenderer) rightArm.childModels.get(1);
        rightHand = (ModelRenderer) rightForearm.childModels.get(0);

        leftArm = arm(11.5F, true);
        leftShoulder = (ModelRenderer) leftArm.childModels.get(0);
        leftForearm = (ModelRenderer) leftArm.childModels.get(1);
        leftHand = (ModelRenderer) leftForearm.childModels.get(0);

        rightThigh = leg(-4.0F, false);
        rightShin = (ModelRenderer) rightThigh.childModels.get(0);
        rightFoot = (ModelRenderer) rightShin.childModels.get(0);

        leftThigh = leg(4.0F, true);
        leftShin = (ModelRenderer) leftThigh.childModels.get(0);
        leftFoot = (ModelRenderer) leftShin.childModels.get(0);
    }

    private ModelRenderer arm(float x, boolean mirror) {
        ModelRenderer upper = new ModelRenderer(this, 46, 41);
        upper.mirror = mirror;
        upper.addBox(-2.5F, -1.0F, -2.5F, 5, 16, 5);
        upper.setRotationPoint(x, -23.5F, 0.0F);

        ModelRenderer shoulder = new ModelRenderer(this, 96, 18);
        shoulder.mirror = mirror;
        shoulder.addBox(-3.5F, -3.5F, -3.5F, 7, 6, 7);
        upper.addChild(shoulder);

        ModelRenderer fore = new ModelRenderer(this, 66, 41);
        fore.mirror = mirror;
        fore.addBox(-2.0F, 0.0F, -2.0F, 4, 15, 4);
        fore.setRotationPoint(0.0F, 15.0F, 0.0F);
        upper.addChild(fore);

        ModelRenderer hand = new ModelRenderer(this, 82, 41);
        hand.mirror = mirror;
        hand.addBox(-1.5F, 0.0F, -2.5F, 3, 6, 5);
        hand.setRotationPoint(0.0F, 15.0F, 0.0F);
        fore.addChild(hand);
        return upper;
    }

    private ModelRenderer leg(float x, boolean mirror) {
        ModelRenderer thigh = new ModelRenderer(this, 98, 41);
        thigh.mirror = mirror;
        thigh.addBox(-3.0F, -1.0F, -3.0F, 6, 13, 6);
        thigh.setRotationPoint(x, 0.0F, 0.0F);

        ModelRenderer shin = new ModelRenderer(this, 0, 62);
        shin.mirror = mirror;
        shin.addBox(-2.5F, 0.0F, -2.5F, 5, 10, 5);
        shin.setRotationPoint(0.0F, 12.0F, 0.0F);
        thigh.addChild(shin);

        ModelRenderer foot = new ModelRenderer(this, 20, 62);
        foot.mirror = mirror;
        foot.addBox(-3.0F, 0.0F, -5.5F, 6, 2, 8);
        foot.setRotationPoint(0.0F, 10.0F, 0.0F);
        shin.addChild(foot);
        return thigh;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase e, float limbSwing, float limbSwingAmount, float pt) {
        this.partialTicks = pt;
    }

    @Override
    public void render(Entity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float s) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, s, e);
        if (!hideHead) {
            head.render(s);
            neck.render(s);
        }
        chest.render(s);
        abdomen.render(s);
        pelvis.render(s);
        rightArm.render(s);
        leftArm.render(s);
        rightThigh.render(s);
        leftThigh.render(s);
    }

    private static float smooth(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void setRotationAngles(float limbSwing, float amount, float age, float headYaw, float headPitch, float s, Entity entity) {
        float pi = (float) Math.PI;
        float br = MathHelper.sin(age * 0.05F) * 0.03F;

        head.rotateAngleY = headYaw / 57.295776F;
        head.rotateAngleX = Math.max(-0.6F, Math.min(0.6F, headPitch / 57.295776F));
        jaw.rotateAngleX = 0.06F + Math.abs(br) * 1.5F;

        // jalan: langkah raksasa yang lambat dan berat
        float phase = limbSwing * 0.09F;
        float amp = 0.38F * Math.min(1.0F, amount);
        float rl = MathHelper.cos(phase) * amp;
        float ll = MathHelper.cos(phase + pi) * amp;
        rightThigh.rotateAngleX = rl;
        leftThigh.rotateAngleX = ll;
        rightShin.rotateAngleX = Math.max(0.0F, MathHelper.sin(phase)) * amp * 1.5F;
        leftShin.rotateAngleX = Math.max(0.0F, MathHelper.sin(phase + pi)) * amp * 1.5F;
        rightFoot.rotateAngleX = -rightShin.rotateAngleX * 0.4F;
        leftFoot.rotateAngleX = -leftShin.rotateAngleX * 0.4F;

        rightArm.rotateAngleX = ll * 0.7F;
        leftArm.rotateAngleX = rl * 0.7F;
        rightArm.rotateAngleY = 0.0F;
        leftArm.rotateAngleY = 0.0F;
        rightArm.rotateAngleZ = 0.06F + br;
        leftArm.rotateAngleZ = -0.06F - br;
        rightForearm.rotateAngleX = -0.15F - 0.2F * amount;
        leftForearm.rotateAngleX = -0.15F - 0.2F * amount;
        rightHand.rotateAngleX = 0.0F;
        leftHand.rotateAngleX = 0.0F;

        if (!(entity instanceof EntityTitanKolosal)) return;
        EntityTitanKolosal t = (EntityTitanKolosal) entity;

        float growth = t.getGrowth(this.partialTicks);
        if (growth < 1.0F || t.deathTime > 0) {
            // pose transformasi / sekarat: tangan terbuka, mengaum ke langit
            float k = t.deathTime > 0 ? 0.6F : 1.0F;
            rightArm.rotateAngleZ = 0.9F * k;
            leftArm.rotateAngleZ = -0.9F * k;
            rightArm.rotateAngleX = -0.3F * k;
            leftArm.rotateAngleX = -0.3F * k;
            rightForearm.rotateAngleX = -0.5F * k;
            leftForearm.rotateAngleX = -0.5F * k;
            jaw.rotateAngleX = 0.55F;
            head.rotateAngleX = -0.45F;
        } else if (t.isSteaming()) {
            rightArm.rotateAngleZ = 0.45F + br * 3.0F;
            leftArm.rotateAngleZ = -0.45F - br * 3.0F;
            jaw.rotateAngleX = 0.5F;
            head.rotateAngleX = Math.min(head.rotateAngleX, -0.2F);
        }

        float sw = t.getSwingProgress(this.partialTicks);
        if (sw >= 0.0F) {
            float ax, fx, az;
            if (sw < 0.45F) {
                float k = smooth(sw / 0.45F);
                ax = -2.6F * k;
                fx = -0.6F * k;
                az = 0.25F * k;
            } else if (sw < 0.6F) {
                float k = (sw - 0.45F) / 0.15F;
                k = k * k;
                ax = -2.6F + 2.0F * k;
                fx = -0.6F + 0.4F * k;
                az = 0.25F - 0.2F * k;
            } else {
                float k = smooth((sw - 0.6F) / 0.4F);
                ax = -0.6F * (1.0F - k);
                fx = -0.2F * (1.0F - k);
                az = 0.05F * (1.0F - k);
            }
            rightArm.rotateAngleX = ax;
            rightArm.rotateAngleZ = az;
            rightArm.rotateAngleY = -0.3F * (ax / -2.6F);
            rightForearm.rotateAngleX = fx;
            jaw.rotateAngleX = Math.max(jaw.rotateAngleX, 0.35F * (ax / -2.6F));
        }
    }
}
