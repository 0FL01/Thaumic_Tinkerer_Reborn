package com.reborn.thaumictinkerer.items.tools;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Shared block-shape logic for the awakened ichor tools.
 *
 * <p>Every shape is oriented from the player's point of view: the axis is the
 * dominant axis of the vector from the player's eyes to the block being mined,
 * and the sign is the direction the player is looking along that axis. Mining a
 * block above the head therefore digs a column upwards, mining a floor block
 * digs downwards, and mining a wall digs into the wall.</p>
 *
 * <p>Mining itself only asks two questions about a candidate block: is it inside
 * the shape, and can this tool harvest it (material + harvest level). The block
 * does not have to match the block that was originally hit, which is what makes
 * a column of dirt mine through the grass sitting on top of it.</p>
 */
public final class ToolShapes {

    /** A view direction snapped to one of the three block axes. */
    public static final class ViewDir {

        public final EnumFacing.Axis axis;
        public final int sign;

        ViewDir(EnumFacing.Axis axis, int sign) {
            this.axis = axis;
            this.sign = sign;
        }
    }

    private ToolShapes() {
    }

    /**
     * Which way "into the block" points for this player.
     *
     * <p>Uses the face the player is actually aiming at, so digging the underside
     * of a block above the head runs upwards and digging the top of a floor block
     * runs downwards. If the ray trace does not land on the block being mined
     * (odd reach, another block in the way) it falls back to the dominant axis of
     * the eye-to-block vector.</p>
     */
    public static ViewDir view(EntityPlayer player, BlockPos pos) {
        RayTraceResult hit = player.rayTrace(6.0D, 1.0F);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && pos.equals(hit.getBlockPos())) {
            EnumFacing side = hit.sideHit;
            int sign = side.getAxis() == EnumFacing.Axis.X ? -side.getXOffset()
                    : side.getAxis() == EnumFacing.Axis.Y ? -side.getYOffset()
                    : -side.getZOffset();
            if (sign != 0) {
                return new ViewDir(side.getAxis(), sign);
            }
        }

