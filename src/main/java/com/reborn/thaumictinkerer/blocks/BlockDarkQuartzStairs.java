package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;

/** Dark quartz stairs. */
public class BlockDarkQuartzStairs extends BlockStairs {

    public BlockDarkQuartzStairs(String name, IBlockState baseState) {
        super(baseState);
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setHardness(3.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 1);
        setLightOpacity(0);
        useNeighborBrightness = true;
    }
}
