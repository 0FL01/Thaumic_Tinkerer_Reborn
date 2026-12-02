package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

import java.util.List;

/** Deflect: pushes hostile projectiles away from the caster while held. */
public class ItemFocusDeflect extends FocusBase {

    private static final AspectList COST = new AspectList().add(Aspect.ORDER, 8).add(Aspect.AIR, 4);

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0xFFFFFF;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "DEFLECT";
    }

    @Override
    public boolean isVisCostPerTick(ItemStack stack) {
        return true;
    }

    @Override
    public void onUsingFocusTick(ItemStack wandStack, EntityPlayer player, int ticks) {
        if (!consume(wandStack, player, COST, true)) {
            return;
        }
        protectFromProjectiles(player, 4.0D);
    }

    /**
     * Pushes hostile projectiles away from {@code player}. Shared with the Robes of
     * the Stratosphere, which ward their wearer without a wand.
     */
    public static void protectFromProjectiles(EntityPlayer player, double radius) {
        World world = player.world;
        AxisAlignedBB box = new AxisAlignedBB(
                player.posX - radius, player.posY - radius, player.posZ - radius,
                player.posX + radius, player.posY + radius, player.posZ + radius);
        List<Entity> projectiles = world.getEntitiesWithinAABB(Entity.class, box);
        for (Entity entity : projectiles) {
            if (!(entity instanceof IProjectile)) {
                continue;
            }
            if (entity instanceof EntityExpBottle || isOwnProjectile(entity, player)) {
                continue;
            }
            double dx = entity.posX - player.posX;
            double dy = entity.posY - player.posY;
            double dz = entity.posZ - player.posZ;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 0.001D) {
                continue;
            }
            double push = 2.0D;
            entity.motionX = dx / len * push;
            entity.motionY = dy / len * push;
            entity.motionZ = dz / len * push;
            entity.velocityChanged = true;
            burst(world, entity.posX, entity.posY, entity.posZ, EnumParticleTypes.SMOKE_NORMAL);
        }
    }

    private static boolean isOwnProjectile(Entity entity, EntityPlayer player) {
        if (entity instanceof EntityArrow) {
            return ((EntityArrow) entity).shootingEntity == player;
        }
        return false;
    }
}
