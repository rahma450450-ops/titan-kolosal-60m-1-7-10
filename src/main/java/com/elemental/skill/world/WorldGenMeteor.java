package com.elemental.skill.world;

import com.elemental.skill.ESConfig;
import com.elemental.skill.ElementalSkill;
import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenMinable;

import java.util.Random;

public class WorldGenMeteor implements IWorldGenerator {
    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkProvider gen, IChunkProvider prov) {
        if (w.provider.dimensionId != 0) return;
        if (ESConfig.oreChance <= 0 || r.nextInt(ESConfig.oreChance) != 0) return;
        int x = cx * 16 + r.nextInt(16), z = cz * 16 + r.nextInt(16), y = 5 + r.nextInt(40);
        new WorldGenMinable(ElementalSkill.meteorOre, 3 + r.nextInt(3), Blocks.stone).generate(w, r, x, y, z);
    }
}
