package com.reborn.thaumictinkerer.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import com.reborn.thaumictinkerer.util.PathfindingShapeGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vanilla WalkNodeProcessor trusts every block's shape without a null check.
 * {@code getSafePoint} (SRG {@code func_186332_a}, vanilla source line 193)
 * evaluates {@code state.getBoundingBox(world, pos).maxY} directly, and
 * {@code findPathOptions} (SRG {@code func_186320_a}, line ~116) does the same
 * for its diagonal neighbours. Any block whose shape call returns null turns
 * the next mob pathfinding step into
 * {@code "Ticking entity ... NullPointerException at WalkNodeProcessor.func_186332_a"}
 * with no mod frames on the stack &mdash; a community-wide 1.12.2 crash.
 *
 * <p>All three shape queries are redirected: a null shape is treated as an
 * empty box, which is what every vanilla caller of a nullable shape assumes
 * anyway. Pathfinding continues normally around the offending block.</p>
 *
 * <p><b>SRG on purpose:</b> this build ships reobfuscated (SRG) method names
 * and no refmap, so the hardcoded SRG strings resolve directly in production.
 * The dev (MCP-named) runtime cannot match them and the mixin will not apply
 * there &mdash; acceptable, the dev environment is compile-only for this mod.</p>
 */
@Mixin(WalkNodeProcessor.class)
public abstract class MixinWalkNodeProcessor {

    /**
     * Both shape queries inside getSafePoint (the down-block probe that crashed
     * and the diagonal open-cell probe).
     */
    @Redirect(
            method = "func_186332_a",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/state/IBlockState;func_185900_c(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/AxisAlignedBB;"))
    private static AxisAlignedBB tt$safePointShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return PathfindingShapeGuard.nullSafeShape(state, world, pos);
    }

    /** The shape query in findPathOptions feeding {@code maxY} the same way. */
    @Redirect(
            method = "func_186320_a",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/state/IBlockState;func_185900_c(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/AxisAlignedBB;"))
    private static AxisAlignedBB tt$findPathOptionsShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return PathfindingShapeGuard.nullSafeShape(state, world, pos);
    }
}
