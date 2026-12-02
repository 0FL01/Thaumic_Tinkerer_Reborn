package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Wand Focus: Efreet's Flame. Right click enters the vanilla use state exactly
 * like the FOREVA excavation focus; while held, a green beam grinds the
 * targeted block, then pops it and smelts every drop as if it had gone through
 * a furnace (stone drops smooth stone; ores drop ingots). FIRE 1 vis per block.
 */
public class ItemFocusSmelt extends FocusBase {

    private static final double BEAM_RANGE = 8.0D;
    /** Ticks the beam has to rest on a block before it pops. */
    private static final int CAST_TICKS = 10;
    private static final AspectList COST = new AspectList().add(Aspect.FIRE, 1);

    /** Server-side grind progress; keyed by player so nothing is stored in item NBT. */
    private static final Map<EntityPlayer, SmeltState> SMELT = new WeakHashMap<>();

    private static final class SmeltState {
        BlockPos pos;
        int ticks;
    }

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x54FF4B;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "SMELT";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        player.setActiveHand(ItemWandCasting.getHandHoldingWand(player, wandStack));
        return wandStack;
    }

    @Override
    public boolean isVisCostPerTick(ItemStack stack) {
        return false;
    }

    /** One tick of the mining beam. Client draws particles, server grinds and pops. */
    @Override
    public void onUsingFocusTick(ItemStack wandStack, EntityPlayer player, int count) {
        World world = player.world;
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d end = eye.add(player.getLookVec().scale(BEAM_RANGE));
        RayTraceResult hit = world.rayTraceBlocks(eye, end, false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (!world.isRemote) {
                SMELT.remove(player);
            }
            return;
        }
        BlockPos pos = hit.getBlockPos();
        IBlockState state = world.getBlockState(pos);

        beam(world, eye, hit.hitVec);
        if (world.isRemote) {
            return;
        }

        if (!world.isBlockModifiable(player, pos)) {
            SMELT.remove(player);
            return;
        }

        SmeltState st = SMELT.computeIfAbsent(player, k -> new SmeltState());
        if (!pos.equals(st.pos)) {
            st.pos = pos.toImmutable();
            st.ticks = CAST_TICKS;
        }
        st.ticks--;
        if (st.ticks > 0) {
            return;
        }
        SMELT.remove(player);
        // Unbreakable blocks (hardness -1) are left alone, like bedrock or barriers.
        if (state.getBlockHardness(world, pos) >= 0.0F
                && !state.getBlock().isAir(state, world, pos)
                && consume(wandStack, player, COST, true)) {
            smeltBlock(world, pos, state);
        }
    }

    @Override
    public void onPlayerStoppedUsingFocus(ItemStack wandStack, World world, EntityPlayer player,
                                          int count) {
        SMELT.remove(player);
    }

    /** Draws a thin, sparse green line of sparkles from eye to hit so the
     * beam stays readable without blinding the caster. */
    private static void beam(World world, Vec3d eye, Vec3d target) {
        if (!world.isRemote) {
            return;
        }
        int steps = (int) (eye.distanceTo(target) * 3.0D);
        for (int i = 0; i < steps; i += 2) {
            double f = (double) i / Math.max(1, steps - 1);
            Vec3d p = eye.add(target.subtract(eye).scale(f));
            world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY,
                    p.x + (world.rand.nextDouble() - 0.5D) * 0.04D,
                    p.y + (world.rand.nextDouble() - 0.5D) * 0.04D,
                    p.z + (world.rand.nextDouble() - 0.5D) * 0.04D,
                    0.0D, 0.0D, 0.0D);
        }
        // A couple of sparks right at the grinding point instead of a wall of them.
        world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY,
                target.x, target.y, target.z, 0.0D, 0.02D, 0.0D);
    }

    private static void smeltBlock(World world, BlockPos pos, IBlockState state) {
        List<ItemStack> drops = state.getBlock().getDrops(world, pos, state, 0);
        world.setBlockToAir(pos);
        world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH,
                SoundCategory.PLAYERS, 0.7F, 1.0F);

        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        for (ItemStack drop : drops) {
            ItemStack out = drop;
            ItemStack smelted = FurnaceRecipes.instance().getSmeltingResult(drop);
            if (!smelted.isEmpty()) {
                out = smelted.copy();
                out.setCount(drop.getCount());
                world.spawnParticle(EnumParticleTypes.FLAME, x, y, z, 0.0D, 0.05D, 0.0D);
            }
            spawnDrop(world, x, y, z, out);
        }
    }

    private static void spawnDrop(World world, double x, double y, double z, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        net.minecraft.entity.item.EntityItem entity = new net.minecraft.entity.item.EntityItem(
                world, x, y, z, stack);
        entity.motionX = (world.rand.nextDouble() - 0.5D) * 0.15D;
        entity.motionY = 0.15D;
        entity.motionZ = (world.rand.nextDouble() - 0.5D) * 0.15D;
        world.spawnEntity(entity);
    }
}
