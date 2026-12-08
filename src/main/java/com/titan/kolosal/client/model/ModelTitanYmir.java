package com.titan.kolosal.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelRenderer;

/**
 * Titan Ymir Fritz: kerangka & animasi sama dengan Titan Kolosal (tinggi 62 unit, kaki di y=24),
 * tetapi tubuhnya ramping (bahu sempit, pinggang kecil, pinggul lebar) dan berambut panjang.
 * Layout UV harus sama dengan YMIR_BOXES di tools/generate_assets.py (atlas 128x128 unit).
 */
@SideOnly(Side.CLIENT)
public class ModelTitanYmir extends ModelTitanKolosal {

    public ModelRenderer hairTop, hairBack, hairR, hairL, bust;

    public ModelTitanYmir() {
        super();
        rebox(head, 0, 0, -4.0F, -9.0F, -4.5F, 8, 9, 8);
        rebox(jaw, 36, 0, -3.5F, -1.0F, -4.0F, 7, 2, 6);
        rebox(neck, 66, 0, -2.5F, -29.0F, -1.0F, 5, 4, 5);
        rebox(chest, 0, 18, -7.5F, -26.0F, -4.0F, 15, 13, 8);
        rebox(abdomen, 54, 18, -5.5F, -13.0F, -3.0F, 11, 9, 6);
        rebox(pelvis, 0, 41, -7.5F, -4.0F, -4.0F, 15, 5, 8);

        for (ModelRenderer arm : new ModelRenderer[] { rightArm, leftArm }) {
            arm.setRotationPoint(arm == rightArm ? -9.5F : 9.5F, -23.5F, 0.0F);
            rebox(arm, 48, 41, -2.0F, -1.0F, -2.0F, 4, 16, 4);
        }
        rebox(rightShoulder, 88, 18, -2.5F, -2.5F, -2.5F, 5, 4, 5);
        rebox(leftShoulder, 88, 18, -2.5F, -2.5F, -2.5F, 5, 4, 5);
        rebox(rightForearm, 66, 41, -1.5F, 0.0F, -1.5F, 3, 15, 3);
        rebox(leftForearm, 66, 41, -1.5F, 0.0F, -1.5F, 3, 15, 3);
        rebox(rightHand, 80, 41, -1.5F, 0.0F, -2.0F, 3, 5, 4);
        rebox(leftHand, 80, 41, -1.5F, 0.0F, -2.0F, 3, 5, 4);
        rebox(rightThigh, 98, 41, -3.0F, -1.0F, -3.0F, 6, 13, 6);
        rebox(leftThigh, 98, 41, -3.0F, -1.0F, -3.0F, 6, 13, 6);
        rebox(rightShin, 0, 62, -2.0F, 0.0F, -2.0F, 4, 10, 4);
        rebox(leftShin, 0, 62, -2.0F, 0.0F, -2.0F, 4, 10, 4);
        rebox(rightFoot, 20, 62, -2.0F, 0.0F, -4.5F, 4, 2, 7);
        rebox(leftFoot, 20, 62, -2.0F, 0.0F, -4.5F, 4, 2, 7);

        // rambut panjang: ikut kepala (anak dari head), jadi ikut tersembunyi di orang pertama
        hairTop = part(0, 80, -4.5F, -9.5F, -5.5F, 9, 3, 10, false);
        hairBack = part(40, 80, -5.0F, -8.0F, 3.0F, 10, 24, 3, false);
        hairR = part(68, 80, -5.0F, -7.0F, -3.5F, 1, 13, 6, false);
        hairL = part(68, 80, 4.0F, -7.0F, -3.5F, 1, 13, 6, true);
        head.addChild(hairTop);
        head.addChild(hairBack);
        head.addChild(hairR);
        head.addChild(hairL);

        bust = part(96, 0, -6.0F, -23.5F, -6.0F, 12, 5, 2, false);
        chest.addChild(bust);
    }

    private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d, boolean mirror) {
        ModelRenderer m = new ModelRenderer(this, u, v);
        m.mirror = mirror;
        m.addBox(x, y, z, w, h, d);
        return m;
    }

    private static void rebox(ModelRenderer m, int u, int v, float x, float y, float z, int w, int h, int d) {
        m.cubeList.clear();
        m.setTextureOffset(u, v);
        m.addBox(x, y, z, w, h, d);
    }

    @Override
    public void setRotationAngles(float limbSwing, float amount, float age, float headYaw, float headPitch, float s,
            net.minecraft.entity.Entity entity) {
        super.setRotationAngles(limbSwing, amount, age, headYaw, headPitch, s, entity);
        // rambut belakang tetap menjuntai walau kepala menunduk/mendongak
        hairBack.rotateAngleX = -head.rotateAngleX * 0.85F + Math.abs(amount) * 0.05F;
        hairR.rotateAngleX = hairL.rotateAngleX = -head.rotateAngleX * 0.6F;
    }
}
