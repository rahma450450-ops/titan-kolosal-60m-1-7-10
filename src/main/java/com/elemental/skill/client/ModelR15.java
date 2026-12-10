package com.elemental.skill.client;

import com.elemental.skill.data.Skills;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * Rig R15 ala Roblox: Head, UpperTorso, LowerTorso, Left/Right UpperArm, LowerArm, Hand,
 * Left/Right UpperLeg, LowerLeg, Foot (15 bagian) dengan siku, lutut, pinggang yang bisa menekuk.
 */
public class ModelR15 extends ModelBase {
    public static final int K_CRAB = 1, K_HORNS = 2, K_WINGS = 4, K_TAIL = 8, K_PONY = 16, K_LONGHAIR = 32, K_CHIN = 64, K_ROBE = 128, K_FLY = 256;

    public final ModelRenderer lowerTorso, upperTorso, head, hat;
    public final ModelRenderer rUA, rLA, rH, lUA, lLA, lH, rUL, rLL, rF, lUL, lLL, lF;
    public final ModelRenderer crab, clawA, clawB, hornL, hornR, wingL, wingR, tail, pony, longHair, chin, robe;
    final float legK, armK, torsoK, headK, hipY;

    // diisi renderer sebelum render
    public int kind = 0, pose = 0;
    public float poseT = 0;
    public boolean sneak = false, holding = false;

