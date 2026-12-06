package com.nuklir.proxy;

import com.nuklir.entity.EntityNukePrimed;
import com.nuklir.network.PacketNukeState;

public class CommonProxy {
    public void init() {
    }

    /** Server: tidak dipakai. Client: dititipkan ke antrean visual ledakan. */
    public void onNukeState(PacketNukeState msg) {
    }

    public void primedClientTick(EntityNukePrimed e) {
    }
}
