package com.elemental.skill.network;

import com.elemental.skill.data.ElementData;
import com.elemental.skill.data.Skills;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;

public class PacketCast implements IMessage {
    public int action;

    public PacketCast() {}
    public PacketCast(int action) { this.action = action; }

    @Override
    public void fromBytes(ByteBuf b) { action = b.readInt(); }

    @Override
    public void toBytes(ByteBuf b) { b.writeInt(action); }

    public static class Handler implements IMessageHandler<PacketCast, IMessage> {
        @Override
        public IMessage onMessage(PacketCast m, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            ElementData d = ElementData.get(p);
            if (m.action == 1) Skills.cycle(p, d);
            else Skills.cast(p, d);
            return null;
        }
    }
}
