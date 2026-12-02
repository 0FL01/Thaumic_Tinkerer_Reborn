package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.List;

/**
 * Wand Focus: Uprising. Right click enters the vanilla use state exactly like
 * the FOREVA excavation focus; while the use key is held the caster is pushed
 * continuously along the crosshair -- an elytra-style glide. A vanilla
 * firework rocket launched nearby adds its own thrust while it burns.
 * AIR 15 vis per second of glide.
 */
public class ItemFocusFlight extends FocusBase {

    private static final AspectList CHANNEL_COST = new AspectList().add(Aspect.AIR, 15);

    private static final double THRUST = 0.14D;
    private static final double MAX_SPEED = 1.6D;
    private static final double FIREWORK_BOOST = 0.35D;
    private static final double FIREWORK_RANGE = 3.0D;

    @Override
    protected AspectList cost() {
        return CHANNEL_COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x9EF2FF;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "FLIGHT";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        player.setActiveHand(ItemWandCasting.getHandHoldingWand(player, wandStack));
        return wandStack;
    }

    @Override
    public boolean isVisCostPerTick(ItemStack stack) {
        return true;
    }

    /** One tick of glide. Runs on both sides; the client's motion is the one that matters. */
    @Override
    public void onUsingFocusTick(ItemStack wandStack, EntityPlayer player, int count) {
        World world = player.world;

        // AIR 15 once per second. The server pays for real; the client only
        // checks its synced copy so a dry wand stops gliding immediately.
        if (world.getTotalWorldTime() % 20L == 0L
                && !consume(wandStack, player, CHANNEL_COST, !world.isRemote)) {
            if (!world.isRemote) {
                player.stopActiveHand();
            }
            return;
        }

        Vec3d look = player.getLookVec();
        player.motionX += look.x * THRUST;
        player.motionY += look.y * THRUST;
        player.motionZ += look.z * THRUST;

        // Cap the glide speed so it feels like an elytra, not a cannonball.
        double speed = Math.sqrt(player.motionX * player.motionX
                + player.motionY * player.motionY + player.motionZ * player.motionZ);
        if (speed > MAX_SPEED) {
            double scale = MAX_SPEED / speed;
            player.motionX *= scale;
            player.motionY *= scale;
            player.motionZ *= scale;
        }
        player.fallDistance = 0.0F;

        boostFromFireworks(player);

        if (world.isRemote && world.getTotalWorldTime() % 4L == 0L) {
            world.spawnParticle(EnumParticleTypes.CLOUD,
                    player.posX - look.x, player.posY - look.y * 0.5D, player.posZ - look.z,
                    -look.x * 0.2D, -0.05D, -look.z * 0.2D);
        }
    }

    @Override
    public void onPlayerStoppedUsingFocus(ItemStack wandStack, World world, EntityPlayer player,
                                          int count) {
        // Nothing to clean up; the glide simply ends.
    }

    /**
     * Vanilla fireworks only boost entities with the real elytra flag set;
     * while gliding on this focus the flag is never set, so nearby burning
     * rockets are found manually and their thrust is copied onto the caster.
     */
    private static void boostFromFireworks(EntityPlayer player) {
        List<EntityFireworkRocket> rockets = player.world.getEntitiesWithinAABB(
                EntityFireworkRocket.class, player.getEntityBoundingBox().grow(FIREWORK_RANGE));
        for (EntityFireworkRocket rocket : rockets) {
            if (rocket.ticksExisted > 40) {
                continue;
            }
            player.motionX += rocket.motionX * FIREWORK_BOOST;
            player.motionY += rocket.motionY * FIREWORK_BOOST;
            player.motionZ += rocket.motionZ * FIREWORK_BOOST;
        }
    }
}
