package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.List;

/**
 * Wand Focus: Telekinesis. Channelled (hold right click): nearby dropped
 * items float over to the crosshair point and hover there; channelled + shift:
 * they dive to the caster's feet (normal pickup). AIR 1 + ORDER 1 vis per
 * second of channeling.
 *
 * <p>Channeling uses the FOREVA wand mechanism: the focus calls
 * {@code setActiveHand} on right click and the vanilla use state drives
 * {@code onUsingFocusTick} on both sides while the button is held.</p>
 */
public class ItemFocusTelekinesis extends FocusBase {

    private static final AspectList COST = new AspectList()
            .add(Aspect.AIR, 1).add(Aspect.ORDER, 1);
    /** Every successful projectile parry costs AIR 1 + EARTH 1. */
    private static final AspectList PARRY_COST = new AspectList()
            .add(Aspect.AIR, 1).add(Aspect.EARTH, 1);
    /** Channel ticks per vis charge (20 = once per second). */
    private static final int VIS_PERIOD = 20;

    private static final double AIM_RANGE = 8.0D;
    private static final double CATCH_RADIUS = 6.0D;
    private static final double SPEED = 0.45D;
    private static final double HOVER_DISTANCE = 0.75D;
    /** Shield bubble: projectiles crossing this range get parried. */
    private static final double SHIELD_RADIUS = 3.0D;

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x9C00BE;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "TELEKINESIS";
    }

    @Override
    public boolean isVisCostPerTick(ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        player.setActiveHand(ItemWandCasting.getHandHoldingWand(player, wandStack));
        return wandStack;
    }

    /** One tick of channeling. Runs on both sides. */
    @Override
    public void onUsingFocusTick(ItemStack wandStack, EntityPlayer player, int count) {
        channelTick(wandStack, player);
    }

    private static void channelTick(ItemStack wandStack, EntityPlayer player) {
        World world = player.world;

        // Charge once per second of channeling.
        if (world.getTotalWorldTime() % VIS_PERIOD == 0 && !consume(wandStack, player, COST, !world.isRemote)) {
            return;
        }

        parryProjectiles(wandStack, player);

        // Sneak pulls everything down to the caster's feet; otherwise the
        // items gather at the crosshair point.
        Vec3d target;
        if (player.isSneaking()) {
            target = new Vec3d(player.posX, player.posY + 0.3D, player.posZ);
        } else {
            Vec3d eye = player.getPositionEyes(1.0F);
            Vec3d end = eye.add(player.getLookVec().scale(AIM_RANGE));
            RayTraceResult wall = world.rayTraceBlocks(eye, end, false, true, false);
            double dist = wall != null && wall.typeOfHit == RayTraceResult.Type.BLOCK
                    ? Math.max(1.5D, wall.hitVec.distanceTo(eye) - 0.5D)
                    : AIM_RANGE;
            target = eye.add(player.getLookVec().scale(dist));
        }

        AxisAlignedBB box = new AxisAlignedBB(target.x - CATCH_RADIUS,
                target.y - CATCH_RADIUS, target.z - CATCH_RADIUS,
                target.x + CATCH_RADIUS, target.y + CATCH_RADIUS, target.z + CATCH_RADIUS);
        List<EntityItem> items = world.getEntitiesWithinAABB(EntityItem.class, box);
        for (EntityItem item : items) {
            Vec3d pos = new Vec3d(item.posX, item.posY, item.posZ);
            Vec3d delta = target.subtract(pos);
            double len = delta.length();
            if (len > HOVER_DISTANCE) {
                Vec3d motion = delta.normalize().scale(SPEED * Math.min(1.0D, len / 3.0D));
                item.motionX = motion.x;
                item.motionY = motion.y;
                item.motionZ = motion.z;
            } else {
                // Hover: kill the drift and bob gently around the hold point.
                item.motionX *= 0.4D;
                item.motionZ *= 0.4D;
                item.motionY = Math.sin((item.ticksExisted + item.getEntityId()) * 0.15D) * 0.02D;
            }
            item.velocityChanged = true;
            if (world.isRemote && world.getTotalWorldTime() % 5L == 0L) {
                world.spawnParticle(EnumParticleTypes.PORTAL,
                        item.posX, item.posY + 0.2D, item.posZ,
                        (target.x - item.posX) * 0.05D, 0.0D, (target.z - item.posZ) * 0.05D);
            }
        }
    }

    /**
     * While channeling, ordinary thrown projectiles (arrows, snowballs,
     * splash potions, eggs) crossing the shield bubble are flung back and
     * cost AIR 1 + EARTH 1 each. Heavier ordnance -- ghast fireballs, wither
     * skulls, Forbidden cultist fireballs -- simply ignores the bubble.
     */
    private static void parryProjectiles(ItemStack wandStack, EntityPlayer player) {
        World world = player.world;
        if (world.isRemote) {
            return;
        }
        AxisAlignedBB shield = player.getEntityBoundingBox().grow(SHIELD_RADIUS);
        for (net.minecraft.entity.Entity e : world.getEntitiesWithinAABB(
                net.minecraft.entity.Entity.class, shield)) {
            if (!(e instanceof net.minecraft.entity.projectile.EntityArrow)
                    && !(e instanceof net.minecraft.entity.projectile.EntitySnowball)
                    && !(e instanceof net.minecraft.entity.projectile.EntityPotion)
                    && !(e instanceof net.minecraft.entity.projectile.EntityEgg)) {
                continue;
            }
            // Only projectiles actually flying at the caster get parried.
            Vec3d vel = new Vec3d(e.motionX, e.motionY, e.motionZ);
            Vec3d toPlayer = new Vec3d(player.posX - e.posX,
                    player.posY + player.height * 0.5D - e.posY, player.posZ - e.posZ);
            if (vel.lengthSquared() < 1.0e-4D || vel.dotProduct(toPlayer) <= 0.0D) {
                continue;
            }
            if (!consume(wandStack, player, PARRY_COST, true)) {
                continue;
            }
            Vec3d away = toPlayer.normalize().scale(1.5D);
            e.motionX = away.x;
            e.motionY = away.y + 0.15D;
            e.motionZ = away.z;
            e.velocityChanged = true;
            world.playSound(null, e.posX, e.posY, e.posZ,
                    net.minecraft.init.SoundEvents.ENTITY_ARROW_SHOOT,
                    net.minecraft.util.SoundCategory.PLAYERS, 0.7F, 1.6F);
            world.spawnParticle(EnumParticleTypes.SWEEP_ATTACK,
                    e.posX, e.posY, e.posZ, 0.0D, 0.0D, 0.0D);
        }
    }
}
