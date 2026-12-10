package com.elemental.skill;

import net.minecraftforge.common.config.Configuration;
import java.io.File;

public class ESConfig {
    public static boolean griefing = false;
    public static int maxLevel = 50;
    public static float energyRegen = 0.3F;
    public static float xpMultiplier = 1.0F;
    public static float skillDamage = 1.0F;
    public static int spawnDemon = 3;
    public static int spawnPortMonster = 4;
    public static int oreChance = 4;
    public static boolean bossMessages = true;

    public static void load(File f) {
        Configuration c = new Configuration(f);
        c.load();
        griefing = c.getBoolean("griefing", "umum", false, "Ledakan jurus merusak blok?");
        maxLevel = c.getInt("maxLevel", "umum", 50, 1, 100, "Level elemen maksimal");
        energyRegen = c.getFloat("energyRegen", "umum", 0.3F, 0.0F, 5.0F, "Regenerasi energi per tick");
        xpMultiplier = c.getFloat("xpMultiplier", "umum", 1.0F, 0.0F, 20.0F, "Pengali XP elemen");
        skillDamage = c.getFloat("skillDamage", "umum", 1.0F, 0.1F, 10.0F, "Pengali damage jurus");
        spawnDemon = c.getInt("spawnIblisKecil", "spawn", 3, 0, 100, "Bobot spawn Iblis Kecil (0 = mati)");
        spawnPortMonster = c.getInt("spawnMonsterPelabuhan", "spawn", 4, 0, 100, "Bobot spawn Monster Pelabuhan (0 = mati)");
        oreChance = c.getInt("meteorOreChance", "dunia", 4, 0, 50, "1 dari N chunk punya Batu Meteor Elemental (0 = mati)");
        bossMessages = c.getBoolean("bossMessages", "umum", true, "Tampilkan dialog boss di chat");
        if (c.hasChanged()) c.save();
    }
}
