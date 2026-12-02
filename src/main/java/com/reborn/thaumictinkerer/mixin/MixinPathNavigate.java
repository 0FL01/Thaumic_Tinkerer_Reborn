package com.reborn.thaumictinkerer.mixin;

import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import com.reborn.thaumictinkerer.util.PathfindingShapeGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Second vanilla site with the unchecked shape read: PathNavigate's update
 * step (SRG func_75501_e, vanilla source line 207) does
 * {@code world.getBlockState(waypoint.down()).getBoundingBox(...).maxY} while
 * steering the mob along its path — the same null-shape crash as
 * WalkNodeProcessor#getSafePoint, hit one frame later. Spider/climber
 * navigation reaches this method through its override, which only delegates
 * to super, so one redirect covers every climber/swimmer variant.
 */
@Mixin(PathNavigate.class)
public abstract class MixinPathNavigate {

    @Redirect(
            method = "func_75501_e",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/state/IBlockState;func_185900_c(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/AxisAlignedBB;"))
    private static AxisAlignedBB tt$navUpdateShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return PathfindingShapeGuard.nullSafeShape(state, world, pos);
    }
}
