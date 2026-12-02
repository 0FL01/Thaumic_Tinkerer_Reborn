package com.reborn.thaumictinkerer.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

/**
 * 117 slot pouch container. The NBT is written back whenever a slot changes, so an
 * abrupt disconnect cannot leave a stale copy behind (the original's dupe bug).
 */
public class ContainerIchorPouch extends Container {

    private final EntityPlayer player;
    private final EnumHand hand;
    private final ItemStack pouch;
    private final InventoryPouch inventory;

    public ContainerIchorPouch(EntityPlayer player, EnumHand hand) {
        this.player = player;
        this.hand = hand;
        this.pouch = player.getHeldItem(hand);
        this.inventory = new InventoryPouch(pouch);

        // Official sheet layout: the 13x9 bag grid sits on the sack texture at
        // (12,8); the player inventory must sit on the white grid the texture
        // actually draws at the bottom of the sheet — its slot cells start at
        // (48,177) with the hotbar four pixels below (y=235). The old (8,84)
        // positions came from vanilla's container sheet and landed the player's
        // items on the sack artwork instead (the official mod ships this bug).
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 13; col++) {
                addSlotToContainer(new Slot(inventory, col + row * 13, 12 + col * 18, 8 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9,
                        48 + col * 18, 177 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 48 + col * 18, 235));
        }
    }

    @Override
    public void detectAndSendChanges() {
        if (inventory.isDirty()) {
            inventory.flush();
            player.inventory.markDirty();
        }
        super.detectAndSendChanges();
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return playerIn == player && playerIn.getHeldItem(hand).getItem() == pouch.getItem();
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn) {
        super.onContainerClosed(playerIn);
        inventory.flush();
        playerIn.inventory.markDirty();
    }

    /**
     * Shift-click transfer, both ways. The pouch stays server-authoritative: the NBT
     * is flushed right after the move, and the open pouch itself can never be pushed
     * into its own inventory (that would replace the stack the container holds).
     */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        int pouchEnd = InventoryPouch.SIZE;

        if (index < pouchEnd) {
            // Pouch -> player inventory (main rows first, then the hotbar).
            if (!this.mergeItemStack(stack, pouchEnd, pouchEnd + 36, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (stack.getItem() instanceof com.reborn.thaumictinkerer.items.ItemIchorPouch) {
                return ItemStack.EMPTY;
            }
            // Player inventory -> pouch.
            if (!this.mergeItemStack(stack, 0, pouchEnd, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(playerIn, stack);
        this.inventory.flush();
        playerIn.inventory.markDirty();
        return before;
    }
}
