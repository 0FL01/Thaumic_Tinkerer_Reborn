package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.Config;
import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.tiles.TileBedrockPortal;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/** Portal left behind when an awakened ichor tool breaks bedrock at the bottom of the world. */
public class BlockBedrockPortal extends Block implements ITileEntityProvider {

    public BlockBedrockPortal() {
        super(Material.PORTAL);
        setRegistryName(ThaumicTinkererReborn.MODID, "bedrock_portal");
        setTranslationKey(ThaumicTinkererReborn.MODID + ".bedrock_portal");
        setHardness(-1.0F);
        setResistance(6000000.0F);
        setLightLevel(0.75F);
        setCreativeTab(null);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileBedrockPortal();
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, net.minecraft.entity.player.EntityPlayer player) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return true;
    }

    public boolean isEnabled() {
        return Config.enableBedrockDimension;
    }
}
