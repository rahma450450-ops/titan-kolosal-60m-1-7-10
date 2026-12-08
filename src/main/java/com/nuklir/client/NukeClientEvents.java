package com.nuklir.client;

import org.lwjgl.opengl.GL11;

import com.nuklir.NuklirConfig;
import com.nuklir.client.fx.NukeFX;
import com.nuklir.client.render.NukeRender;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@SideOnly(Side.CLIENT)
public class NukeClientEvents {
    private static float flash = 0.0F;
    private static float flashDecay = 0.02F;

    /** Kilatan putih saat ledakan, makin lemah kalau jauh atau terhalang. */
    public static void triggerFlash(ClientNuke e) {
        if (!NuklirConfig.screenFlash) return;
        EntityClientPlayerMP p = Minecraft.getMinecraft().thePlayer;
        if (p == null) return;
        double range = Math.max(5000.0D, e.destroyR * 6.0D);
        double d = p.getDistance(e.x, e.y, e.z);
        if (d > range) return;
        float f = (float) (1.0D - d / range);
        // raytrace dari sisi pemain (chunk-nya pasti dimuat; vanilla berhenti setelah 200 blok)
        Vec3 from = Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ);
        Vec3 to = Vec3.createVectorHelper(e.x, e.y + e.fireR * 0.5D, e.z);
        if (p.worldObj.rayTraceBlocks(from, to) != null) f *= 0.25F;
        flash = Math.max(flash, Math.min(1.0F, f * 1.6F));
        flashDecay = 0.012F + 0.02F * (1.0F - f);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        NukeClientState.tick();
        NukeFX.tick();
        if (Minecraft.getMinecraft().theWorld == null) {
            flash = 0.0F;
            return;
        }
        if (!Minecraft.getMinecraft().isGamePaused() && flash > 0.0F) {
            flash = Math.max(0.0F, flash - flashDecay);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent e) {
        NukeRender.renderAll(e.partialTicks);
        NukeFX.render(e.partialTicks);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || flash <= 0.0F) return;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();
        float a = Math.min(1.0F, flash);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1.0F, 0.97F, 0.9F, a);
        t.addVertex(0.0D, h, 0.0D);
        t.addVertex(w, h, 0.0D);
        t.addVertex(w, 0.0D, 0.0D);
        t.addVertex(0.0D, 0.0D, 0.0D);
        t.draw();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
