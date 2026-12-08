package com.titan.kolosal.client.model;

import com.titan.kolosal.entity.EntityTitanRodReis;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

/**
 * Titan Rod Reis: raksasa merangkak. Badan kotak pipih, punggung penuh rusuk, perut terbuka
 * (rongga organ), wajah kecil merah, lengan & kaki panjang kurus — mengikuti video referensi user.
 *
 * Tulang punggungnya dibuat berantai (s1..s5) supaya satu model bisa dua pose:
 * MERANGKAK (punggung melengkung, tinggi 40 blok) dan BERDIRI (tegak, 120 blok).
 * Tiap sendi punya sudut merangkak dan sudut berdiri, lalu di-lerp pakai nilai 0..1
 * dari entity. 1 unit model = 1 blok (renderer menskalakan 16x).
 */
@SideOnly(Side.CLIENT)
public class ModelTitanRodReis extends ModelBase {

    /** Tinggi pinggul dari tanah: merangkak vs berdiri. */
    private static final float HIP_CRAWL = 8.0F, HIP_STAND = 33.0F;

    public ModelRenderer hips, s1, s2, s3, s4, s5, neck, head, jaw;
    public ModelRenderer rArm, rFore, rHand, lArm, lFore, lHand;
    public ModelRenderer rThigh, rShin, rFoot, lThigh, lShin, lFoot;

    /** crawlX, standX untuk tiap sendi, urutannya sama dengan JOINTS. */
    private static final float[] CRAWL = {
            0.70F, 0.60F, 0.40F, 0.20F, 0.05F, -0.10F, -0.60F,
            -0.55F, -0.20F, 0.37F, -1.45F, -0.05F, -0.07F };
    private static final float[] STAND = {
            0.10F, 0.06F, 0.04F, 0.02F, -0.04F, -0.06F, -0.12F,
            -0.12F, 0.10F, 0.00F, 0.05F, 0.02F, -0.07F };

    private ModelRenderer[] joints;
    private float partialTicks = 0.0F;

    public ModelTitanRodReis() {
        this.textureWidth = 256;
        this.textureHeight = 256;

        hips = make(172, 37, -11.0F, -6.0F, -7.0F, 22, 11, 14);
        hips.setRotationPoint(0.0F, -HIP_CRAWL, 0.0F);

        s1 = child(hips, 92, 0, -12.0F, -14.0F, -7.0F, 24, 15, 14, 0.0F, -5.0F, 0.0F);
        s2 = child(s1, 0, 0, -12.0F, -14.0F, -7.0F, 24, 15, 14, 0.0F, -13.0F, 0.0F);
        s3 = child(s2, 0, 37, -12.0F, -14.0F, -7.0F, 24, 15, 14, 0.0F, -13.0F, 0.0F);
        s4 = child(s3, 0, 72, -12.0F, -14.0F, -7.0F, 24, 15, 14, 0.0F, -13.0F, 0.0F);
        s5 = child(s4, 84, 37, -12.0F, -13.0F, -7.0F, 24, 14, 14, 0.0F, -13.0F, 0.0F);
        neck = child(s5, 176, 0, -6.0F, -8.0F, -6.0F, 12, 9, 12, 0.0F, -12.0F, 0.0F);
        head = child(neck, 84, 72, -5.0F, -10.0F, -6.0F, 10, 10, 10, 0.0F, -7.0F, 0.0F);
        jaw = child(head, 128, 72, -4.5F, -1.0F, -8.0F, 9, 3, 9, 0.0F, 0.0F, -1.0F);

        rArm = child(s5, 0, 103, -3.0F, -2.0F, -3.0F, 6, 18, 6, -13.0F, -6.0F, 0.0F);
        rFore = child(rArm, 32, 103, -2.5F, 0.0F, -2.5F, 5, 16, 5, 0.0F, 16.0F, 0.0F);
        rHand = child(rFore, 180, 72, -4.0F, 0.0F, -8.0F, 8, 5, 12, 0.0F, 16.0F, 0.0F);
        lArm = child(s5, 0, 103, -3.0F, -2.0F, -3.0F, 6, 18, 6, 13.0F, -6.0F, 0.0F);
        lFore = child(lArm, 32, 103, -2.5F, 0.0F, -2.5F, 5, 16, 5, 0.0F, 16.0F, 0.0F);
        lHand = child(lFore, 180, 72, -4.0F, 0.0F, -8.0F, 8, 5, 12, 0.0F, 16.0F, 0.0F);
        lArm.mirror = lFore.mirror = lHand.mirror = true;

        rThigh = child(hips, 60, 103, -3.0F, -2.0F, -3.0F, 6, 16, 6, -6.0F, 2.0F, 0.0F);
        rShin = child(rThigh, 92, 103, -2.5F, 0.0F, -2.5F, 5, 14, 5, 0.0F, 14.0F, 0.0F);
        rFoot = child(rShin, 220, 72, -3.5F, 0.0F, -8.0F, 7, 3, 11, 0.0F, 14.0F, 0.0F);
        lThigh = child(hips, 60, 103, -3.0F, -2.0F, -3.0F, 6, 16, 6, 6.0F, 2.0F, 0.0F);
        lShin = child(lThigh, 92, 103, -2.5F, 0.0F, -2.5F, 5, 14, 5, 0.0F, 14.0F, 0.0F);
        lFoot = child(lShin, 220, 72, -3.5F, 0.0F, -8.0F, 7, 3, 11, 0.0F, 14.0F, 0.0F);
        lThigh.mirror = lShin.mirror = lFoot.mirror = true;

        joints = new ModelRenderer[] { s1, s2, s3, s4, s5, neck, head,
                rArm, rFore, rHand, rThigh, rShin, rFoot };
    }

