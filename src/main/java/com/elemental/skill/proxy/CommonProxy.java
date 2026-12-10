package com.elemental.skill.proxy;

import com.elemental.skill.network.PacketAnim;
import com.elemental.skill.network.PacketSync;

public class CommonProxy {
    public void preInit() {}
    public void init() {}
    public void handleSync(PacketSync m) {}
    public void handleAnim(PacketAnim m) {}
}
