package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * Wand Focus: Ender Rift. Remotely opens the caster's own ender chest --
 * {@code player.getInventoryEnderChest()} is the very same inventory the
 * vanilla ender chest block uses, so it stays perfectly in sync and can
 * never open somebody else's chest. ORDER 1 + ENTROPY 1 vis per cast.
 */
public class ItemFocusEnderChest extends FocusBase {

    private static final AspectList COST = new AspectList()
            .add(Aspect.ENTROPY, 1).add(Aspect.ORDER, 1);

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x132223;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "ENDERCHEST";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        if (!consume(wandStack, player, COST, true)) {
            return wandStack;
        }
        if (!world.isRemote) {
            player.displayGUIChest(player.getInventoryEnderChest());
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
        }
        return wandStack;
    }
}