        Vec3d eye = player.getPositionEyes(1.0F);
        double dx = pos.getX() + 0.5D - eye.x;
        double dy = pos.getY() + 0.5D - eye.y;
        double dz = pos.getZ() + 0.5D - eye.z;
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);
        if (ay >= ax && ay >= az) {
            return new ViewDir(EnumFacing.Axis.Y, dy >= 0.0D ? 1 : -1);
        }
        if (ax >= az) {
            return new ViewDir(EnumFacing.Axis.X, dx >= 0.0D ? 1 : -1);
        }
        return new ViewDir(EnumFacing.Axis.Z, dz >= 0.0D ? 1 : -1);
    }

    /** 5x5 (radius 2) or any odd square plane lying flat against the view axis. */
    public static void plane(World world, BlockPos origin, EnumFacing.Axis axis, int radius,
                             EntityPlayer player, ItemStack stack, @Nullable Material[] materials,
                             @Nullable Predicate<IBlockState> filter, boolean collect) {
        plane(world, origin, axis, radius, player, stack, materials, filter, collect, false);
    }

    /** Plane variant that may also strip unbreakable blocks (see tryMine). */
    public static void plane(World world, BlockPos origin, EnumFacing.Axis axis, int radius,
                             EntityPlayer player, ItemStack stack, @Nullable Material[] materials,
                             @Nullable Predicate<IBlockState> filter, boolean collect,
                             boolean allowUnbreakable) {
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                BlockPos target;
                switch (axis) {
                    case X:
                        target = origin.add(0, a, b);
                        break;
                    case Y:
                        target = origin.add(a, 0, b);
                        break;
                    default:
                        target = origin.add(a, b, 0);
                        break;
                }
                if (!target.equals(origin)) {
                    tryMine(world, target, player, stack, materials, filter, collect, allowUnbreakable);
                }
            }
        }
    }

    /** A straight run of blocks going away from the player, starting one block in. */
    public static void line(World world, BlockPos origin, EnumFacing.Axis axis, int sign, int length,
                            EntityPlayer player, ItemStack stack, @Nullable Material[] materials,
                            @Nullable Predicate<IBlockState> filter, boolean collect) {
        line(world, origin, axis, sign, length, player, stack, materials, filter, collect, false);
    }

    /** Line variant that may also strip unbreakable blocks (see tryMine). */
    public static void line(World world, BlockPos origin, EnumFacing.Axis axis, int sign, int length,
                            EntityPlayer player, ItemStack stack, @Nullable Material[] materials,
                            @Nullable Predicate<IBlockState> filter, boolean collect,
                            boolean allowUnbreakable) {
        for (int i = 1; i <= length; i++) {
            tryMine(world, offset(origin, axis, i * sign), player, stack, materials, filter,
                    collect, allowUnbreakable);
        }
    }

    /** A bar of blocks centred on the origin, running both ways along the view axis. */
    public static void column(World world, BlockPos origin, EnumFacing.Axis axis, int radius,
                              EntityPlayer player, ItemStack stack, @Nullable Material[] materials,
                              @Nullable Predicate<IBlockState> filter, boolean collect) {
        for (int i = -radius; i <= radius; i++) {
            if (i != 0) {
                tryMine(world, offset(origin, axis, i), player, stack, materials, filter, collect);
            }
        }
    }

    /** A (2r+1)^3 cube centred on the origin. */
    public static void cube(World world, BlockPos origin, int radius, EntityPlayer player,
                            ItemStack stack, @Nullable Material[] materials,
                            @Nullable Predicate<IBlockState> filter, boolean collect) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos target = origin.add(dx, dy, dz);
                    if (!target.equals(origin)) {
                        tryMine(world, target, player, stack, materials, filter, collect);
                    }
                }
            }
        }
    }

    /**
     * Flood fill every connectable neighbour of the origin that matches the
     * filter, capped so a giant modded tree cannot hang the server.
     */
    public static void chain(World world, BlockPos origin, int limit, EntityPlayer player,
                             ItemStack stack, @Nullable Predicate<IBlockState> filter, boolean collect) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        int mined = 0;
        while (!queue.isEmpty() && mined < limit) {
            BlockPos pos = queue.poll();
            for (EnumFacing facing : EnumFacing.values()) {
                BlockPos next = pos.offset(facing);
                if (!seen.add(next)) {
                    continue;
                }
                if (filter != null && !filter.test(world.getBlockState(next))) {
                    continue;
                }
                if (tryMine(world, next, player, stack, null, filter, collect)) {
                    mined++;
                    queue.add(next);
                }
            }
        }
    }

    private static BlockPos offset(BlockPos pos, EnumFacing.Axis axis, int amount) {
        switch (axis) {
            case X:
                return pos.add(amount, 0, 0);
            case Y:
                return pos.add(0, amount, 0);
            default:
                return pos.add(0, 0, amount);
        }
    }

    /**
     * Mines one block if the tool can harvest it. Returns true when the block was
     * removed.
     */
    public static boolean tryMine(World world, BlockPos pos, EntityPlayer player, ItemStack stack,
                                  @Nullable Material[] materials, @Nullable Predicate<IBlockState> filter,
                                  boolean collect) {
        return tryMine(world, pos, player, stack, materials, filter, collect, false);
    }

    /**
     * Mines one block if the tool can harvest it. With {@code allowUnbreakable}
     * the awakened tools may also strip bedrock -- which then drops as items
     * (the awakened pick spec: connected bedrock becomes drops in line/area
     * modes, while the directly-hit bedrock never drops).
     */
    public static boolean tryMine(World world, BlockPos pos, EntityPlayer player, ItemStack stack,
                                  @Nullable Material[] materials, @Nullable Predicate<IBlockState> filter,
                                  boolean collect, boolean allowUnbreakable) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        boolean unbreakableBedrock = allowUnbreakable && block == net.minecraft.init.Blocks.BEDROCK;
        if (block.isAir(state, world, pos)) {
            return false;
        }
        if (state.getBlockHardness(world, pos) < 0.0F && !unbreakableBedrock) {
            return false;
        }
        if (state.getMaterial().isLiquid()) {
            return false;
        }
        if (materials != null && !unbreakableBedrock && !matches(state.getMaterial(), materials)) {
            return false;
        }
        if (filter != null && !filter.test(state)) {
            return false;
        }
        if (!block.canHarvestBlock(world, pos, player)) {
            return false;
        }
        // Never eat containers: their contents would be lost by destroyBlock(pos, false).
        if (world.getTileEntity(pos) != null) {
            return false;
        }
        if (collect) {
            collect(world, pos, state, player, stack, unbreakableBedrock);
        } else if (unbreakableBedrock) {
            world.destroyBlock(pos, false);
            if (!player.capabilities.isCreativeMode) {
                net.minecraft.entity.item.EntityItem drop = new net.minecraft.entity.item.EntityItem(
                        world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        new ItemStack(net.minecraft.init.Blocks.BEDROCK));
                world.spawnEntity(drop);
            }
        } else {
            world.destroyBlock(pos, !player.capabilities.isCreativeMode);
        }
        return true;
    }

    /** Breaks the block and puts its drops straight into the player's inventory. */
    private static void collect(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                ItemStack stack, boolean unbreakableBedrock) {
        int fortune = net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(
                net.minecraft.init.Enchantments.FORTUNE, stack);
        List<ItemStack> drops = unbreakableBedrock
                ? Collections.singletonList(new ItemStack(net.minecraft.init.Blocks.BEDROCK))
                : state.getBlock().getDrops(world, pos, state, fortune);
        world.destroyBlock(pos, false);
        if (player.capabilities.isCreativeMode) {
            return;
        }
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            ItemStack copy = drop.copy();
            if (!player.inventory.addItemStackToInventory(copy)) {
                player.dropItem(copy, false);
            }
        }
    }

    public static boolean matches(Material material, Material[] allowed) {
        for (Material candidate : allowed) {
            if (candidate == material) {
                return true;
            }
        }
        return false;
    }

    /** True for logs, planks, slabs, stairs, fences, doors ... anything with wood material. */
    public static boolean isWood(IBlockState state) {
        return state.getMaterial() == Material.WOOD;
    }
}
