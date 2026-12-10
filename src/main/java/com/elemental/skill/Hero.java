package com.elemental.skill;

/** Semua karakter Elemental Skill Musim 1-2. */
public enum Hero {
    RENJI("Renji Kurosawa", 1.00F, 0, Element.RENJI, 20, 70, 6, "Hari ini aku tidak akan menyentuh Limit Breaker sedikit pun."),
    KAITO("Kaito Hoshino", 1.02F, 0, Element.KAITO, 18, 60, 5, "Jangan mati konyol, bodoh!"),
    YUNA("Yuna Mizuki", 0.95F, 0, Element.YUNA, 14, 50, 4, "Terlambat! Wind Cutter!"),
    TAKERU("Takeru Shinohara", 1.04F, 0, Element.TAKERU, 16, 55, 4, "...dan tanganmu itu terbuat dari logam."),
    GENDA("Kapten Daiki Genda", 1.13F, 0, Element.GENDA, 34, 140, 9, "Kalian punya waktu tepat dua minggu di Sektor Nol ini."),
    QABU("Qabu Tenci", 1.10F, 0, null, 0, 180, 16, "Oi, bocah-bocah Sektor Nol! Jangan cuma melongo!"),
    RUKNO("Rukno", 0.86F, 0, null, 0, 40, 5, "Catatan: target tidak peka. Tingkat keberhasilan: nol persen."),
    RIKU("Riku", 1.01F, 0, Element.RIKU, 22, 55, 5, "Demi makan siang yang bukan mi instan!!"),
    SORA("Sora", 1.00F, 0, Element.SORA, 22, 50, 4, "Kabut sudah aktif! Maju, Riku!"),
    KURO("Kuro", 1.02F, 0, Element.KURO, 22, 50, 6, "Sstt! Nanti ketahuan!"),
    JIRO("Jiro", 1.03F, 0, Element.JIRO, 22, 55, 5, "Jangan lupakan aku, Nona Angin!"),
    RYOJI("Ryoji Tachibana", 1.08F, 1, Element.RYOJI, 38, 320, 10, "Aku Ryoji Tachibana, pemimpin Ordo Kurotsuki."),
    HAYATO("Hayato Kurose", 1.18F, 1, Element.HAYATO, 26, 240, 12, "Tahan tekananku, bocah!"),
    AOI("Aoi Kanzaki", 0.95F, 1, Element.AOI, 24, 150, 8, "Sepertinya sekolah ini jauh lebih seru dari yang kubayangkan."),
    HARUTO("Haruto Takahashi", 0.98F, 2, null, 0, 20, 1, "Tapi itu Kurosawa! Renji Kurosawa!"),
    SHIORI("Shiori Fujimoto", 0.92F, 2, null, 0, 20, 1, "Kurosawa-kun... kamu baik-baik saja?"),
    KURODA("Direktur Jenderal Kuroda", 1.00F, 2, null, 0, 30, 1, "Terima kasih telah menyelamatkan Tokyo, Crimson Dragon."),
    SATO("Inspektur Kenji Sato", 1.02F, 2, null, 0, 30, 2, "Detektif sepertiku selalu curiga, Kurosawa."),
    MORITA("Pak Morita", 1.00F, 2, null, 0, 20, 1, "Sistem administrasi pemerintahan zaman Meiji dimulai dari..."),
    HONDA("Pak Honda", 1.08F, 2, null, 0, 30, 2, "Jangan cuma berdiri diam, gerak semuanya!");

    public final String display, line;
    public final float scale;
    /** 0 = Sektor Nol / sekutu, 1 = Ordo Kurotsuki (boss), 2 = warga sipil */
    public final int faction;
    public final Element power;
    public final int level, hp, attack;

    Hero(String display, float scale, int faction, Element power, int level, int hp, int attack, String line) {
        this.display = display; this.scale = scale; this.faction = faction; this.power = power;
        this.level = level; this.hp = hp; this.attack = attack; this.line = line;
    }

    public String key() { return name().toLowerCase(); }
    public boolean boss() { return faction == 1; }
    public boolean civil() { return faction == 2; }
    public boolean ordoExec() { return this == RIKU || this == SORA || this == KURO || this == JIRO; }

    public static Hero get(int i) { return i < 0 || i >= values().length ? RENJI : values()[i]; }
}
