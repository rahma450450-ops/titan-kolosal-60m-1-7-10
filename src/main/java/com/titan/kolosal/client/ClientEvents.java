package com.titan.kolosal.client;

import com.titan.kolosal.TitanKolosalMod;
import com.titan.kolosal.client.fx.TitanFX;
import com.titan.kolosal.entity.EntityTitanKolosal;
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
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

@SideOnly(Side.CLIENT)
public class ClientEvents {
    private static final String[] F_DIST = new String[] { "thirdPersonDistance", "field_78490_B" };
    private static final String[] F_DIST_TEMP = new String[] { "thirdPersonDistanceTemp", "field_78491_C" };
    private boolean cameraFar = false;
    private boolean cameraBroken = false;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        TitanFX.tick();
        Minecraft mc = Minecraft.getMinecraft();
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
