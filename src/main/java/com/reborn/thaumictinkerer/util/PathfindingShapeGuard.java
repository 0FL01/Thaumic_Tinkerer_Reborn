package com.reborn.thaumictinkerer.util;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.apache.logging.log4j.Level;
import net.minecraftforge.fml.common.FMLLog;

/**
 * Shared guard for the vanilla pathfinding shape queries. Vanilla reads
 * {@code getBoundingBox(...).maxY} in two places without a null check; any
 * block whose shape is null crashes the server tick. This helper substitutes
 * an empty box (maxY reads 0, exactly what a NULL_AABB shape would yield) and
 * logs the offending block, throttled to one line per ten seconds so a mob
 * repeatedly crossing the block cannot spam the log.
 */
public final class PathfindingShapeGuard {

    private static final AxisAlignedBB FALLBACK_SHAPE =
            new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);

    private static long lastLogAt;

    private PathfindingShapeGuard() {
    }

    public static AxisAlignedBB nullSafeShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB box = state.getBoundingBox(world, pos);
        if (box == null) {
            logOffender(state, pos);
            return FALLBACK_SHAPE;
        }
        return box;
    }

    private static void logOffender(IBlockState state, BlockPos pos) {
        long now = System.currentTimeMillis();
        if (now - lastLogAt < 10000L) {
            return;
        }
        lastLogAt = now;
        FMLLog.log("ThaumicTinkererReborn", Level.WARN,
                "[pathfinding guard] block %s (state %s) at %s returned a null shape; crash prevented",
                state.getBlock().getRegistryName(), state, pos);
    }
}
