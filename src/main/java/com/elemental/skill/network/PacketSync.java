package com.elemental.skill.network;

import com.elemental.skill.ElementalSkill;
import com.elemental.skill.data.ElementData;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketSync implements IMessage {
    public int element, level, xp, skill, cooldown;
    public float energy;

    public PacketSync() {}

    public PacketSync(ElementData d) {
        element = d.element; level = d.level; xp = d.xp; skill = d.skill; energy = d.energy; cooldown = Math.max(d.cooldown, d.skill < d.cds.length ? d.cds[d.skill] : 0);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        element = b.readInt(); level = b.readInt(); xp = b.readInt(); skill = b.readInt(); energy = b.readFloat(); cooldown = b.readInt();
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(element); b.writeInt(level); b.writeInt(xp); b.writeInt(skill); b.writeFloat(energy); b.writeInt(cooldown);
    }

    public static class Handler implements IMessageHandler<PacketSync, IMessage> {
        @Override
        public IMessage onMessage(PacketSync m, MessageContext ctx) {
            ElementalSkill.proxy.handleSync(m);
            return null;
        }
    }
}
