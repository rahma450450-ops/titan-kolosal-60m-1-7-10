package com.titan.kolosal.network;

import com.titan.kolosal.entity.EntityTitanKolosal;
import com.titan.kolosal.entity.ITitanBody;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

/** Client → server: serang titan (raytrace kustom) atau aksi saat menjadi titan. */
public class PacketTitan implements IMessage {
    public static final int HIT = 0;
    public static final int PUNCH = 1;
    public static final int STEAM = 2;

    public int action;
    public int entityId;

    public PacketTitan() {
    }

    public PacketTitan(int action, int entityId) {
        this.action = action;
        this.entityId = entityId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = buf.readByte();
        this.entityId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(this.action);
        buf.writeInt(this.entityId);
    }

    public static class Handler implements IMessageHandler<PacketTitan, IMessage> {
        @Override
        public IMessage onMessage(PacketTitan m, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().playerEntity;
            if (p == null || p.isDead) return null;
            Entity e = p.worldObj.getEntityByID(m.entityId);
            if (!(e instanceof ITitanBody)) return null;
            if (m.action == HIT) {
                if (p.ridingEntity == null && e.isEntityAlive() && ((ITitanBody) e).canPlayerReach(p)) {
                    p.attackTargetEntityWithCurrentItem(e);
                }
            } else if (e instanceof EntityTitanKolosal) {
                ((EntityTitanKolosal) e).handleRiderAction(p, m.action);
            }
            return null;
        }
    }
}
