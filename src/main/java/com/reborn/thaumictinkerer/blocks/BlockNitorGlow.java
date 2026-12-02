package com.reborn.thaumictinkerer.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The sourceless light left behind by the Leggings of the Burning Mantle.
 *
 * <p>Behaves like air: no collision, no selection for multiblock checks, replaced by
 * any block placed into it. It cannot be broken, drops nothing, and removes itself
 * five seconds after it appears. Light level 12 is deliberately below the threshold
 * that melts ice and snow.</p>
 */
public class BlockNitorGlow extends Block {

    private static final int LIGHT = 12;
    /** Five seconds. */
    private static final int LIFETIME = 100;

    public BlockNitorGlow() {
        super(Material.AIR);
        setBlockUnbreakable();
        setResistance(6000000.0F);
        setLightOpacity(0);
        setTickRandomly(false);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote) {
            world.scheduleBlockUpdate(pos, this, LIFETIME, 0);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.isRemote && world.getBlockState(pos).getBlock() == this) {
            world.setBlockToAir(pos);
        }
    }

    /* --------------------------------------------------------------- air-like */

    @Override
    public boolean isAir(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    /**
     * Must be empty as well: block targeting and the third-person camera ray trace
     * use {@code getBoundingBox}, not the collision box. A full-cube box here makes
     * the invisible light intercept the crosshair (block breaking looks broken) and
     * push the F5 camera into the player's head.
     */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    /** Never a ray-trace candidate: the light must not be targetable at all. */
    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean isSideSolid(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return false;
    }

    @Override
    public int getLightValue(IBlockState state) {
        return LIGHT;
    }

    /** Nothing to drop: the light simply disappears. */
    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (rand.nextInt(20) == 0) {
            world.spawnParticle(net.minecraft.util.EnumParticleTypes.END_ROD,
                    pos.getX() + 0.5D + (rand.nextDouble() - 0.5D) * 0.6D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D + (rand.nextDouble() - 0.5D) * 0.6D,
                    0.0D, 0.01D, 0.0D);
        }
    }
}
