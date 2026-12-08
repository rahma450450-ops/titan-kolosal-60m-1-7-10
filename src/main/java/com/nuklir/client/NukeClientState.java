package com.nuklir.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.nuklir.network.PacketNukeState;
import com.nuklir.proxy.ClientProxy;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;

/** Semua ledakan yang sedang terlihat oleh client ini. */
@SideOnly(Side.CLIENT)
public class NukeClientState {
    private static final ConcurrentLinkedQueue<PacketNukeState> INBOX = new ConcurrentLinkedQueue<PacketNukeState>();
    public static final Map<Integer, ClientNuke> NUKES = new HashMap<Integer, ClientNuke>();
    private static int clock;

    /** Dipanggil dari thread jaringan. */
    public static void receive(PacketNukeState p) {
        INBOX.add(p);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            INBOX.clear();
            NUKES.clear();
            return;
        }
        clock++;
        PacketNukeState p;
        while ((p = INBOX.poll()) != null) {
            ClientNuke n = NUKES.get(Integer.valueOf(p.id));
            if ((p.flags & PacketNukeState.FLAG_DEAD) != 0) {
                NUKES.remove(Integer.valueOf(p.id));
                continue;
            }
            if (n == null) {
                n = new ClientNuke(p.id);
                // pemain yang baru masuk di tengah ledakan tidak perlu kilatan/dentuman awal
                n.flashDone = p.age > 40;
                NUKES.put(Integer.valueOf(p.id), n);
            }
            n.x = p.x;
            n.y = p.y;
            n.z = p.z;
            n.age = p.age;
            n.wave = p.wave;
            n.waveSpeed = p.waveSpeed;
            n.emp = p.emp;
            n.empSpeed = p.empSpeed;
            n.empMax = p.empMax;
            n.destroyR = p.destroyR;
            n.fireR = p.fireR;
            n.cloudH = p.cloudH;
            n.lastPacket = clock;
        }
        if (mc.isGamePaused()) return;
        for (Iterator<ClientNuke> it = NUKES.values().iterator(); it.hasNext();) {
            ClientNuke n = it.next();
            if (clock - n.lastPacket > 200) { // server diam terlalu lama (keluar jangkauan / dimensi lain)
                it.remove();
                continue;
            }
            ClientProxy.nukeTick(n);
            n.age++;
            n.wave = n.waveAt(1.0F);
            n.emp = n.empAt(1.0F);
        }
    }
}
