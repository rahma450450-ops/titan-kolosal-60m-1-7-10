package com.elemental.skill.proxy;

import com.elemental.skill.client.*;
import com.elemental.skill.data.ElementData;
import com.elemental.skill.entity.*;
import com.elemental.skill.network.PacketSync;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityElementBolt.class, new RenderElementBolt());
        RenderingRegistry.registerEntityRenderingHandler(EntityLittleDemon.class, new RenderESMob(new ModelLittleDemon(), 0.3F, "iblis_kecil", 0.7F, false));
        RenderingRegistry.registerEntityRenderingHandler(EntityRyoji.class, new RenderESMob(new ModelBiped(0.0F, 0.0F, 64, 64), 0.5F, "ryoji", 1.0F, true));
        RenderingRegistry.registerEntityRenderingHandler(EntitySoulless.class, new RenderESMob(new ModelSoulless(), 0.6F, "tanpa_jiwa", 1.45F, true));
        RenderingRegistry.registerEntityRenderingHandler(EntityPortMonster.class, new RenderESMob(new ModelPortMonster(), 0.6F, "monster_pelabuhan", 1.1F, false));
    }

    @Override
    public void init() {
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_CAST);
        ClientRegistry.registerKeyBinding(ClientEvents.KEY_CYCLE);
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

    public static void apply(PacketSync m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        ElementData d = ElementData.get(mc.thePlayer);
        d.element = m.element; d.level = m.level; d.xp = m.xp; d.skill = m.skill; d.energy = m.energy; d.cooldown = m.cooldown;
    }
}
