package com.titan.kolosal;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class TitanConfig {
    public static float titanHealth = 3000F;
    public static float shifterHealth = 1500F;
    public static float titanAttackDamage = 30F;
    public static float explosionDamage = 40F;
    public static float explosionRadius = 20F;
    public static int craterRadius = 7;
    public static boolean explosionLightning = true;
    public static boolean trampleBlocks = true;
    public static float particleAmount = 1.0F;
    public static double walkSpeed = 0.32D;
    public static double shifterSpeed = 0.45D;
    public static float rodReisHealth = 6000F;
    public static float rodReisDamage = 26F;
    public static double rodReisSpeed = 0.22D;
    public static double rodReisSlamRadius = 30D;
    public static int rodReisStandCooldown = 420;
    public static double rodReisHeatRadius = 24.0D;
    public static float rodReisHeatDamage = 5.0F;
    public static boolean rodReisIgnite = true;
    public static boolean stepShake = true;

    public static void load(File file) {
        Configuration c = new Configuration(file);
        c.load();
        String g = "titan";
        titanHealth = (float) c.get(g, "titanHealth", 3000.0D, "HP titan liar").getDouble(3000.0D);
        shifterHealth = (float) c.get(g, "shifterHealth", 1500.0D, "HP titan saat pemain berubah").getDouble(1500.0D);
        titanAttackDamage = (float) c.get(g, "attackDamage", 30.0D, "Damage ayunan tangan titan").getDouble(30.0D);
        walkSpeed = c.get(g, "walkSpeed", 0.32D, "Kecepatan jalan titan liar (blok/tick)").getDouble(0.32D);
        shifterSpeed = c.get(g, "shifterSpeed", 0.45D, "Kecepatan jalan titan pemain (blok/tick)").getDouble(0.45D);
        trampleBlocks = c.get(g, "trampleBlocks", true, "Injakan titan menghancurkan daun/tanaman/kaca/kayu (ikut gamerule mobGriefing)").getBoolean(true);

        String rr = "rodreis";
        rodReisHealth = (float) c.get(rr, "health", 6000.0D, "HP Titan Rod Reis.").getDouble(6000.0D);
        rodReisDamage = (float) c.get(rr, "biteDamage", 26.0D, "Damage gigitan Rod Reis.").getDouble(26.0D);
        rodReisSpeed = c.get(rr, "crawlSpeed", 0.22D, "Kecepatan merangkak (blok/tick).", 0.02D, 2.0D).getDouble(0.22D);
        rodReisSlamRadius = c.get(rr, "slamRadius", 30.0D,
                "Radius hantaman badan saat dia berdiri 120 m lalu menjatuhkan diri.", 4.0D, 90.0D).getDouble(30.0D);
        rodReisStandCooldown = c.get(rr, "standCooldownTicks", 420,
                "Jeda sebelum dia berdiri lagi (tick, 20 = 1 detik).", 40, 12000).getInt(420);
        rodReisHeatRadius = c.get(rr, "heatRadius", 24.0D,
                "Jarak panas tubuh Rod Reis terasa (blok dari kulitnya). Makin dekat makin panas. 0 = mati.",
                0.0D, 96.0D).getDouble(24.0D);
        rodReisHeatDamage = (float) c.get(rr, "heatDamage", 5.0D,
                "Damage panas per detik saat menempel di kulitnya (berkurang menurut jarak).", 0.0D, 100.0D).getDouble(5.0D);
        rodReisIgnite = c.get(rr, "igniteBlocks", true,
                "Panasnya membakar daun/kayu/rumput di sekitar badannya (ikut gamerule mobGriefing).").getBoolean(true);

        String x = "explosion";
        explosionDamage = (float) c.get(x, "damage", 40.0D, "Damage ledakan transformasi di pusat").getDouble(40.0D);
        explosionRadius = (float) c.get(x, "radius", 20.0D, "Radius damage ledakan transformasi").getDouble(20.0D);
        craterRadius = c.get(x, "craterRadius", 7, "Radius kawah ledakan (0 = tanpa kawah). Ikut gamerule mobGriefing", 0, 16).getInt(7);
        explosionLightning = c.get(x, "lightning", true, "Petir visual saat transformasi").getBoolean(true);

        String p = "performance";
        stepShake = c.get(p, "stepShake", true, "Getaran kamera tiap langkah titan.").getBoolean(true);
        particleAmount = (float) c.get(p, "particleAmount", 1.0D, "Pengali jumlah partikel uap (0 = mati, 0.5 = hemat, 1 = normal, 2 = banyak)", 0.0D, 2.0D).getDouble(1.0D);

        if (c.hasChanged()) c.save();
    }
}
