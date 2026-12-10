package com.elemental.skill.proxy;

import com.elemental.skill.client.*;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.entity.*;
import com.elemental.skill.network.PacketAnim;
import com.elemental.skill.network.PacketSync;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {
    public static RenderR15 playerRender;

    @Override
    public void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityElementBolt.class, new RenderElementBolt());
        RenderingRegistry.registerEntityRenderingHandler(EntityHero.class, new RenderR15(new ModelR15(64, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F), 0.5F));
        RenderingRegistry.registerEntityRenderingHandler(EntityLittleDemon.class, new RenderR15(new ModelR15(64, 1.45F, 0.85F, 0.85F, 0.8F, 0.9F), 0.3F));
        RenderingRegistry.registerEntityRenderingHandler(EntitySoulless.class, new RenderR15(new ModelR15(64, 0.95F, 1.15F, 1.4F, 1.3F, 0.85F), 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(EntityIronWolf.class, new RenderBeast(0, "serigala_besi", 1.1F, 0.6F));
        RenderingRegistry.registerEntityRenderingHandler(EntityRazorMantis.class, new RenderBeast(1, "razor_mantis", 2.0F, 1.0F));
        RenderingRegistry.registerEntityRenderingHandler(EntityObsidianJuggernaut.class, new RenderBeast(2, "juggernaut", 2.6F, 2.0F));
    }

    @Override
    public void init() {
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_CAST);
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_CYCLE);
        playerRender = new RenderR15(new ModelR15(32, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F), 0.5F);
        playerRender.setRenderManager(RenderManager.instance);
        ClientEvents ev = new ClientEvents();
        MinecraftForge.EVENT_BUS.register(ev);
        FMLCommonHandler.instance().bus().register(ev);
    }

    @Override
    public void handleSync(final PacketSync m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) { ClientEvents.pending = m; return; }
        apply(m);
    }

    @Override
    public void handleAnim(PacketAnim m) { ClientAnim.set(m.entity, m.pose); }

    public static void apply(PacketSync m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        ElementData d = ElementData.get(mc.thePlayer);
        d.element = m.element; d.level = m.level; d.xp = m.xp; d.skill = m.skill; d.energy = m.energy; d.cooldown = m.cooldown;
    }
}
