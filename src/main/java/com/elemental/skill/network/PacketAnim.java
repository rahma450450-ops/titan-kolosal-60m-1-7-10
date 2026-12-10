package com.elemental.skill.network;

import com.elemental.skill.ElementalSkill;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Pose animasi R15 (tunjuk, tinju, banting, dsb) untuk entity mana pun. */
public class PacketAnim implements IMessage {
    public int entity, pose, color;

    public PacketAnim() {}
    public PacketAnim(int entity, int pose, int color) { this.entity = entity; this.pose = pose; this.color = color; }

    @Override
    public void fromBytes(ByteBuf b) { entity = b.readInt(); pose = b.readByte(); color = b.readInt(); }

    @Override
    public void toBytes(ByteBuf b) { b.writeInt(entity); b.writeByte(pose); b.writeInt(color); }

    public static class Handler implements IMessageHandler<PacketAnim, IMessage> {
        @Override
        public IMessage onMessage(PacketAnim m, MessageContext ctx) {
            ElementalSkill.proxy.handleAnim(m);
            return null;
        }
    }
}
