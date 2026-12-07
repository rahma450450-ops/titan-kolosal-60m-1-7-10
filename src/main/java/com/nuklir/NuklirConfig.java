package com.nuklir;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class NuklirConfig {
    /** Kecepatan gelombang api dalam km/jam (permintaan user: 8). */
    public static double waveSpeedKmh = 8.0D;
    /** Radius kehancuran (blok = meter). Permintaan user: 3 km. */
    public static int destroyRadius = 100;
    /** Tinggi puncak awan jamur, terpisah dari radius ledakan (permintaan user: 800 m). */
    public static int cloudHeight = 800;
    /** Jangkauan detonator. Bawaan sejuta blok = praktis seluruh dunia. */
    public static int detonatorRange = 1000000;
    public static final int MAX_RADIUS = 4000;
    /** Bola api dan kawah ikut skala radius, jadi /nuklir 70 maupun 3000 tetap proporsional. */
    public static double fireballFraction = 0.12D;
    public static double craterFraction = 0.6D;
    public static int craterDepth = 40;
    public static double fireballSpeed = 8.0D;
    public static double empRadiusMultiplier = 2.5D;
    public static double empSpeedMultiplier = 8.0D;
    public static double thermalMultiplier = 1.6D;
    public static double radiationMultiplier = 1.15D;
    public static int falloutSeconds = 300;
    public static int[] fuseOptions = new int[] { 10, 30, 60, 180 };
    public static float blastDamage = 200.0F;
    public static double fireChance = 0.06D;
    public static boolean destroyBlocks = true;
    public static boolean emp = true;
    public static boolean screenFlash = true;
    public static int maxBlockOpsPerTick = 6000;
    public static float particleAmount = 1.0F;
    public static float cloudDensity = 1.0F;
    public static boolean cameraShake = true;
    public static String[] empExtraBlocks = new String[0];

    public static int fireballRadius(int destroyR) {
        return Math.max(4, Math.min(destroyR, (int) Math.round(Math.max(10.0D, destroyR * fireballFraction))));
    }

    public static int craterRadius(int destroyR) {
        return Math.min(destroyR, (int) Math.round(destroyR * craterFraction));
    }

    public static int clampRadius(int r) {
        return Math.max(8, Math.min(MAX_RADIUS, r));
    }

    /** Waktu ledak (tick) untuk pilihan ke-i. */
    public static int fuseTicks(int index) {
        int[] o = fuseOptions;
        if (o == null || o.length == 0) return 200;
        int i = ((index % o.length) + o.length) % o.length;
        return Math.max(20, Math.min(72000, o[i] * 20));
    }

    public static int fuseCount() {
        return fuseOptions == null || fuseOptions.length == 0 ? 1 : fuseOptions.length;
    }

    public static int fuseSeconds(int index) {
        return fuseTicks(index) / 20;
    }

    public static int defaultFuseTicks() {
        return fuseTicks(0);
    }

    /** Konversi km/jam → blok per tick: (km/jam ÷ 3,6) m/detik ÷ 20 tick. */
    public static double waveBlocksPerTick() {
        return Math.max(0.002D, waveSpeedKmh / 3.6D / 20.0D);
    }

    public static void load(File file) {
        Configuration c = new Configuration(file);
        c.load();

        String b = "ledakan";
        // kunci lama (versi radius 70) dibuang supaya nilai baru 3 km berlaku di config yang sudah ada
        for (String old : new String[] { "destroyRadius", "fireballRadius", "fireballSpeed", "craterRadius", "craterDepth",
                "radiusKehancuranBlok", "kawahPersenRadius", "kawahKedalamanBlok" }) {
            c.getCategory(b).remove(old);
        }
        waveSpeedKmh = c.get(b, "waveSpeedKmh", 8.0D,
                "Kecepatan gelombang api dalam km/jam. 8 = 0,111 blok/tick (100 m butuh ~45 detik).",
                0.1D, 5000.0D).getDouble(8.0D);
        destroyRadius = c.get(b, "radiusLedakanBlok", 100,
                "Radius kehancuran, dalam blok (1 blok = 1 meter). 100 = 100 m. Maksimal 4000.",
                8, MAX_RADIUS).getInt(100);
        cloudHeight = c.get(b, "tinggiAwanJamurBlok", 800,
                "Tinggi puncak awan jamur (blok = meter). Tidak tergantung radius ledakan.", 50, 4000).getInt(800);
        detonatorRange = c.get(b, "jangkauanDetonatorBlok", 1000000,
                "Jangkauan detonator jarak jauh. 1000000 = praktis seluruh dunia (dimensi yang sama).",
                16, 30000000).getInt(1000000);
        fireballFraction = c.get(b, "bolaApiPersenRadius", 0.12D,
                "Radius bola api = radius kehancuran x nilai ini (3000 -> 360 blok). Semua menguap di sini.",
                0.02D, 0.6D).getDouble(0.12D);
        fireballSpeed = c.get(b, "bolaApiKecepatan", 8.0D, "Kecepatan mekar bola api (blok/tick).", 0.5D, 64.0D).getDouble(8.0D);
        craterFraction = c.get(b, "lubangPersenRadius", 0.6D,
                "Radius lubang kawah = radius ledakan x nilai ini (100 -> lubang 60 blok, lebar 120 m). 0 = tanpa lubang.",
                0.0D, 1.0D).getDouble(0.6D);
        craterDepth = c.get(b, "lubangKedalamanBlok", 40, "Kedalaman lubang kawah di titik nol.", 0, 64).getInt(40);
        blastDamage = (float) c.get(b, "blastDamage", 200.0D, "Damage gelombang di pusat ledakan.").getDouble(200.0D);
        fireChance = c.get(b, "fireChance", 0.06D, "Peluang api tersisa per kolom yang dilewati.", 0.0D, 1.0D).getDouble(0.06D);
        destroyBlocks = c.get(b, "destroyBlocks", true, "Hancurkan blok. Ikut gamerule mobGriefing.").getBoolean(true);
        fuseOptions = c.get(b, "fuseOptionsSeconds", new int[] { 10, 30, 60, 180 },
                "Pilihan waktu ledak dalam detik. Klik kanan bom dengan tangan kosong untuk ganti.").getIntList();
        if (fuseOptions == null || fuseOptions.length == 0) fuseOptions = new int[] { 10, 30, 60, 180 };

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
        cameraShake = c.get(p, "cameraShake", true, "Getaran kamera saat ledakan dan saat gelombang api lewat.").getBoolean(true);
        cloudDensity = (float) c.get(p, "cloudDensity", 1.0D,
                "Ketebalan awan jamur dan gelombang api. 1 = tebal (bawaan), 1.5 = sangat tebal, 0.5 = tipis.",
                0.1D, 2.5D).getDouble(1.0D);

        if (c.hasChanged()) c.save();
    }
}
