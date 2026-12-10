package com.elemental.skill.client;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.Tessellator;

/**
 * Kotak yang memakai irisan vertikal dari tata letak skin standar Minecraft.
 * Dipakai untuk memecah lengan/kaki 12 piksel menjadi 3 bagian R15
 * (atas 6, bawah 4, tangan/kaki 2) tanpa merusak tekstur skin.
 */
public class SliceBox extends ModelBox {
    private final TexturedQuad[] q = new TexturedQuad[6];

    /**
     * @param u,v   asal UV kotak penuh di tekstur
     * @param uw,ud lebar & kedalaman UV kotak penuh
     * @param y0,uh awal irisan dan tinggi irisan (piksel UV)
     * @param x,y,z,gw,gh,gd posisi dan ukuran geometri (boleh beda dari UV)
     */
    public SliceBox(ModelRenderer r, int u, int v, int uw, int ud, int y0, int uh,
                    float x, float y, float z, float gw, float gh, float gd, float inflate, boolean mirror) {
        super(r, u, v, x, y, z, Math.max(1, (int) gw), Math.max(1, (int) gh), Math.max(1, (int) gd), inflate);
        float x2 = x + gw, y2 = y + gh, z2 = z + gd;
        x -= inflate; y -= inflate; z -= inflate; x2 += inflate; y2 += inflate; z2 += inflate;
        if (mirror) { float t = x2; x2 = x; x = t; }
        PositionTextureVertex a = new PositionTextureVertex(x, y, z, 0, 0);
        PositionTextureVertex b = new PositionTextureVertex(x2, y, z, 0, 8);
        PositionTextureVertex c = new PositionTextureVertex(x2, y2, z, 8, 8);
        PositionTextureVertex d = new PositionTextureVertex(x, y2, z, 8, 0);
        PositionTextureVertex e = new PositionTextureVertex(x, y, z2, 0, 0);
        PositionTextureVertex f = new PositionTextureVertex(x2, y, z2, 0, 8);
        PositionTextureVertex g = new PositionTextureVertex(x2, y2, z2, 8, 8);
        PositionTextureVertex h = new PositionTextureVertex(x, y2, z2, 8, 0);
        float tw = r.textureWidth, th = r.textureHeight;
        int s0 = v + ud + y0, s1 = s0 + uh;
        q[0] = new TexturedQuad(new PositionTextureVertex[]{f, b, c, g}, u + ud + uw, s0, u + ud + uw + ud, s1, tw, th);
        q[1] = new TexturedQuad(new PositionTextureVertex[]{a, e, h, d}, u, s0, u + ud, s1, tw, th);
        q[2] = new TexturedQuad(new PositionTextureVertex[]{f, e, a, b}, u + ud, v, u + ud + uw, v + ud, tw, th);
        q[3] = new TexturedQuad(new PositionTextureVertex[]{c, d, h, g}, u + ud + uw, v + ud, u + ud + uw + uw, v, tw, th);
        q[4] = new TexturedQuad(new PositionTextureVertex[]{b, a, d, c}, u + ud, s0, u + ud + uw, s1, tw, th);
        q[5] = new TexturedQuad(new PositionTextureVertex[]{e, f, g, h}, u + ud + uw + ud, s0, u + ud + uw + ud + uw, s1, tw, th);
        if (mirror) for (TexturedQuad t : q) t.flipFace();
    }

    @Override
    public void render(Tessellator t, float scale) {
        for (TexturedQuad x : q) x.draw(t, scale);
    }
}
