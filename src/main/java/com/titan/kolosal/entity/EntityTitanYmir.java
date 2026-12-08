package com.titan.kolosal.entity;

import net.minecraft.world.World;

/**
 * Titan Ymir Fritz: titan pertama, sumber semua titan.
 *
 * Tubuh, ukuran (60 m), AI, tengkuk, injakan, uap panas, dan ledakan transformasinya sama dengan
 * Titan Kolosal; yang beda adalah wujudnya (model wanita berambut panjang + texture sendiri)
 * dan suaranya yang lebih tinggi. Karena turunan EntityTitanKolosal, ia tidak menyerang titan lain.
 */
public class EntityTitanYmir extends EntityTitanKolosal {

    public EntityTitanYmir(World world) {
        super(world);
    }

    @Override
    protected float getSoundPitch() {
        return 0.7F + this.rand.nextFloat() * 0.1F;
    }
}
