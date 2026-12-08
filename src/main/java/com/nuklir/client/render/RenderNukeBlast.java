package com.nuklir.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/**
 * Entity ledakan sendiri tidak digambar: bola api, kubah kejut, dan awan jamur digambar
 * oleh {@link NukeRender} dari paket server, supaya kelihatan sampai kilometer jauhnya.
 * Renderer kosong ini tetap didaftarkan agar Minecraft tidak menggambar kotak putih bawaan.
 */
@SideOnly(Side.CLIENT)
public class RenderNukeBlast extends Render {
    public RenderNukeBlast() {
        this.shadowSize = 0.0F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