    /**
     * @param texH 64 untuk skin 64x64 (NPC), 32 untuk skin pemain lama 64x32 (kiri dicerminkan)
     */
    public ModelR15(int texH, float headK, float torsoK, float armK, float legK, float widthK) {
        textureWidth = 64; textureHeight = texH;
        this.headK = headK; this.torsoK = torsoK; this.armK = armK; this.legK = legK;
        boolean legacy = texH == 32;
        float legL = 12 * legK, upT = 8 * torsoK, loT = 4 * torsoK, hw = 4 * widthK, hs = 8 * headK;
        hipY = 24 - legL;

        lowerTorso = part(0, hipY, 0);
        lowerTorso.cubeList.add(new SliceBox(lowerTorso, 16, 16, 8, 4, 8, 4, -hw, -loT, -2, hw * 2, loT, 4, 0, false));
        upperTorso = part(0, -loT, 0);
        upperTorso.cubeList.add(new SliceBox(upperTorso, 16, 16, 8, 4, 0, 8, -hw, -upT, -2, hw * 2, upT, 4, 0, false));
        lowerTorso.addChild(upperTorso);
        head = part(0, -upT, 0);
        head.cubeList.add(new SliceBox(head, 0, 0, 8, 8, 0, 8, -hs / 2, -hs, -hs / 2, hs, hs, hs, 0, false));
        hat = part(0, 0, 0);
        hat.cubeList.add(new SliceBox(hat, 32, 0, 8, 8, 0, 8, -hs / 2, -hs, -hs / 2, hs, hs, hs, 0.5F * headK, false));
        head.addChild(hat);
        upperTorso.addChild(head);

        float sh = -upT + 2 * torsoK, ua = 6 * armK, la = 4 * armK, ha = 2 * armK;
        rUA = part(-hw - 1, sh, 0); limb(rUA, 40, 16, 0, 6, -3, -2, ua + 2, false); upperTorso.addChild(rUA);
        rLA = part(-1, ua, 0); limb(rLA, 40, 16, 6, 4, -2, 0, la, false); rUA.addChild(rLA);
        rH = part(0, la, 0); limb(rH, 40, 16, 10, 2, -2, 0, ha, false); rLA.addChild(rH);
        int lau = legacy ? 40 : 32, lav = legacy ? 16 : 48;
        lUA = part(hw + 1, sh, 0); limb(lUA, lau, lav, 0, 6, -1, -2, ua + 2, legacy); upperTorso.addChild(lUA);
        lLA = part(1, ua, 0); limb(lLA, lau, lav, 6, 4, -2, 0, la, legacy); lUA.addChild(lLA);
        lH = part(0, la, 0); limb(lH, lau, lav, 10, 2, -2, 0, ha, legacy); lLA.addChild(lH);

        float ul = 6 * legK, ll = 4 * legK, ft = 2 * legK;
        rUL = part(-1.9F * widthK, 0, 0); limb(rUL, 0, 16, 0, 6, -2, 0, ul, false); lowerTorso.addChild(rUL);
        rLL = part(0, ul, 0); limb(rLL, 0, 16, 6, 4, -2, 0, ll, false); rUL.addChild(rLL);
        rF = part(0, ll, 0); limb(rF, 0, 16, 10, 2, -2, 0, ft, false); rLL.addChild(rF);
        int lgu = legacy ? 0 : 16, lgv = legacy ? 16 : 48;
        lUL = part(1.9F * widthK, 0, 0); limb(lUL, lgu, lgv, 0, 6, -2, 0, ul, legacy); lowerTorso.addChild(lUL);
        lLL = part(0, ul, 0); limb(lLL, lgu, lgv, 6, 4, -2, 0, ll, legacy); lUL.addChild(lLL);
        lF = part(0, ll, 0); limb(lF, lgu, lgv, 10, 2, -2, 0, ft, legacy); lLL.addChild(lF);

        // ---- tambahan khas karakter (tekstur di area overlay 0,32 .. 56,48) ----
        crab = part(-1, ua, 0);                      // lengan capit besi Renji (Musim 2)
        crab.cubeList.add(new SliceBox(crab, 0, 32, 5, 5, 0, 6, -2.5F, 0, -2.5F, 5, 6 * armK, 5, 0, false));
        rUA.addChild(crab);
        clawA = part(0, 6 * armK, -1.2F);
        clawA.cubeList.add(new SliceBox(clawA, 20, 32, 2, 3, 0, 5, -1, 0, -1.5F, 2, 5, 3, 0, false));
        clawA.rotateAngleX = -0.35F;
        crab.addChild(clawA);
        clawB = part(0, 6 * armK, 1.2F);
        clawB.cubeList.add(new SliceBox(clawB, 20, 32, 2, 3, 0, 5, -1, 0, -1.5F, 2, 5, 3, 0, true));
        clawB.rotateAngleX = 0.35F;
        crab.addChild(clawB);

        hornL = part(0, 0, 0);
        hornL.cubeList.add(new SliceBox(hornL, 0, 32, 2, 2, 0, 4, -hs / 2 + 0.5F, -hs - 3, -1, 2, 4, 2, 0, false));
        hornL.rotateAngleZ = -0.3F;
        head.addChild(hornL);
        hornR = part(0, 0, 0);
        hornR.cubeList.add(new SliceBox(hornR, 0, 32, 2, 2, 0, 4, hs / 2 - 2.5F, -hs - 3, -1, 2, 4, 2, 0, true));
        hornR.rotateAngleZ = 0.3F;
        head.addChild(hornR);
        wingL = part(1, -upT + 1, 2);
        wingL.cubeList.add(new SliceBox(wingL, 0, 38, 10, 1, 0, 8, 0, 0, 0, 10, 8, 1, 0, false));
        upperTorso.addChild(wingL);
        wingR = part(-1, -upT + 1, 2);
        wingR.cubeList.add(new SliceBox(wingR, 0, 38, 10, 1, 0, 8, -10, 0, 0, 10, 8, 1, 0, true));
        upperTorso.addChild(wingR);
        tail = part(0, -1, 2);
        tail.cubeList.add(new SliceBox(tail, 24, 32, 1, 8, 0, 1, -0.5F, 0, 0, 1, 1, 8, 0, false));
        tail.rotateAngleX = -0.7F;
        lowerTorso.addChild(tail);

        pony = part(0, -hs + 1, hs / 2);
        pony.cubeList.add(new SliceBox(pony, 0, 32, 3, 3, 0, 8, -1.5F, 0, 0, 3, 8, 3, 0, false));
        pony.rotateAngleX = 0.35F;
        head.addChild(pony);
        longHair = part(0, -hs + 1, hs / 2);
        longHair.cubeList.add(new SliceBox(longHair, 0, 32, 8, 1, 0, 10, -hs / 2, 0, 0, hs, 10 * headK + 4, 1, 0, false));
        longHair.rotateAngleX = 0.12F;
        head.addChild(longHair);
        chin = part(0, 0, 0);
        chin.cubeList.add(new SliceBox(chin, 0, 32, 4, 2, 0, 3, -2, -0.5F, -hs / 2 - 0.5F, 4, 3.5F, 2.5F, 0, false));
        head.addChild(chin);
        robe = part(0, 0, 0);
        robe.cubeList.add(new SliceBox(robe, 12, 32, 9, 5, 0, 10, -hw - 0.5F, -1, -2.5F, hw * 2 + 1, 10 * legK, 5, 0, false));
        lowerTorso.addChild(robe);
    }

    private ModelRenderer part(float x, float y, float z) {
        ModelRenderer m = new ModelRenderer(this, 0, 0);
        m.setTextureSize(64, (int) textureHeight);
        m.setRotationPoint(x, y, z);
        return m;
    }

