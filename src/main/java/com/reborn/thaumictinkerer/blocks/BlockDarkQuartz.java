package com.reborn.thaumictinkerer.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.SoundType;

/** Original TT dark quartz: plain / chiseled / pillar variants became separate blocks. */
public class BlockDarkQuartz extends Block {

    public BlockDarkQuartz(String name) {
        super(Material.ROCK);
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 1);
    }
}
