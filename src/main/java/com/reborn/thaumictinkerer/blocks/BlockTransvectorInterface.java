package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.tiles.TileTransvectorInterface;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.SoundType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The classic TT transvector interface: forwards inventories and essentia. */
public class BlockTransvectorInterface extends Block {

    public BlockTransvectorInterface() {
        super(Material.IRON);
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World worldIn, IBlockState state) {
        return new TileTransvectorInterface();
    }

    @Override
    public int getLightValue(IBlockState state) {
        return 4;
    }
}
