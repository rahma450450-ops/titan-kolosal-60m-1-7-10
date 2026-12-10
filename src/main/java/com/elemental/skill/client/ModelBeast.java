package com.elemental.skill.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/** Rig monster berkaki empat / serangga: 0 = Serigala Besi, 1 = Razor Mantis, 2 = Obsidian Juggernaut. */
public class ModelBeast extends ModelBase {
    final int type;
    ModelRenderer body, neck, head, jaw, tailA, tailB;
    ModelRenderer[] legU = new ModelRenderer[6], legL = new ModelRenderer[6];
    ModelRenderer legRoot, scytheLU, scytheLL, scytheRU, scytheRL, abdomen, plate1, plate2, plate3, eyeL, eyeR;

    public ModelBeast(int type) {
        this.type = type;
        textureWidth = 64; textureHeight = 64;
        if (type == 0) wolf(); else if (type == 1) mantis(); else bear();
    }

    private ModelRenderer box(ModelRenderer parent, int u, int v, float px, float py, float pz, float x, float y, float z, int w, int h, int d) {
        ModelRenderer m = new ModelRenderer(this, u, v);
        m.setTextureSize(64, 64);
        m.addBox(x, y, z, w, h, d);
        m.setRotationPoint(px, py, pz);
        if (parent != null) parent.addChild(m);
        return m;
    }

    private void wolf() {
        body = box(null, 0, 0, 0, 10, 0, -4, -4, -9, 8, 8, 18);
        plate1 = box(body, 0, 26, 0, 0, 0, -5, -5.5F, -8, 10, 3, 8);
        plate2 = box(body, 0, 26, 0, 0, 0, -4.5F, -5, 1, 9, 2, 7);
        neck = box(body, 36, 0, 0, -2, -9, -3, -3, -4, 6, 6, 5);
        neck.rotateAngleX = -0.4F;
        head = box(neck, 36, 12, 0, -1, -4, -3.5F, -3, -6, 7, 6, 6);
        jaw = box(head, 36, 26, 0, 2, -6, -2, 0, -5, 4, 2, 5);
        box(head, 50, 26, 0, -2, -6, -2, -1, -5, 4, 3, 5);
        eyeL = box(head, 56, 40, 0, 0, 0, -3.6F, -1.5F, -6.1F, 2, 1, 1);
        eyeR = box(head, 56, 40, 0, 0, 0, 1.6F, -1.5F, -6.1F, 2, 1, 1);
        box(head, 0, 40, 0, 0, 0, -3, -6, -2, 2, 3, 2);
        box(head, 0, 40, 0, 0, 0, 1, -6, -2, 2, 3, 2);
        tailA = box(body, 0, 46, 0, -3, 9, -1, -1, 0, 2, 2, 9);
        tailA.rotateAngleX = 0.6F;
        float[][] p = {{-3, 3, -6}, {3, 3, -6}, {-3, 3, 6}, {3, 3, 6}};
        for (int i = 0; i < 4; i++) {
            legU[i] = box(body, 40, 40, p[i][0], p[i][1], p[i][2], -1.5F, 0, -1.5F, 3, 5, 3);
            legL[i] = box(legU[i], 40, 50, 0, 5, 0, -1.5F, 0, -1.5F, 3, 6, 3);
        }
    }

    private void mantis() {
        body = box(null, 0, 0, 0, 6, 0, -3, -3, -6, 6, 6, 12);
        body.rotateAngleX = -0.9F;
        abdomen = box(body, 0, 20, 0, 1, 6, -4, -3, 0, 8, 7, 14);
        abdomen.rotateAngleX = 1.0F;
        neck = box(body, 30, 0, 0, -2, -6, -1.5F, -1.5F, -6, 3, 3, 6);
        head = box(neck, 36, 12, 0, 0, -6, -4, -3, -3, 8, 5, 4);
        head.rotateAngleX = 0.9F;
        eyeL = box(head, 56, 40, 0, 0, 0, -4.5F, -3.5F, -2, 2, 2, 2);
        eyeR = box(head, 56, 40, 0, 0, 0, 2.5F, -3.5F, -2, 2, 2, 2);
        box(head, 0, 50, 0, 0, 0, -1, 2, -3.5F, 2, 2, 2);
        scytheLU = box(body, 40, 24, 3, -1, -5, -1, -1, -1, 2, 2, 10);
        scytheLL = box(scytheLU, 48, 40, 0, 0, 9, -0.5F, -10, -1, 1, 10, 2);
        scytheRU = box(body, 40, 24, -3, -1, -5, -1, -1, -1, 2, 2, 10);
        scytheRL = box(scytheRU, 48, 40, 0, 0, 9, -0.5F, -10, -1, 1, 10, 2);
        legRoot = box(null, 0, 0, 0, 10, 0, 0, 0, 0, 0, 0, 0);
        float[][] p = {{-2, 0, -3}, {2, 0, -3}, {-2, 0, 3}, {2, 0, 3}};
        for (int i = 0; i < 4; i++) {
            legU[i] = box(legRoot, 0, 44, p[i][0], p[i][1], p[i][2], -1, 0, -1, 2, 10, 2);
            legL[i] = box(legU[i], 8, 44, 0, 10, 0, -0.5F, 0, -0.5F, 1, 12, 1);
        }
    }