    private ModelRenderer make(int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelRenderer m = new ModelRenderer(this, u, v);
        m.addBox(x, y, z, w, h, d);
        return m;
    }

    private ModelRenderer child(ModelRenderer parent, int u, int v, float x, float y, float z,
            int w, int h, int d, float px, float py, float pz) {
        ModelRenderer m = make(u, v, x, y, z, w, h, d);
        m.setRotationPoint(px, py, pz);
        parent.addChild(m);
        return m;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase e, float limbSwing, float limbSwingAmount, float pt) {
        this.partialTicks = pt;
    }

    @Override
    public void render(Entity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float s) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, s, e);
        hips.render(s);
    }

    @Override
    public void setRotationAngles(float limbSwing, float amount, float age, float headYaw, float headPitch, float s, Entity entity) {
        float stand = 0.0F, jawOpen = 0.0F, slam = 0.0F;
        if (entity instanceof EntityTitanRodReis) {
            EntityTitanRodReis t = (EntityTitanRodReis) entity;
            stand = t.getStand(this.partialTicks);
            jawOpen = t.getJawOpen(this.partialTicks);
            slam = t.getSlam(this.partialTicks);
        }

        hips.setRotationPoint(0.0F, -(HIP_CRAWL + (HIP_STAND - HIP_CRAWL) * stand), 0.0F);
        for (int i = 0; i < joints.length; i++) {
            joints[i].rotateAngleX = CRAWL[i] + (STAND[i] - CRAWL[i]) * stand;
            joints[i].rotateAngleY = 0.0F;
            joints[i].rotateAngleZ = 0.0F;
        }
        // sisi kiri mengikuti sisi kanan, kecuali ayunannya dibalik di bawah
        lArm.rotateAngleX = rArm.rotateAngleX;
        lFore.rotateAngleX = rFore.rotateAngleX;
        lHand.rotateAngleX = rHand.rotateAngleX;
        lThigh.rotateAngleX = rThigh.rotateAngleX;
        lShin.rotateAngleX = rShin.rotateAngleX;
        lFoot.rotateAngleX = rFoot.rotateAngleX;

        // nafas: seluruh badan naik turun pelan
        float breathe = MathHelper.sin(age * 0.045F) * 0.025F;
        s2.rotateAngleX += breathe;
        s3.rotateAngleX -= breathe;

        // merangkak: tangan menarik bergantian, badan bergoyang, kaki terseret
        float crawl = 1.0F - stand;
        if (crawl > 0.01F) {
            float ph = limbSwing * 0.16F;
            float a = Math.min(1.0F, amount) * crawl;
            float rp = MathHelper.cos(ph) * a;
            float lp = MathHelper.cos(ph + (float) Math.PI) * a;
            rArm.rotateAngleX += rp * 0.30F;
            lArm.rotateAngleX += lp * 0.30F;
            rFore.rotateAngleX -= Math.max(0.0F, rp) * 0.25F;
            lFore.rotateAngleX -= Math.max(0.0F, lp) * 0.25F;
            rArm.rotateAngleY = -rp * 0.18F;
            lArm.rotateAngleY = lp * 0.18F;
            // badan menggeliat mengikuti tarikan tangan
            s4.rotateAngleY = rp * 0.10F * crawl;
            s3.rotateAngleY = rp * 0.07F * crawl;
            s5.rotateAngleZ = rp * 0.09F * crawl;
            rThigh.rotateAngleX += lp * 0.12F;
            lThigh.rotateAngleX += rp * 0.12F;
            rThigh.rotateAngleZ = 0.22F * crawl;
            lThigh.rotateAngleZ = -0.22F * crawl;
        }

        // berdiri: kaki belakang menopang, tangan terangkat ke atas
        if (stand > 0.01F) {
            rThigh.rotateAngleZ = 0.06F * stand;
            lThigh.rotateAngleZ = -0.06F * stand;
            float reach = stand * (1.0F - slam);
            rArm.rotateAngleX -= 2.5F * reach;
            lArm.rotateAngleX -= 2.5F * reach;
            rFore.rotateAngleX += 0.9F * reach;
            lFore.rotateAngleX += 0.9F * reach;
            rArm.rotateAngleZ = 0.30F * reach;
            lArm.rotateAngleZ = -0.30F * reach;
            // hantaman: tangan dilempar ke bawah
            rArm.rotateAngleX += 2.6F * slam * stand;
            lArm.rotateAngleX += 2.6F * slam * stand;
        }

        // kepala menoleh ke sasaran
        float yawLimit = 45.0F;
        head.rotateAngleY = MathHelper.clamp_float(headYaw, -yawLimit, yawLimit) / 57.295776F;
        head.rotateAngleX += MathHelper.clamp_float(headPitch, -30.0F, 35.0F) / 57.295776F;

        // rahang raksasa
        jaw.rotateAngleX = 0.10F + jawOpen * 1.15F;
    }
}