    /** satu irisan anggota badan (lebar/kedalaman 4) */
    private void limb(ModelRenderer m, int u, int v, int y0, int uh, float x, float y, float gh, boolean mirror) {
        m.cubeList.add(new SliceBox(m, u, v, 4, 4, y0, uh, x, y, -2, 4, gh, 4, 0, mirror));
    }

    @Override
    public void render(Entity e, float f, float f1, float f2, float f3, float f4, float scale) {
        setRotationAngles(f, f1, f2, f3, f4, scale, e);
        boolean c = (kind & K_CRAB) != 0;
        crab.showModel = c; rLA.showModel = !c;
        hornL.showModel = hornR.showModel = (kind & K_HORNS) != 0;
        wingL.showModel = wingR.showModel = (kind & K_WINGS) != 0;
        tail.showModel = (kind & K_TAIL) != 0;
        pony.showModel = (kind & K_PONY) != 0;
        longHair.showModel = (kind & K_LONGHAIR) != 0;
        chin.showModel = (kind & K_CHIN) != 0;
        robe.showModel = (kind & K_ROBE) != 0;
        lowerTorso.render(scale);
    }

    private static void zero(ModelRenderer... ms) { for (ModelRenderer m : ms) { m.rotateAngleX = 0; m.rotateAngleY = 0; m.rotateAngleZ = 0; } }

