package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The light the Bright Nitor leaves above its carrier (官方 1.12.2 的
 * {@code BlockNitorVapor}）：透明、无碰撞、无粒子，亮度 15。
 *
 * <p>Placed at the player's eye height while the item sits in their inventory
 * (or the awakened leggings are worn), it keeps itself alive by re-scheduling a
 * tick every two seconds as long as a carrier stands next to it; once nobody
 * does, it vanishes. Because it reports replaceable, a real block placed into
 * the cell removes it, and a gas-phial cloud overwrites it — "last one wins".</p>
 */
public class BlockNitorGas extends Block {

    /** Seconds of life without a carrier nearby, in ticks (user spec: 2 s). */
    public static final int LIFETIME = 40;

    public BlockNitorGas() {
        super(Material.AIR);
        setHardness(0.0F);
        setResistance(0.0F);
        setLightOpacity(0);
        setTickRandomly(false);
        setDefaultState(blockState.getBaseState());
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

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        // Never tesselate: an invisible, non-colliding light. NULL_AABB would
        // crash Forge's unguarded shouldSideBeRendered if a model existed.
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public int getLightValue(IBlockState state) {
        return 15;
    }

    @Override
    public List<ItemStack> getDrops(IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        return Collections.emptyList();
    }

    @Override
    public boolean canDropFromExplosion(net.minecraft.world.Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            world.scheduleUpdate(pos, this, LIFETIME);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote) {
            return;
        }
        List<EntityPlayer> players = world.getEntitiesWithinAABB(EntityPlayer.class,
                new AxisAlignedBB(pos).grow(1.0D));
        boolean kept = false;
        for (EntityPlayer player : players) {
            if (carriesNitor(player)) {
                kept = true;
                break;
            }
        }
        if (!kept) {
            world.setBlockToAir(pos);
            return;
        }
        world.scheduleUpdate(pos, this, LIFETIME);
    }

    /** Someone holding the nitor, or wearing the light-emitting leggings. */
    private static boolean carriesNitor(EntityPlayer player) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (!stack.isEmpty() && stack.getItem() == ModItems.brightNitor) {
                return true;
            }
        }
        ItemStack legs = player.getItemStackFromSlot(
                net.minecraft.inventory.EntityEquipmentSlot.LEGS);
        return !legs.isEmpty() && legs.getItem() == ModItems.awakenedLegs;
    }
}
