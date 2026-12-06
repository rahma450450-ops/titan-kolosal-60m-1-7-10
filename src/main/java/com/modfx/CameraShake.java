package com.modfx;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Getaran kamera, dipakai bareng oleh mod nuklir dan titan.
 *
 * Hanya menggeser sudut KAMERA lewat EntityViewRenderEvent.CameraSetup, bukan arah pandang
 * pemain, jadi tidak mengganggu bidikan mouse. Jitternya memakai jam sistem supaya
 * terasa sama di FPS berapa pun.
 */
@SideOnly(Side.CLIENT)
public class CameraShake {
    private static boolean registered;
    private static float amp;
    private static float decay = 0.02F;

    public static void init() {
        if (registered) return;
        registered = true;
        CameraShake h = new CameraShake();
        MinecraftForge.EVENT_BUS.register(h);
        FMLCommonHandler.instance().bus().register(h);
    }

    /** amount 0..1 kira-kira, decayPerTick seberapa cepat redanya. */
    public static void add(float amount, float decayPerTick) {
        if (amount <= 0.0F) return;
        if (amount > amp) {
            amp = Math.min(1.2F, amount);
            decay = decayPerTick;
        }
    }

    /** Getaran dari sebuah titik di dunia, melemah menurut jarak ke pemain. */
    public static void addAt(double x, double y, double z, float strength, double range, float decayPerTick) {
        Entity view = Minecraft.getMinecraft().renderViewEntity;
        if (view == null || range <= 0.0D) return;
        double d = view.getDistance(x, y, z);
        if (d >= range) return;
        float f = (float) (1.0D - d / range);
        add(strength * f * f, decayPerTick);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            amp = 0.0F;
            return;
        }
        if (!mc.isGamePaused() && amp > 0.0F) amp = Math.max(0.0F, amp - decay);
    }

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (amp <= 0.0F) return;
        float t = (float) ((System.nanoTime() % 1000000000000L) / 1.0E9D);
        float a = amp * amp;
        e.roll += (Math.sin(t * 43.0F) * 0.65D + Math.sin(t * 17.3F) * 0.35D) * a * 5.5F;
        e.pitch += (Math.sin(t * 57.0F) * 0.6D + Math.sin(t * 23.7F) * 0.4D) * a * 2.6F;
        e.yaw += (Math.sin(t * 61.0F) * 0.6D + Math.sin(t * 19.1F) * 0.4D) * a * 2.6F;
    }
}