    @Override
    public void setRotationAngles(float f, float f1, float f2, float f3, float f4, float scale, Entity e) {
        zero(lowerTorso, upperTorso, head, rUA, rLA, rH, lUA, lLA, lH, rUL, rLL, rF, lUL, lLL, lF);
        lowerTorso.rotationPointY = hipY;
        float a = f * 0.6662F;
        float sw = Math.min(1.0F, f1);
        boolean fly = (kind & K_FLY) != 0;

        // ---- jalan / lari: pinggul, lutut, siku, putaran badan ----
        if (!fly) {
            float cs = MathHelper.cos(a), sn = MathHelper.sin(a);
            rUL.rotateAngleX = cs * 1.05F * sw;
            lUL.rotateAngleX = -cs * 1.05F * sw;
            rLL.rotateAngleX = Math.max(0, MathHelper.sin(a + 1.4F)) * 1.35F * sw + 0.05F;
            lLL.rotateAngleX = Math.max(0, MathHelper.sin(a + 1.4F + (float) Math.PI)) * 1.35F * sw + 0.05F;
            rF.rotateAngleX = -rLL.rotateAngleX * 0.4F - rUL.rotateAngleX * 0.3F;
            lF.rotateAngleX = -lLL.rotateAngleX * 0.4F - lUL.rotateAngleX * 0.3F;
            rUA.rotateAngleX = -cs * 0.85F * sw;
            lUA.rotateAngleX = cs * 0.85F * sw;
            rLA.rotateAngleX = -(0.18F + 0.35F * sw + Math.max(0, cs) * 0.5F * sw);
            lLA.rotateAngleX = -(0.18F + 0.35F * sw + Math.max(0, -cs) * 0.5F * sw);
            upperTorso.rotateAngleY = cs * 0.14F * sw;
            lowerTorso.rotateAngleY = -cs * 0.07F * sw;
            upperTorso.rotateAngleX = 0.06F * sw;
            lowerTorso.rotationPointY = hipY - Math.abs(sn) * 0.9F * sw * legK;
        } else {
            rUL.rotateAngleX = 0.25F + MathHelper.cos(f2 * 0.2F) * 0.1F;
            lUL.rotateAngleX = 0.15F - MathHelper.cos(f2 * 0.2F) * 0.1F;
            rLL.rotateAngleX = 0.5F; lLL.rotateAngleX = 0.6F;
            rUA.rotateAngleZ = 0.5F; lUA.rotateAngleZ = -0.5F;
            rLA.rotateAngleX = -0.4F; lLA.rotateAngleX = -0.4F;
        }
        // ---- napas idle ----
        upperTorso.rotateAngleX += MathHelper.sin(f2 * 0.07F) * 0.025F;
        rUA.rotateAngleZ += 0.07F + MathHelper.cos(f2 * 0.09F) * 0.035F;
        lUA.rotateAngleZ -= 0.07F + MathHelper.cos(f2 * 0.09F) * 0.035F;

        if (isRiding) {
            rUL.rotateAngleX = lUL.rotateAngleX = -1.4F; rLL.rotateAngleX = lLL.rotateAngleX = 1.3F;
            rUL.rotateAngleY = 0.3F; lUL.rotateAngleY = -0.3F;
        }
        if (sneak) {
            lowerTorso.rotationPointY += 2.5F * legK;
            upperTorso.rotateAngleX += 0.45F;
            rUL.rotateAngleX -= 0.7F; lUL.rotateAngleX -= 0.7F;
            rLL.rotateAngleX += 1.1F; lLL.rotateAngleX += 1.1F;
            rF.rotateAngleX -= 0.4F; lF.rotateAngleX -= 0.4F;
            rUA.rotateAngleX -= 0.3F; lUA.rotateAngleX -= 0.3F;
        }
        if (holding) { rUA.rotateAngleX = rUA.rotateAngleX * 0.5F - 0.25F; rLA.rotateAngleX -= 0.45F; }

        // ---- ayunan serangan (pukulan R15 dengan putaran pinggang) ----
        float p = onGround;
        if (p > 0) {
            float s = MathHelper.sin(p * (float) Math.PI);
            float tw = MathHelper.sin(MathHelper.sqrt_float(p) * (float) Math.PI * 2) * 0.3F;
            upperTorso.rotateAngleY += tw;
            rUA.rotateAngleX = -1.45F * s - 0.15F;
            rUA.rotateAngleY = tw * 0.8F;
            rLA.rotateAngleX = -0.9F * (1 - s);
            lUA.rotateAngleX = 0.35F * s;
            lLA.rotateAngleX = -1.2F * s;
        }

        // ---- pose jurus ----
        if (pose != Skills.P_NONE) applyPose(pose, poseT);

        // ---- kepala mengikuti arah pandang (dikurangi putaran badan) ----
        head.rotateAngleY = f3 / (180F / (float) Math.PI) - upperTorso.rotateAngleY - lowerTorso.rotateAngleY;
        head.rotateAngleX = f4 / (180F / (float) Math.PI) - upperTorso.rotateAngleX * 0.8F + head.rotateAngleX;

        // ---- tambahan ----
        float flap = MathHelper.cos(f2 * 0.9F) * 0.55F;
        wingL.rotateAngleY = -0.45F + flap; wingR.rotateAngleY = 0.45F - flap;
        tail.rotateAngleY = MathHelper.sin(f2 * 0.2F) * 0.45F;
        tail.rotateAngleX = -0.7F + MathHelper.sin(f2 * 0.13F) * 0.1F;
        pony.rotateAngleX = 0.35F + sw * 0.4F + MathHelper.sin(f2 * 0.15F) * 0.05F - head.rotateAngleX;
        pony.rotateAngleZ = MathHelper.cos(a) * 0.15F * sw;
        longHair.rotateAngleX = 0.1F + sw * 0.25F - head.rotateAngleX * 0.9F;
        robe.rotateAngleX = Math.max(rUL.rotateAngleX, lUL.rotateAngleX) * 0.25F + Math.min(0, Math.min(rUL.rotateAngleX, lUL.rotateAngleX)) * 0.5F;
        clawA.rotateAngleX = -0.35F - (pose == Skills.P_GRAB ? 0.4F : 0) + MathHelper.sin(f2 * 0.1F) * 0.05F;
        clawB.rotateAngleX = 0.35F + (pose == Skills.P_GRAB ? 0.4F : 0) - MathHelper.sin(f2 * 0.1F) * 0.05F;
    }

