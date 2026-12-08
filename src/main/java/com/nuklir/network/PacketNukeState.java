package com.nuklir.network;

import com.nuklir.NuklirMod;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Keadaan satu ledakan, dikirim server ke semua pemain dalam jangkauan (bisa ribuan blok).
 *
 * Kenapa perlu paket sendiri: entity vanilla hanya dikirim ke pemain dalam jarak pandang
 * (~150 blok), padahal awan jamur ledakan 3 km harus kelihatan dari jauh dan dinding apinya
 * harus terlihat mendekat dari kilometer jauhnya.
 */
public class PacketNukeState implements IMessage {
    public static final int FLAG_DEAD = 1;

    public int id;
    public double x, y, z;
    public int age;
    public float wave, waveSpeed, emp, empSpeed, empMax;
    public int destroyR, fireR, cloudH;
    public int flags;

    public PacketNukeState() {
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(this.id);
        b.writeDouble(this.x);
        b.writeDouble(this.y);
        b.writeDouble(this.z);
        b.writeInt(this.age);
        b.writeFloat(this.wave);
        b.writeFloat(this.waveSpeed);
        b.writeFloat(this.emp);
        b.writeFloat(this.empSpeed);
        b.writeFloat(this.empMax);
        b.writeShort(this.destroyR);
        b.writeShort(this.fireR);
        b.writeShort(this.cloudH);
        b.writeByte(this.flags);
    }

    @Override
    public void fromBytes(ByteBuf b) {
        this.id = b.readInt();
        this.x = b.readDouble();
        this.y = b.readDouble();
        this.z = b.readDouble();
        this.age = b.readInt();
        this.wave = b.readFloat();
        this.waveSpeed = b.readFloat();
        this.emp = b.readFloat();
        this.empSpeed = b.readFloat();
        this.empMax = b.readFloat();
        this.destroyR = b.readShort();
        this.fireR = b.readShort();
        this.cloudH = b.readShort();
        this.flags = b.readByte();
    }

    /** Jalan di thread jaringan: cuma dititipkan, diproses di tick client. */
    public static class Handler implements IMessageHandler<PacketNukeState, IMessage> {
        @Override
        public IMessage onMessage(PacketNukeState msg, MessageContext ctx) {
            NuklirMod.proxy.onNukeState(msg);
            return null;
        }
    }
}
