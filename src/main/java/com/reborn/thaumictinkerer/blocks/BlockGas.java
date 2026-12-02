package com.reborn.thaumictinkerer.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Invisible gas blocks, ported from the 1.7.10 {@code BlockGas}.
 *
 * <p>The cloud level lives in the block metadata: a fresh bottle drops a level 4 block,
 * every update pushes level-1 into the six neighbours and then settles to level 0.
 * Level 0 blocks never tick again, which is what makes the cloud permanent until a
 * gas remover clears it.</p>
 *
 * <p>Because the block reports itself as air, a gas of the other colour can be written
 * over it — exactly the "last one released wins" behaviour of the original.</p>
 */
public class BlockGas extends Block {

    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 4);
    public static final int MAX_LEVEL = 4;

    private final boolean glowing;

    public BlockGas(String name, boolean glowing) {
        super(Material.AIR);
        this.glowing = glowing;
        setHardness(0.0F);
        setResistance(0.0F);
        setLightOpacity(0);
        setTickRandomly(true);
        setDefaultState(blockState.getBaseState().withProperty(LEVEL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LEVEL, MathHelper.clamp(meta, 0, MAX_LEVEL));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LEVEL);
    }

    @Override
    public boolean isAir(IBlockState state, IBlockAccess world, BlockPos pos) {
        // Air semantics keep the gas invisible: the chunk renderer skips air
        // blocks entirely, which also keeps it away from Forge's unguarded
        // shouldSideBeRendered -> getBoundingBox deref (our selection box is
        // NULL_AABB, and tesselating this block would NPE the chunk builder --
        // the same vanilla null-deref family as the old pathfinding crash).
        // Every other air-like behaviour stays explicit.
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
    public boolean isCollidable() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        // Belt and braces: even if a modded pipeline ignores the air check,
        // never tesselate the gas (NULL_AABB would crash the chunk builder).
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public int getLightValue(IBlockState state) {
        return glowing ? 12 : 0;
    }

    /** Shadow gas eats the sky light around it, which is why it darkens an area. */
    @Override
    public int getLightOpacity(IBlockState state, IBlockAccess world, BlockPos pos) {
        return glowing ? 0 : 15;
    }

    @Override
    public List<net.minecraft.item.ItemStack> getDrops(IBlockAccess world, BlockPos pos,
                                                       IBlockState state, int fortune) {
        return Collections.emptyList();
    }

    @Override
    public boolean canDropFromExplosion(net.minecraft.world.Explosion explosion) {
        return false;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote) {
            return;
        }
        int level = state.getValue(LEVEL);
        if (level <= 0) {
            return; // tail of the cloud: permanent, as in the original
        }
        int next = level - 1;
        for (EnumFacing facing : EnumFacing.VALUES) {
            BlockPos side = pos.offset(facing);
            if (!world.isBlockLoaded(side)) {
                continue;
            }
            IBlockState there = world.getBlockState(side);
            if (there.getBlock() == this) {
                continue; // the original never rewrites its own gas
            }
            // Real blocks stop the cloud; air and the other colour's gas
            // (replaceable) are overwritten -- "last bottle released wins".
            if (!there.getBlock().isAir(there, world, side)
                    && !there.getBlock().isReplaceable(world, side)) {
                continue;
            }
            world.setBlockState(side, getDefaultState().withProperty(LEVEL, next), 2);
            world.scheduleUpdate(side, this, 10);
        }
        // Settle down to a permanent tail block.
        world.setBlockState(pos, state.withProperty(LEVEL, 0), 2);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (glowing) {
            // White smoke: a drifting cloud of puffs plus the odd sparkle.
            for (int i = 0; i < 2; i++) {
                world.spawnParticle(EnumParticleTypes.CLOUD,
                        pos.getX() + 0.15D + rand.nextDouble() * 0.7D,
                        pos.getY() + 0.15D + rand.nextDouble() * 0.7D,
                        pos.getZ() + 0.15D + rand.nextDouble() * 0.7D,
                        (rand.nextDouble() - 0.5D) * 0.01D,
                        0.01D + rand.nextDouble() * 0.02D,
                        (rand.nextDouble() - 0.5D) * 0.01D);
            }
            if (rand.nextFloat() < 0.4F) {
                world.spawnParticle(EnumParticleTypes.END_ROD,
                        pos.getX() + 0.2D + rand.nextDouble() * 0.6D,
                        pos.getY() + 0.2D + rand.nextDouble() * 0.6D,
                        pos.getZ() + 0.2D + rand.nextDouble() * 0.6D,
                        0.0D, 0.01D, 0.0D);
            }
        } else {
            // Black smoke: a thick billowing cloud that hides the cell.
            for (int i = 0; i < 3; i++) {
                world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
                        pos.getX() + 0.15D + rand.nextDouble() * 0.7D,
                        pos.getY() + 0.15D + rand.nextDouble() * 0.7D,
                        pos.getZ() + 0.15D + rand.nextDouble() * 0.7D,
                        (rand.nextDouble() - 0.5D) * 0.02D,
                        0.02D + rand.nextDouble() * 0.03D,
                        (rand.nextDouble() - 0.5D) * 0.02D);
            }
            if (rand.nextFloat() < 0.5F) {
                world.spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                        pos.getX() + 0.2D + rand.nextDouble() * 0.6D,
                        pos.getY() + 0.2D + rand.nextDouble() * 0.6D,
                        pos.getZ() + 0.2D + rand.nextDouble() * 0.6D,
                        0.0D, 0.03D, 0.0D);
            }
        }
    }
}
