package com.elemental.skill;

public enum Element {
    FIRE("Api", "Flame Manipulation", 0xFF7A1A,
        new String[]{"Bola Api", "Micro-Thruster", "Crimson Edge", "Thermal Overcharge", "Compressed Flare: True Dragon Fang"},
        new int[]{1, 3, 8, 12, 20}, new int[]{10, 8, 22, 30, 70}, new int[]{12, 14, 30, 200, 120}),
    ICE("Es", "Ice Manipulation", 0x80D8FF,
        new String[]{"Ice Lance", "Ice Pillar", "Ice Cage", "Frost Domain"},
        new int[]{1, 5, 10, 18}, new int[]{10, 18, 25, 50}, new int[]{12, 30, 60, 160}),
    WIND("Angin", "Wind Manipulation", 0x9CF0C8,
        new String[]{"Gale Cutter", "Wind Dash", "Wind Bind", "Tornado"},
        new int[]{1, 3, 10, 18}, new int[]{10, 8, 22, 50}, new int[]{12, 14, 60, 160}),
    THUNDER("Petir", "Thunder Sovereign", 0xB890FF,
        new String[]{"Thunder Spear", "Thunder Step", "Electromagnetic Domain"},
        new int[]{1, 6, 20}, new int[]{15, 14, 80}, new int[]{20, 24, 240}),
    GRAVITY("Gravitasi", "Gravity Control", 0x8A6ACC,
        new String[]{"Gravity Press", "Gravity Pull", "Melayang"},
        new int[]{1, 6, 12}, new int[]{18, 16, 12}, new int[]{30, 30, 100}),
    MIST("Kabut", "Sleeping Mist", 0xD6A8FF,
        new String[]{"Sleeping Mist", "Mist Veil"},
        new int[]{1, 8}, new int[]{20, 30}, new int[]{60, 300}),
    METAL("Logam", "Metal Manipulation", 0xC0C8D4,
        new String[]{"Steel Chains", "Plate Shield", "Metal Shards"},
        new int[]{1, 5, 10}, new int[]{16, 22, 16}, new int[]{60, 300, 20});

    public final String nameId, title;
    public final int color;
    public final String[] skills;
    public final int[] reqLevel, cost, cooldown;

    Element(String nameId, String title, int color, String[] skills, int[] reqLevel, int[] cost, int[] cooldown) {
        this.nameId = nameId; this.title = title; this.color = color; this.skills = skills;
        this.reqLevel = reqLevel; this.cost = cost; this.cooldown = cooldown;
    }

    public static Element get(int i) {
        if (i < 0 || i >= values().length) return null;
        return values()[i];
    }

    public static Element byName(String s) {
        for (Element e : values()) {
            if (e.nameId.equalsIgnoreCase(s) || e.name().equalsIgnoreCase(s)) return e;
        }
        return null;
    }
}
