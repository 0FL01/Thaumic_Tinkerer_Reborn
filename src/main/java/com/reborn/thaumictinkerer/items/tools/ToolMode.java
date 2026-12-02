package com.reborn.thaumictinkerer.items.tools;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

/**
 * One entry point for the "switch tool mode" key. Every awakened tool exposes
 * {@code cycleMode}, so a single key binding works for all of them.
 */
public final class ToolMode {

    private ToolMode() {
    }

    /** Cycles the mode of the held awakened tool; false when the hand holds none. */
    public static boolean cycle(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof ItemIchorSword) {
            ((ItemIchorSword) stack.getItem()).cycleMode(stack, player);
        } else if (stack.getItem() instanceof ItemIchorPick) {
            ((ItemIchorPick) stack.getItem()).cycleMode(stack, player);
        } else if (stack.getItem() instanceof ItemIchorAxe) {
            ((ItemIchorAxe) stack.getItem()).cycleMode(stack, player);
        } else if (stack.getItem() instanceof ItemIchorShovel) {
            ((ItemIchorShovel) stack.getItem()).cycleMode(stack, player);
        } else if (stack.getItem() instanceof com.reborn.thaumictinkerer.items.ItemPlacementMirror) {
            ((com.reborn.thaumictinkerer.items.ItemPlacementMirror) stack.getItem())
                    .cycleMode(stack, player);
        } else {
            return false;
        }
        player.inventory.markDirty();
        return true;
    }
}
