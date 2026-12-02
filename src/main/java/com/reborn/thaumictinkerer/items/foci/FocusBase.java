package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.common.items.wands.ItemWandCasting;

/** Shared helpers for the seven original Thaumic Tinkerer wand foci. */
public abstract class FocusBase extends ItemFocusBasic {

    protected abstract AspectList cost();

    @Override
    public AspectList getVisCost(ItemStack stack) {
        return cost();
    }

    @Override
    public WandFocusAnimation getAnimation(ItemStack stack) {
        return WandFocusAnimation.WAVE;
    }

    /** Extracts the focus ItemStack stored inside a wand, or the stack itself. */
    protected static ItemStack focus(ItemStack wandStack) {
        if (wandStack != null && !wandStack.isEmpty()
                && wandStack.getItem() instanceof ItemWandCasting) {
            return ((ItemWandCasting) wandStack.getItem()).getFocusItem(wandStack);
        }
        return wandStack == null ? ItemStack.EMPTY : wandStack;
    }

    protected static boolean consume(ItemStack wandStack, EntityPlayer player, AspectList cost, boolean doit) {
        if (wandStack == null || wandStack.isEmpty()
                || !(wandStack.getItem() instanceof ItemWandCasting)) {
            return false;
        }
        ItemWandCasting wand = (ItemWandCasting) wandStack.getItem();
        return wand.consumeAllVis(wandStack, player, cost, doit, false);
    }

    protected static void burst(World world, double x, double y, double z, EnumParticleTypes type) {
        for (int i = 0; i < 8; i++) {
            world.spawnParticle(type,
                    x + (world.rand.nextDouble() - 0.5D) * 0.8D,
                    y + world.rand.nextDouble() * 1.2D,
                    z + (world.rand.nextDouble() - 0.5D) * 0.8D,
                    0.0D, 0.0D, 0.0D);
        }
    }

    /**
     * Entity along the crosshair up to {@code range}, blocked by the first
     * wall in the way. Returns null when aiming at plain air or nothing.
     */
    protected static net.minecraft.entity.Entity raycastEntity(EntityPlayer player, double range) {
        net.minecraft.util.math.Vec3d eye = player.getPositionEyes(1.0F);
        net.minecraft.util.math.Vec3d look = player.getLookVec();
        net.minecraft.util.math.Vec3d end = eye.add(look.scale(range));
        net.minecraft.util.math.RayTraceResult wall =
                player.world.rayTraceBlocks(eye, end, false, true, false);
        double dist = wall != null ? wall.hitVec.distanceTo(eye) : range;
        net.minecraft.entity.Entity best = null;
        for (net.minecraft.entity.Entity e : player.world.getEntitiesWithinAABBExcludingEntity(
                player, player.getEntityBoundingBox()
                        .offset(look.x * range, look.y * range, look.z * range)
                        .grow(1.0D))) {
            net.minecraft.util.math.RayTraceResult hit =
                    e.getEntityBoundingBox().grow(0.3D).calculateIntercept(eye, end);
            if (hit != null && hit.hitVec.distanceTo(eye) <= dist) {
                best = e;
                dist = hit.hitVec.distanceTo(eye);
            }
        }
        return best;
    }

    protected static int progress(ItemStack stack, String key) {
        ItemStack focus = focus(stack);
        if (focus.isEmpty() || !focus.hasTagCompound()) {
            return 0;
        }
        return focus.getTagCompound().getInteger(key);
    }

    protected static void setProgress(ItemStack wandStack, String key, int value) {
        ItemStack focus = focus(wandStack);
        if (focus.isEmpty()) {
            return;
        }
        if (!focus.hasTagCompound()) {
            focus.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        }
        focus.getTagCompound().setInteger(key, value);
        if (wandStack.getItem() instanceof ItemWandCasting) {
            ((ItemWandCasting) wandStack.getItem()).setFocus(wandStack, focus);
        }
    }
}
