package com.elemental.skill.block;

import com.elemental.skill.ElementalSkill;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Random;

public class BlockMeteorOre extends Block {
    public BlockMeteorOre() {
        super(Material.rock);
        setHardness(4.0F);
        setResistance(12.0F);
        setLightLevel(0.6F);
        setStepSound(soundTypeStone);
        setBlockName("es_meteor_ore");
        setBlockTextureName(ElementalSkill.MODID + ":meteor_ore");
        setCreativeTab(ElementalSkill.tab);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> out = new ArrayList<ItemStack>();
        Random r = w.rand;
        out.add(new ItemStack(ElementalSkill.orb, 1, r.nextInt(com.elemental.skill.Element.values().length)));
        if (r.nextInt(3) == 0) out.add(new ItemStack(ElementalSkill.beastCore, 1, 0));
        return out;
    }

    @Override
    public int getExpDrop(net.minecraft.world.IBlockAccess w, int meta, int fortune) { return 15; }
}
