package com.reborn.thaumictinkerer.container;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Magnet tuning screen. The kinetic attractor exposes nine filter slots plus
 * the player's inventory and hotbar (the white/blacklist switch and the
 * no-filtering toggle live on the GUI); the corporeal attractor has no slots.
 */
public class ContainerMagnet extends Container {

    /** Number of filter slots; the player inventory follows afterwards. */
    public static final int FILTER_COUNT = 9;
    public static final int PLAYER_START = FILTER_COUNT;

    private final TileDevice magnet;

    public ContainerMagnet(EntityPlayer player, TileDevice magnet) {
        this.magnet = magnet;
        if (magnet.getKind() == BlockDevice.Kind.MAGNET) {
            FilterInventory inv = new FilterInventory(magnet);
            for (int i = 0; i < FILTER_COUNT; i++) {
                int col = i % 3;
                int row = i / 3;
                addSlotToContainer(new Slot(inv, i, 12 + col * 18, 28 + row * 18));
            }
            addPlayerInv(player);
        } else if (magnet.getKind() == BlockDevice.Kind.MOB_MAGNET) {
            MouldInventory moulds = new MouldInventory(magnet);
            for (int i = 0; i < FILTER_COUNT; i++) {
                int col = i % 3;
                int row = i / 3;
                addSlotToContainer(new Slot(moulds, i, 12 + col * 18, 28 + row * 18) {
                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return !stack.isEmpty()
                                && stack.getItem() instanceof com.reborn.thaumictinkerer.items.ItemSoulMould;
                    }

                    @Override
                    public int getSlotStackLimit() {
                        return 1;
                    }
                });
            }
            addPlayerInv(player);
        }
    }

    private void addPlayerInv(EntityPlayer player) {
        InventoryPlayer playerInv = player.inventory;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, 9 + row * 9 + col,
                        42 + col * 18, 166 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInv, col, 42 + col * 18, 224));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return magnet.getKind() == BlockDevice.Kind.MAGNET
                || magnet.getKind() == BlockDevice.Kind.MOB_MAGNET;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        if (index < PLAYER_START) {
            // filter slot -> player inventory
            if (!mergeItemStack(stack, PLAYER_START, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // player inventory -> filter slots
            if (!mergeItemStack(stack, 0, PLAYER_START, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return stack;
    }

    /** Small adapter exposing the tile's nine soul mould slots as an IInventory. */
    public static class MouldInventory implements IInventory {

        private final TileDevice magnet;

        public MouldInventory(TileDevice magnet) {
            this.magnet = magnet;
        }

        @Override
        public int getSizeInventory() {
            return TileDevice.FILTER_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            return magnet.getMouldSlot(index);
        }

        @Override
        public ItemStack decrStackSize(int index, int count) {
            ItemStack current = magnet.getMouldSlot(index);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.splitStack(Math.min(count, current.getCount()));
            if (current.isEmpty()) {
                magnet.setMouldSlot(index, ItemStack.EMPTY);
            }
            return taken;
        }

        @Override
        public ItemStack removeStackFromSlot(int index) {
            ItemStack stack = magnet.getMouldSlot(index);
            magnet.setMouldSlot(index, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setInventorySlotContents(int index, ItemStack stack) {
            magnet.setMouldSlot(index, stack == null ? ItemStack.EMPTY : stack);
        }

        @Override
        public int getInventoryStackLimit() {
            return 1;
        }

        @Override
        public void markDirty() {
            magnet.markDirty();
        }

        @Override
        public boolean isUsableByPlayer(EntityPlayer player) {
            return true;
        }

        @Override
        public void openInventory(EntityPlayer player) {
        }

        @Override
        public void closeInventory(EntityPlayer player) {
        }

        @Override
        public boolean isItemValidForSlot(int index, ItemStack stack) {
            return !stack.isEmpty()
                    && stack.getItem() instanceof com.reborn.thaumictinkerer.items.ItemSoulMould;
        }

        @Override
        public int getField(int id) {
            return 0;
        }

        @Override
        public void setField(int id, int value) {
        }

        @Override
        public int getFieldCount() {
            return 0;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < TileDevice.FILTER_SLOTS; i++) {
                if (!magnet.getMouldSlot(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void clear() {
            for (int i = 0; i < TileDevice.FILTER_SLOTS; i++) {
                magnet.setMouldSlot(i, ItemStack.EMPTY);
            }
        }

        @Override
        public String getName() {
            return null;
        }

        @Override
        public boolean hasCustomName() {
            return false;
        }

        @Override
        public net.minecraft.util.text.ITextComponent getDisplayName() {
            return null;
        }
    }

    /** Small adapter exposing the tile's filter slots as an IInventory. */
    public static class FilterInventory implements IInventory {

        private final TileDevice magnet;

        public FilterInventory(TileDevice magnet) {
            this.magnet = magnet;
        }

        @Override
        public int getSizeInventory() {
            return TileDevice.FILTER_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            return magnet.getFilterSlot(index);
        }

        @Override
        public ItemStack decrStackSize(int index, int count) {
            ItemStack current = magnet.getFilterSlot(index);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = current.splitStack(Math.min(count, current.getCount()));
            if (current.isEmpty()) {
                magnet.setFilterSlot(index, ItemStack.EMPTY);
            }
            return taken;
        }

        @Override
        public ItemStack removeStackFromSlot(int index) {
            ItemStack stack = magnet.getFilterSlot(index);
            magnet.setFilterSlot(index, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setInventorySlotContents(int index, ItemStack stack) {
            magnet.setFilterSlot(index, stack == null ? ItemStack.EMPTY : stack);
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public void markDirty() {
            magnet.markDirty();
        }

        @Override
        public boolean isUsableByPlayer(EntityPlayer player) {
            return true;
        }

        @Override
        public void openInventory(EntityPlayer player) {
        }

        @Override
        public void closeInventory(EntityPlayer player) {
        }

        @Override
        public boolean isItemValidForSlot(int index, ItemStack stack) {
            return true;
        }

        @Override
        public int getField(int id) {
            return 0;
        }

        @Override
        public void setField(int id, int value) {
        }

        @Override
        public int getFieldCount() {
            return 0;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < TileDevice.FILTER_SLOTS; i++) {
                if (!magnet.getFilterSlot(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void clear() {
            for (int i = 0; i < TileDevice.FILTER_SLOTS; i++) {
                magnet.setFilterSlot(i, ItemStack.EMPTY);
            }
        }

        @Override
        public String getName() {
            return null;
        }

        @Override
        public boolean hasCustomName() {
            return false;
        }

        @Override
        public net.minecraft.util.text.ITextComponent getDisplayName() {
            return null;
        }
    }
}
