package com.nuklir.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Salinan keadaan satu ledakan di client, diperbarui dari paket server tiap 10 tick
 * dan diteruskan sendiri di antaranya supaya gerakannya mulus.
 */
@SideOnly(Side.CLIENT)
public class ClientNuke {
    public final int id;
    public double x, y, z;
    public int age;
    public float wave, waveSpeed, emp, empSpeed, empMax;
    public int destroyR, fireR, cloudH = 800;
    public boolean dead;
    public int lastPacket;

    // status efek yang hanya sekali jalan
    public boolean flashDone, boomPlayed;
    public int nextFireSound, nextRumble;

    public ClientNuke(int id) {
        this.id = id;
    }

    /**
     * Ukuran awan jamur (lebar batang, topi, gumpalan). Diambil dari TINGGI awan, bukan radius
     * ledakan, supaya ledakan kecil 100 m tetap punya awan jamur 800 m yang proporsional.
     * Rasio 8,1 = tinggi/ukuran dari bentuk yang sudah diverifikasi lewat simulasi.
     */
    public int cloudR() {
        return Math.max(10, Math.round(this.cloudH / 8.1F));
    }

    /** Bola api yang terlihat: minimal sebesar bola api perusak, tapi sebanding dengan awannya. */
    public int visFire() {
        return Math.max(this.fireR, Math.round(cloudR() * 0.55F));
    }

    /** Skala relatif desain awal (ukuran 22 blok). Awan 800 m = ~4,5x. */
    public float scale() {
        return Math.max(1.0F, cloudR() / 22.0F);
    }

    /** Akar skala: dipakai untuk kecepatan dan durasi, supaya awan besar bergerak megah tapi tidak lambat sekali. */
    public float sq() {
        return (float) Math.sqrt(scale());
    }

    /** Lama awan jamur naik sampai puncak. */
    public int riseTicks() {
        return (int) (260 * sq());
    }

    /** Tinggi puncak awan jamur penuh (dari config server, bawaan 800). */
    public double topMax() {
        return this.cloudH;
    }

    /** Tinggi puncak awan jamur pada umur sekarang. */
    public double cloudTop(float pt) {
        float k = Math.min(1.0F, (this.age + pt) / riseTicks());
        k = 1.0F - (1.0F - k) * (1.0F - k) * (1.0F - k);
        return cloudR() * 0.8D + (topMax() - cloudR() * 0.8D) * k;
    }

    public int fireballHold() {
        return (int) (30 * sq());
    }

    public float waveAt(float pt) {
        return Math.min(this.destroyR, this.wave + this.waveSpeed * pt);
    }

    public float empAt(float pt) {
        return Math.min(this.empMax, this.emp + this.empSpeed * pt);
    }
}