    private void applyPose(int pose, float t) {
        float e = t < 0.25F ? MathHelper.sin(t / 0.25F * (float) Math.PI / 2) : t > 0.75F ? (1 - t) / 0.25F : 1;
        switch (pose) {
            case Skills.P_POINT:
                mix(rUA, -1.55F, 0, 0, e); mix(rLA, 0, 0, 0, e);
                upperTorso.rotateAngleY += -0.35F * e; mix(lUA, 0.25F, 0, -0.15F, e);
                break;
            case Skills.P_PALMS:
                mix(rUA, -1.45F, -0.2F, 0.1F, e); mix(lUA, -1.45F, 0.2F, -0.1F, e);
                mix(rLA, -0.1F, 0, 0, e); mix(lLA, -0.1F, 0, 0, e);
                stance(e);
                break;
            case Skills.P_SLAM: {
                boolean up = t < 0.4F;
                mix(rUA, up ? -2.9F : -0.5F, 0, 0.2F, e); mix(lUA, up ? -2.9F : -0.5F, 0, -0.2F, e);
                mix(rLA, up ? -0.2F : -0.6F, 0, 0, e); mix(lLA, up ? -0.2F : -0.6F, 0, 0, e);
                if (!up) crouch(e * 0.8F);
                break;
            }
            case Skills.P_RAISE:
                mix(rUA, -2.85F, 0, 0.45F, e); mix(lUA, -2.85F, 0, -0.45F, e);
                mix(rLA, -0.15F, 0, 0, e); mix(lLA, -0.15F, 0, 0, e);
                head.rotateAngleX -= 0.45F * e;
                upperTorso.rotateAngleX -= 0.15F * e;
                break;
            case Skills.P_GROUND:
                crouch(e);
                mix(rUA, -0.7F, 0, 0, e); mix(rLA, -0.15F, 0, 0, e);
                mix(lUA, -0.3F, 0, -0.3F, e);
                break;
            case Skills.P_DASH:
                upperTorso.rotateAngleX += 0.65F * e;
                mix(rUA, 1.2F, 0, 0.3F, e); mix(lUA, 1.2F, 0, -0.3F, e);
                mix(rUL, -0.9F, 0, 0, e); mix(lUL, 0.6F, 0, 0, e);
                mix(rLL, 0.4F, 0, 0, e); mix(lLL, 1.0F, 0, 0, e);
                break;
            case Skills.P_PUNCH: {
                float k = t < 0.3F ? -1 : 1;
                upperTorso.rotateAngleY += (k < 0 ? 0.5F : -0.45F) * e;
                mix(rUA, k < 0 ? -0.6F : -1.6F, 0, 0, e); mix(rLA, k < 0 ? -1.8F : 0, 0, 0, e);
                mix(lUA, k < 0 ? -1.2F : 0.5F, 0, 0, e); mix(lLA, k < 0 ? -0.2F : -1.6F, 0, 0, e);
                stance(e);
                break;
            }
            case Skills.P_SLASH: {
                float y = 1.1F - 2.4F * Math.min(1, t * 1.6F);
                mix(rUA, -1.45F, y, 0, e); mix(rLA, -0.2F, 0, 0, e);
                upperTorso.rotateAngleY += y * 0.45F * e;
                mix(lUA, -0.4F, 0, -0.3F, e);
                stance(e);
                break;
            }
            case Skills.P_THROW: {
                boolean wind = t < 0.35F;
                mix(rUA, wind ? -2.7F : -1.25F, 0, 0, e); mix(rLA, wind ? -1.3F : 0, 0, 0, e);
                upperTorso.rotateAngleY += (wind ? 0.4F : -0.35F) * e;
                mix(lUA, -0.9F, 0, -0.2F, e);
                break;
            }
            case Skills.P_GRAB:
                mix(rUA, -1.7F, 0, -0.15F, e); mix(rLA, -0.3F, 0, 0, e);
                upperTorso.rotateAngleY -= 0.25F * e;
                break;
            case Skills.P_GUARD:
                mix(rUA, -1.25F, -0.65F, 0, e); mix(rLA, -1.45F, 0, 0, e);
                mix(lUA, -1.25F, 0.65F, 0, e); mix(lLA, -1.45F, 0, 0, e);
                stance(e * 0.6F);
                break;
            default:
        }
    }

    private void stance(float e) {
        rUL.rotateAngleX += -0.35F * e; lUL.rotateAngleX += 0.35F * e;
        rLL.rotateAngleX += 0.45F * e; lLL.rotateAngleX += 0.3F * e;
        lowerTorso.rotationPointY += 0.8F * e * legK;
    }

    private void crouch(float e) {
        lowerTorso.rotationPointY += 4.0F * e * legK;
        upperTorso.rotateAngleX += 0.65F * e;
        rUL.rotateAngleX += -1.3F * e; lUL.rotateAngleX += -1.0F * e;
        rLL.rotateAngleX += 1.9F * e; lLL.rotateAngleX += 1.7F * e;
        rF.rotateAngleX += -0.6F * e; lF.rotateAngleX += -0.6F * e;
    }

    private static void mix(ModelRenderer m, float x, float y, float z, float e) {
        m.rotateAngleX += (x - m.rotateAngleX) * e;
        m.rotateAngleY += (y - m.rotateAngleY) * e;
        m.rotateAngleZ += (z - m.rotateAngleZ) * e;
    }

    /** Transformasi GL sampai ke telapak tangan kanan (untuk benda yang dipegang). */
    public void postRenderHand(float s) {
        lowerTorso.postRender(s);
        upperTorso.postRender(s);
        rUA.postRender(s);
        if ((kind & K_CRAB) != 0) { crab.postRender(s); GL11.glTranslatef(0, 0.15F, 0); }
        else { rLA.postRender(s); rH.postRender(s); }
    }
}
