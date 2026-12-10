package com.elemental.skill;

/** Set kekuatan elemen, persis seperti di cerita Elemental Skill Musim 1-2. */
public enum Element {
    RENJI("api", "Flame Manipulation", "Renji Kurosawa", 0xFF7A1A,
        new String[]{"Flame Burst", "Thermal Shock", "Micro-Thruster: Step Zero", "Crimson Edge", "Compressed Flare", "Thermal Overcharge", "Compressed Flare: True Dragon Fang", "Limit Breaker: Fire Dragon Punch"},
        new int[]{1, 2, 8, 8, 8, 10, 20, 5}, new int[]{10, 14, 6, 18, 16, 30, 70, 0}, new int[]{12, 30, 10, 24, 16, 200, 160, 2400}),
    KAITO("es", "Frost Manipulation", "Kaito Hoshino", 0x7FD0FF,
        new String[]{"Ice Lance", "Frost Crawl", "Pilar Es", "Ice Cage", "Pedang Es", "Glacial Prison"},
        new int[]{1, 4, 6, 10, 12, 16}, new int[]{12, 14, 12, 25, 15, 45}, new int[]{14, 30, 40, 60, 200, 140}),
    YUNA("angin", "Wind Manipulation", "Yuna Mizuki", 0x3DCF8E,
        new String[]{"Wind Cutter", "Pijakan Angin", "Wind Bind", "Gale Cutter"},
        new int[]{1, 3, 8, 12}, new int[]{10, 8, 22, 35}, new int[]{10, 14, 60, 80}),
    TAKERU("logam", "Metal Manipulation", "Takeru Shinohara", 0xC0C8D4,
        new String[]{"Rantai Baja", "Perisai Pelat Besi", "Barikade Melayang", "Kendali Logam"},
        new int[]{1, 4, 8, 14}, new int[]{16, 20, 16, 30}, new int[]{50, 200, 20, 90}),
    GENDA("tanah", "Earth Manipulation", "Kapten Daiki Genda", 0xB08A50,
        new String[]{"Pilar Tanah", "Perisai Granit", "Getaran Tanah", "Tectonic Fortress: Gaia's Rampart"},
        new int[]{1, 5, 10, 30}, new int[]{14, 20, 28, 90}, new int[]{24, 160, 80, 600}),
    RYOJI("petir", "Thunder Sovereign", "Ryoji Tachibana", 0xB890FF,
        new String[]{"Thunder Spear", "Langkah Kilat", "Perisai Petir", "Electromagnetic Domain", "Electromagnetic Domain - Full Output"},
        new int[]{1, 6, 10, 25, 38}, new int[]{15, 14, 18, 60, 100}, new int[]{18, 24, 160, 300, 600}),
    HAYATO("gravitasi", "Gravity Manipulation", "Hayato Kurose", 0x8A6ACC,
        new String[]{"Gravity Press", "Gravity Slam", "Gravity Pull", "Bola Gravitasi", "Gravity Field: Triple Weight"},
        new int[]{1, 4, 8, 12, 20}, new int[]{18, 14, 16, 22, 50}, new int[]{30, 24, 30, 40, 240}),
    AOI("bayangan_kinetik", "Shadow Kinetic", "Aoi Kanzaki", 0x30C0D8,
        new String[]{"Proyektil Kinetik", "Tebasan Bayangan", "Serap Kinetik"},
        new int[]{1, 5, 12}, new int[]{12, 16, 30}, new int[]{12, 24, 200}),
    RIKU("api_biru", "Api Biru", "Riku", 0x3A6AFF,
        new String[]{"Azure Flame Stream", "Azure Flame Net"},
        new int[]{1, 6}, new int[]{8, 24}, new int[]{6, 60}),
    SORA("kabut", "Kabut", "Sora", 0xB48CE0,
        new String[]{"Sleeping Mist", "Kabut Racun"},
        new int[]{1, 6}, new int[]{20, 26}, new int[]{60, 80}),
    KURO("bayangan", "Bayangan", "Kuro", 0x505068,
        new String[]{"Bilah Bayangan", "Langkah Bayangan"},
        new int[]{1, 6}, new int[]{12, 16}, new int[]{14, 40}),
    JIRO("sonik", "Sonik", "Jiro", 0xF0D050,
        new String[]{"Sonic Stun", "Sonic Wave"},
        new int[]{1, 6}, new int[]{14, 22}, new int[]{30, 30});

    public final String nameId, title, owner;
    public final int color;
    public final String[] skills;
    public final int[] reqLevel, cost, cooldown;

    Element(String nameId, String title, String owner, int color, String[] skills, int[] req, int[] cost, int[] cd) {
        this.nameId = nameId; this.title = title; this.owner = owner; this.color = color;
        this.skills = skills; this.reqLevel = req; this.cost = cost; this.cooldown = cd;
    }

    public static Element get(int i) {
        if (i < 0 || i >= values().length) return null;
        return values()[i];
    }

    public static Element byName(String s) {
        for (Element e : values()) if (e.nameId.equalsIgnoreCase(s) || e.name().equalsIgnoreCase(s)) return e;
        return null;
    }
}
