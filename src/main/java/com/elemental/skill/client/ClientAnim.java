package com.elemental.skill.client;

import com.elemental.skill.data.Skills;
import net.minecraft.client.Minecraft;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/** Menyimpan pose jurus terakhir tiap entity (dikirim server lewat PacketAnim). */
public class ClientAnim {
    static final Map<Integer, long[]> map = new ConcurrentHashMap<Integer, long[]>();

    public static void set(int id, int pose) {
        if (Minecraft.getMinecraft().theWorld == null) return;
        map.put(id, new long[]{pose, Minecraft.getMinecraft().theWorld.getTotalWorldTime()});
    }

    static int dur(int pose) {
        switch (pose) {
            case Skills.P_RAISE: case Skills.P_GUARD: case Skills.P_SLAM: case Skills.P_GROUND: return 18;
            case Skills.P_GRAB: return 22;
            default: return 12;
        }
    }

    /** @return {pose, progress 0..1} atau null */
    public static float[] get(int id, float pt) {
        long[] v = map.get(id);
        if (v == null || Minecraft.getMinecraft().theWorld == null) return null;
        float t = (Minecraft.getMinecraft().theWorld.getTotalWorldTime() - v[1] + pt) / dur((int) v[0]);
        if (t >= 1 || t < 0) { map.remove(id); return null; }
        return new float[]{v[0], t};
    }
}
