package com.nuklir;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class NuklirConfig {
    /** Kecepatan gelombang api dalam km/jam (permintaan user: 8). */
    public static double waveSpeedKmh = 8.0D;
    public static int destroyRadius = 70;
    public static int fireballRadius = 22;
    public static int craterRadius = 26;
    public static int craterDepth = 16;
    public static double fireballSpeed = 2.5D;
    public static double empRadiusMultiplier = 2.5D;
    public static double empSpeedMultiplier = 8.0D;
    public static double thermalMultiplier = 1.6D;
    public static double radiationMultiplier = 1.15D;
    public static int falloutSeconds = 300;
    public static int fuseTicks = 100;
    public static float blastDamage = 200.0F;
    public static double fireChance = 0.06D;
    public static boolean destroyBlocks = true;
    public static boolean emp = true;
    public static boolean screenFlash = true;
    public static int maxBlockOpsPerTick = 6000;
    public static float particleAmount = 1.0F;
    public static String[] empExtraBlocks = new String[0];

    /** Konversi km/jam → blok per tick: (km/jam ÷ 3,6) m/detik ÷ 20 tick. */
    public static double waveBlocksPerTick() {
        return Math.max(0.002D, waveSpeedKmh / 3.6D / 20.0D);
    }

    public static void load(File file) {
        Configuration c = new Configuration(file);
        c.load();

        String b = "ledakan";
        waveSpeedKmh = c.get(b, "waveSpeedKmh", 8.0D,
                "Kecepatan gelombang api dalam km/jam. 8 = 0,111 blok/tick (radius 70 butuh ~31 detik).",
                0.1D, 5000.0D).getDouble(8.0D);
        destroyRadius = c.get(b, "destroyRadius", 70, "Radius kehancuran gelombang api (blok).", 8, 192).getInt(70);
        fireballRadius = c.get(b, "fireballRadius", 22, "Radius bola api, semuanya menguap di sini.", 2, 120).getInt(22);
        fireballSpeed = c.get(b, "fireballSpeed", 2.5D, "Kecepatan mekar bola api (blok/tick).", 0.05D, 32.0D).getDouble(2.5D);
        craterRadius = c.get(b, "craterRadius", 26, "Radius kawah (0 = tanpa kawah).", 0, 192).getInt(26);
        craterDepth = c.get(b, "craterDepth", 16, "Kedalaman kawah di titik nol.", 0, 64).getInt(16);
        blastDamage = (float) c.get(b, "blastDamage", 200.0D, "Damage gelombang di pusat ledakan.").getDouble(200.0D);
        fireChance = c.get(b, "fireChance", 0.06D, "Peluang api tersisa per kolom yang dilewati.", 0.0D, 1.0D).getDouble(0.06D);
        destroyBlocks = c.get(b, "destroyBlocks", true, "Hancurkan blok. Ikut gamerule mobGriefing.").getBoolean(true);
        fuseTicks = c.get(b, "fuseTicks", 100, "Lama sumbu bom setelah dinyalakan (tick, 20 = 1 detik).", 1, 2400).getInt(100);

        String e = "emp";
        emp = c.get(e, "enabled", true, "Gelombang kejut mematikan elektronik (redstone & mesin).").getBoolean(true);
        empRadiusMultiplier = c.get(e, "radiusMultiplier", 2.5D,
                "Radius EMP = destroyRadius x nilai ini. EMP jauh lebih luas dari ledakannya.", 1.0D, 8.0D).getDouble(2.5D);
        empSpeedMultiplier = c.get(e, "speedMultiplier", 8.0D,
                "Kecepatan gelombang kejut = kecepatan gelombang api x nilai ini.", 1.0D, 200.0D).getDouble(8.0D);
        empExtraBlocks = c.get(e, "extraBlocks", new String[0],
                "Blok mod lain yang ikut rusak kena EMP, format \"modid:nama_blok\" (lihat F3+H).").getStringList();

        String r = "radiasi";
        thermalMultiplier = c.get(r, "thermalMultiplier", 1.6D,
                "Radius radiasi panas (kilatan membakar) = destroyRadius x nilai ini.", 1.0D, 8.0D).getDouble(1.6D);
        radiationMultiplier = c.get(r, "falloutMultiplier", 1.15D,
                "Radius zona radiasi sisa = destroyRadius x nilai ini.", 0.0D, 8.0D).getDouble(1.15D);
        falloutSeconds = c.get(r, "falloutSeconds", 300, "Lama zona radiasi bertahan (detik). 0 = mati.", 0, 36000).getInt(300);

        String p = "performa";
        maxBlockOpsPerTick = c.get(p, "maxBlockOpsPerTick", 6000,
                "Batas perubahan blok per tick. Turunkan kalau server ngelag, naikkan kalau mau cepat.", 200, 100000).getInt(6000);
        particleAmount = (float) c.get(p, "particleAmount", 1.0D,
                "Pengali partikel (0 = mati, 0.5 = hemat, 1 = normal, 2 = banyak).", 0.0D, 2.0D).getDouble(1.0D);
        screenFlash = c.get(p, "screenFlash", true, "Kilatan putih di layar saat meledak.").getBoolean(true);

        if (c.hasChanged()) c.save();
    }
}