    private void bear() {
        body = box(null, 0, 0, 0, 10, 0, -7, -6, -11, 14, 12, 22);
        plate1 = box(body, 0, 36, 0, 0, 0, -8, -8, -10, 16, 4, 10);
        plate2 = box(body, 0, 36, 0, 0, 0, -7.5F, -7.5F, 0, 15, 3, 10);
        plate3 = box(body, 0, 50, 0, 0, 0, -8.5F, -5, -10, 3, 6, 8);
        box(body, 0, 50, 0, 0, 0, 5.5F, -5, -10, 3, 6, 8);
        head = box(body, 40, 36, 0, -3, -11, -5, -5, -8, 10, 9, 8);
        jaw = box(head, 44, 54, 0, 2, -8, -3, 0, -4, 6, 3, 4);
        box(head, 44, 54, 0, 0, 0, -3, -2, -12, 6, 4, 4);
        eyeL = box(head, 56, 40, 0, 0, 0, -4, -3, -8.2F, 2, 1, 1);
        eyeR = box(head, 56, 40, 0, 0, 0, 2, -3, -8.2F, 2, 1, 1);
        box(head, 0, 60, 0, 0, 0, -5, -7, -3, 3, 3, 1);
        box(head, 0, 60, 0, 0, 0, 2, -7, -3, 3, 3, 1);
        float[][] p = {{-4.5F, 5, -8}, {4.5F, 5, -8}, {-4.5F, 5, 8}, {4.5F, 5, 8}};
        for (int i = 0; i < 4; i++) {
            legU[i] = box(body, 40, 0, p[i][0], p[i][1], p[i][2], -3, 0, -3, 6, 5, 6);
            legL[i] = box(legU[i], 40, 14, 0, 5, 0, -3, 0, -3.5F, 6, 4, 7);
        }
    }

    @Override
    public void render(Entity e, float f, float f1, float f2, float f3, float f4, float s) {
        setRotationAngles(f, f1, f2, f3, f4, s, e);
        body.render(s);
        if (legRoot != null) legRoot.render(s);
    }

    @Override
    public void setRotationAngles(float f, float f1, float f2, float f3, float f4, float s, Entity e) {
        float a = f * (type == 2 ? 0.45F : 0.75F), sw = Math.min(1, f1);
        for (int i = 0; i < 4; i++) {
            if (legU[i] == null) continue;
            float ph = (i == 0 || i == 3) ? 0 : (float) Math.PI;
            float c = MathHelper.cos(a + ph);
            if (type == 1) {
                float side = i % 2 == 0 ? 1 : -1;
                legU[i].rotateAngleZ = side * 1.2F;
                legU[i].rotateAngleY = (i < 2 ? 0.5F : -0.5F) * side + c * 0.35F * sw;
                legL[i].rotateAngleZ = -side * 0.7F + Math.max(0, MathHelper.sin(a + ph)) * 0.25F * sw * side;
            } else {
                legU[i].rotateAngleX = c * 0.8F * sw;
                legL[i].rotateAngleX = Math.max(0, MathHelper.sin(a + ph + 1.2F)) * 0.9F * sw;
            }
        }
        float headY = f3 / 57.3F, headX = f4 / 57.3F;
        if (type == 0) {
            head.rotateAngleY = headY * 0.8F; head.rotateAngleX = headX * 0.6F + 0.4F;
            jaw.rotateAngleX = 0.1F + Math.max(0, MathHelper.sin(f2 * 0.3F)) * 0.15F + onGround * 1.2F;
            tailA.rotateAngleY = MathHelper.cos(f2 * 0.15F) * 0.3F;
            body.rotationPointY = 10 - Math.abs(MathHelper.sin(a)) * sw;
        } else if (type == 1) {
            head.rotateAngleY = headY * 0.8F;
            float strike = onGround > 0 ? MathHelper.sin(onGround * (float) Math.PI) : 0;
            scytheLU.rotateAngleX = -0.4F + strike * -1.4F + MathHelper.sin(f2 * 0.08F) * 0.05F;
            scytheRU.rotateAngleX = -0.4F + strike * -1.4F - MathHelper.sin(f2 * 0.08F) * 0.05F;
            scytheLL.rotateAngleX = 2.2F - strike * 1.5F;
            scytheRL.rotateAngleX = 2.2F - strike * 1.5F;
            abdomen.rotateAngleX = 1.0F + MathHelper.sin(f2 * 0.05F) * 0.04F;
        } else {
            head.rotateAngleY = headY * 0.6F; head.rotateAngleX = headX * 0.5F;
            jaw.rotateAngleX = 0.15F + onGround * 1.0F + Math.max(0, MathHelper.sin(f2 * 0.05F)) * 0.1F;
            body.rotateAngleZ = MathHelper.cos(a) * 0.05F * sw;
        }
    }
}
