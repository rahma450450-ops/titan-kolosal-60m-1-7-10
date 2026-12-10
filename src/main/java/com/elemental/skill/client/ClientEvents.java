package com.elemental.skill.client;

import com.elemental.skill.Element;
import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.network.PacketCast;
import com.elemental.skill.network.PacketSync;
import com.elemental.skill.proxy.ClientProxy;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import com.elemental.skill.ESConfig;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class ClientEvents {
    public static final KeyBinding KEY_CAST = new KeyBinding("key.es_cast", Keyboard.KEY_R, "key.categories.elementalskill");
    public static final KeyBinding KEY_CYCLE = new KeyBinding("key.es_cycle", Keyboard.KEY_G, "key.categories.elementalskill");
    public static PacketSync pending;
    private static float playerPt = 0;
    private static boolean inside = false;

    @SubscribeEvent
    public void playerPre(RenderPlayerEvent.Pre e) { playerPt = e.partialRenderTick; }

    /** Pemain dirender dengan rig R15 (bisa dimatikan di config). */
    @SubscribeEvent
    public void livingPre(RenderLivingEvent.Pre e) {
        if (!ESConfig.r15Player || inside || !(e.entity instanceof AbstractClientPlayer) || !(e.renderer instanceof RenderPlayer)) return;
        if (ClientProxy.playerRender == null) return;
        e.setCanceled(true);
        inside = true;
        try {
            ClientProxy.playerRender.doRender(e.entity, e.x, e.y, e.z, e.entity.rotationYaw, playerPt);
        } finally {
            inside = false;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (pending != null) { ClientProxy.apply(pending); pending = null; }
        if (mc.currentScreen != null) return;
        while (KEY_CAST.isPressed()) ElementalSkill.net.sendToServer(new PacketCast(0));
        while (KEY_CYCLE.isPressed()) ElementalSkill.net.sendToServer(new PacketCast(1));
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ElementData d = ElementData.get(mc.thePlayer);
        Element el = d.el();
        if (el == null) return;
        FontRenderer f = mc.fontRenderer;
        int x = 4, y = 4, w = 104;
        int col = el.color | 0xFF000000;
        Gui.drawRect(x - 2, y - 2, x + w + 2, y + 40, 0x90000000);
        Gui.drawRect(x - 2, y - 2, x, y + 40, col);
        f.drawStringWithShadow(el.title, x + 3, y, col);
        f.drawStringWithShadow("Lv. " + d.level, x + 3, y + 10, 0xFFFFFF);
        // XP bar
        float xpP = Math.min(1F, d.xp / (float) d.xpNeeded());
        Gui.drawRect(x + 40, y + 12, x + w, y + 16, 0xFF202020);
        Gui.drawRect(x + 40, y + 12, x + 40 + (int) ((w - 40) * xpP), y + 16, 0xFF7CFC6A);
        // energy bar
        float enP = Math.min(1F, d.energy / d.maxEnergy());
        Gui.drawRect(x + 3, y + 21, x + w, y + 26, 0xFF202020);
        Gui.drawRect(x + 3, y + 21, x + 3 + (int) ((w - 3) * enP), y + 26, 0xFF35B8FF);
        String sk = el.skills[Math.min(d.skill, el.skills.length - 1)];
        if (f.getStringWidth(sk) > w - 3) sk = f.trimStringToWidth(sk, w - 10) + "..";
        f.drawStringWithShadow(d.cooldown > 0 ? "§7" + sk + " (" + (d.cooldown / 20 + 1) + "s)" : "§e" + sk, x + 3, y + 29, 0xFFFFFF);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }
}
