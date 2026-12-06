package com.modfx;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/**
 * Getaran kamera, dipakai bareng mod nuklir dan titan.
 *
 * Forge 1.7.10 belum punya event kamera, jadi caranya: geser sudut pandang tepat
 * sebelum frame digambar, lalu kembalikan lagi tepat sesudahnya. Jadi yang goyang
 * cuma gambarnya, arah bidikan tersimpan utuh di luar frame. Simpangannya sengaja
 * kecil (maksimal sekitar 2 derajat) supaya tidak mengganggu saat bertarung.
 */
@SideOnly(Side.CLIENT)
public class CameraShake {
    private static final float MAX_DEG = 2.2F;

    private static boolean registered;
    private static float amp;
    private static float decay = 0.02F;
    private static float appliedPitch, appliedYaw;

    public static void init() {
        if (registered) return;
        registered = true;
        FMLCommonHandler.instance().bus().register(new CameraShake());
    }

    /** amount 0..1, decayPerTick seberapa cepat redanya. */
    public static void add(float amount, float decayPerTick) {
        if (amount <= 0.0F) return;
        if (amount > amp) {
            amp = Math.min(1.0F, amount);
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
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            amp = 0.0F;
            return;
        }
        if (!mc.isGamePaused() && amp > 0.0F) amp = Math.max(0.0F, amp - decay);
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.renderViewEntity;
        if (view == null) {
            appliedPitch = appliedYaw = 0.0F;
            return;
        }
        restore(view);
        if (e.phase != TickEvent.Phase.START || amp <= 0.0F || mc.theWorld == null) return;

        float t = (float) ((System.nanoTime() % 1000000000000L) / 1.0E9D);
        float a = amp * amp * MAX_DEG;
        appliedPitch = (float) ((Math.sin(t * 57.0F) * 0.6D + Math.sin(t * 23.7F) * 0.4D) * a);
        appliedYaw = (float) ((Math.sin(t * 61.0F) * 0.6D + Math.sin(t * 19.1F) * 0.4D) * a);
        view.rotationPitch += appliedPitch;
        view.prevRotationPitch += appliedPitch;
        view.rotationYaw += appliedYaw;
        view.prevRotationYaw += appliedYaw;
    }

    /** Selalu dibersihkan dulu, supaya geseran tidak pernah menumpuk kalau ada frame yang gagal. */
    private static void restore(Entity view) {
        if (appliedPitch == 0.0F && appliedYaw == 0.0F) return;
        view.rotationPitch -= appliedPitch;
        view.prevRotationPitch -= appliedPitch;
        view.rotationYaw -= appliedYaw;
        view.prevRotationYaw -= appliedYaw;
        appliedPitch = appliedYaw = 0.0F;
    }
}
