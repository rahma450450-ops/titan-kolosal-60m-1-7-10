package com.titan.kolosal.client;

import org.lwjgl.opengl.GL11;

import com.titan.kolosal.TitanConfig;
import com.titan.kolosal.TitanKolosalMod;
import com.titan.kolosal.client.fx.TitanFX;
import com.titan.kolosal.entity.EntityTitanKolosal;
import com.titan.kolosal.entity.EntityTitanRodReis;
import com.titan.kolosal.entity.ITitanBody;
import com.titan.kolosal.item.ItemODMAntiTitanBlade;
import com.titan.kolosal.network.PacketTitan;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@SideOnly(Side.CLIENT)
public class ClientEvents {
    private static final String[] F_DIST = new String[] { "thirdPersonDistance", "field_78490_B" };
    private static final String[] F_DIST_TEMP = new String[] { "thirdPersonDistanceTemp", "field_78491_C" };
    private boolean cameraFar = false;
    private boolean cameraBroken = false;
    /** Seberapa panas yang dirasakan pemain dari tubuh Rod Reis, 0..1 (dihaluskan). */
    private float heat = 0.0F, prevHeat = 0.0F;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        TitanFX.tick();
        Minecraft mc = Minecraft.getMinecraft();
        updateHeat(mc);
        boolean far = mc.thePlayer != null && mc.thePlayer.ridingEntity instanceof EntityTitanKolosal;
        if (far != this.cameraFar && !this.cameraBroken) {
            this.cameraFar = far;
            // kamera orang ketiga dijauhkan saat menjadi titan
            float d = far ? 42.0F : 4.0F;
            try {
                ReflectionHelper.setPrivateValue(EntityRenderer.class, mc.entityRenderer, d, F_DIST);
                ReflectionHelper.setPrivateValue(EntityRenderer.class, mc.entityRenderer, d, F_DIST_TEMP);
            } catch (Throwable t) {
                this.cameraBroken = true;
            }
        }
    }

    private void updateHeat(Minecraft mc) {
        this.prevHeat = this.heat;
        float want = 0.0F;
        double hr = TitanConfig.rodReisHeatRadius;
        if (mc.thePlayer != null && mc.theWorld != null && hr > 0.0D) {
            EntityClientPlayerMP p = mc.thePlayer;
            for (Object o : mc.theWorld.loadedEntityList) {
                if (!(o instanceof EntityTitanRodReis)) continue;
                EntityTitanRodReis t = (EntityTitanRodReis) o;
                if (t.isDead || t.getDistanceSqToEntity(p) > 200.0D * 200.0D) continue;
                double d = t.distanceToBody(p.posX, p.boundingBox.minY + p.height * 0.5D, p.posZ);
                if (d < hr) want = Math.max(want, (float) (1.0D - d / hr));
            }
        }
        this.heat += (want - this.heat) * 0.12F;
        if (this.heat < 0.002F) this.heat = 0.0F;
    }

    /** Pinggir layar membara oranye saat dekat Rod Reis; makin dekat makin pekat dan berdenyut. */
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        float h = this.prevHeat + (this.heat - this.prevHeat) * e.partialTicks;
        if (h <= 0.0F) return;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution sr = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        double w = sr.getScaledWidth_double(), ht = sr.getScaledHeight_double();
        float pulse = 0.85F + 0.15F * (float) Math.sin((mc.theWorld != null ? mc.theWorld.getTotalWorldTime() : 0) * 0.35D + e.partialTicks * 0.35D);
        float edge = Math.min(0.85F, h * 0.95F * pulse);
        float tint = h * h * 0.28F;
        double bw = w * (0.18D + 0.22D * h), bh = ht * (0.18D + 0.22D * h);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // rona oranye tipis di seluruh layar
        t.setColorRGBA_F(1.0F, 0.42F, 0.08F, tint);
        t.addVertex(0.0D, ht, 0.0D);
        t.addVertex(w, ht, 0.0D);
        t.addVertex(w, 0.0D, 0.0D);
        t.addVertex(0.0D, 0.0D, 0.0D);
        // empat pinggiran: pekat di tepi, memudar ke tengah
        edgeQuad(t, 0.0D, 0.0D, w, 0.0D, w - bw, bh, bw, bh, edge);          // atas
        edgeQuad(t, w, ht, 0.0D, ht, bw, ht - bh, w - bw, ht - bh, edge);    // bawah
        edgeQuad(t, 0.0D, ht, 0.0D, 0.0D, bw, bh, bw, ht - bh, edge);        // kiri
        edgeQuad(t, w, 0.0D, w, ht, w - bw, ht - bh, w - bw, bh, edge);      // kanan
        t.draw();
        if (cull) GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Trapesium: dua titik luar (pekat) lalu dua titik dalam (bening). */
    private static void edgeQuad(Tessellator t, double ox0, double oy0, double ox1, double oy1,
            double ix1, double iy1, double ix0, double iy0, float a) {
        t.setColorRGBA_F(1.0F, 0.30F, 0.04F, a);
        t.addVertex(ox0, oy0, 0.0D);
        t.addVertex(ox1, oy1, 0.0D);
        t.setColorRGBA_F(1.0F, 0.55F, 0.10F, 0.0F);
        t.addVertex(ix1, iy1, 0.0D);
        t.addVertex(ix0, iy0, 0.0D);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent e) {
        TitanFX.render(e.partialTicks);
    }

    /** Pemain yang sedang menjadi titan tidak dirender (ada di dalam kepala titan). */
    @SubscribeEvent
    public void onRenderPlayer(RenderPlayerEvent.Pre e) {
        if (e.entityPlayer.ridingEntity instanceof EntityTitanKolosal) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate || (e.button != 0 && e.button != 1)) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityClientPlayerMP p = mc.thePlayer;
        if (p == null || mc.theWorld == null || mc.currentScreen != null) return;

        // mode titan: klik kiri pukul, klik kanan uap
        if (p.ridingEntity instanceof EntityTitanKolosal) {
            TitanKolosalMod.network.sendToServer(new PacketTitan(e.button == 0 ? PacketTitan.PUNCH : PacketTitan.STEAM,
                    p.ridingEntity.getEntityId()));
            if (e.button == 0) p.swingItem();
            e.setCanceled(true);
            return;
        }
        if (e.button != 0) return;

        // raytrace kustom: vanilla tidak bisa mengenai bagian atas entity setinggi 60 blok
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.entityHit instanceof ITitanBody) return;

        ItemStack held = p.getCurrentEquippedItem();
        double reach = mc.playerController.getBlockReachDistance();
        if (held != null && held.getItem() instanceof ItemODMAntiTitanBlade) reach += 2.5D;
        Vec3 eye = p.getPosition(1.0F);
        Vec3 look = p.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        double best = reach;
        if (mop != null && mop.typeOfHit != MovingObjectPosition.MovingObjectType.MISS && mop.hitVec != null) {
            best = Math.min(best, mop.hitVec.distanceTo(eye));
        }
        EntityLivingBase hit = null;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (!(o instanceof ITitanBody) || !(o instanceof EntityLivingBase)) continue;
            EntityLivingBase t = (EntityLivingBase) o;
            if (t.isDead || t.getHealth() <= 0.0F || t.riddenByEntity == p) continue;
            if (t.getDistanceSqToEntity(p) > 140.0D * 140.0D) continue;
            for (AxisAlignedBB b : ((ITitanBody) t).getPartBoxes()) {
                double d;
                if (b.isVecInside(eye)) {
                    d = 0.0D;
                } else {
                    MovingObjectPosition h = b.calculateIntercept(eye, end);
                    if (h == null) continue;
                    d = h.hitVec.distanceTo(eye);
                }
                if (d < best) {
                    best = d;
                    hit = t;
                }
            }
        }
        if (hit != null) {
            p.swingItem();
            TitanKolosalMod.network.sendToServer(new PacketTitan(PacketTitan.HIT, hit.getEntityId()));
            e.setCanceled(true);
        }
    }
}
