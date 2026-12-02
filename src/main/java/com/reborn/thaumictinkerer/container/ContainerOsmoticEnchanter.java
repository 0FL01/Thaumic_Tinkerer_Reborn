package com.reborn.thaumictinkerer.container;

import com.reborn.thaumictinkerer.network.MessageEnchanterState;
import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import thaumcraft.common.items.wands.ItemWandCasting;

/** Two slots (item, wand) above the player inventory, plus the enchanter state feed. */
public class ContainerOsmoticEnchanter extends Container {

    private final TileEnchanter tile;
    private int syncCd = 5;

    public ContainerOsmoticEnchanter(EntityPlayer player, TileEnchanter tile) {
        this.tile = tile;
        addSlotToContainer(new Slot(tile, TileEnchanter.SLOT_ITEM, 24, 24) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return !stack.isEmpty() && !(stack.getItem() instanceof ItemWandCasting);
            }
        });
        addSlotToContainer(new Slot(tile, TileEnchanter.SLOT_WAND, 24, 58) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return !stack.isEmpty() && stack.getItem() instanceof ItemWandCasting;
            }
        });
        InventoryPlayer inv = player.inventory;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 180 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(inv, col, 8 + col * 18, 240));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUsableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        copy = stack.copy();
        if (index < TileEnchanter.SIZE) {
            if (!mergeItemStack(stack, TileEnchanter.SIZE, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            int target = stack.getItem() instanceof ItemWandCasting
                    ? TileEnchanter.SLOT_WAND : TileEnchanter.SLOT_ITEM;
            if (!mergeItemStack(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return copy;
    }

    /**
     * The screen is driven by the tile rather than by vanilla slot sync, so the state is
     * pushed whenever something changed and otherwise five times a second.
     */
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (tile.getWorld() == null || tile.getWorld().isRemote) {
            return;
        }
        if (--syncCd <= 0 || tile.consumeDirty()) {
            syncCd = 5;
            for (IContainerListener listener : listeners) {
                if (listener instanceof EntityPlayerMP) {
                    MessageEnchanterState.send(tile, (EntityPlayerMP) listener);
                }
            }
        }
    }
}
