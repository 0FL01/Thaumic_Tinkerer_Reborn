package com.reborn.thaumictinkerer.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

/** 13x9 item array backed by the pouch item's NBT. Writing happens on every change. */
public class InventoryPouch implements IInventory {

    public static final int SIZE = 13 * 9;
    private static final String TAG_INVENTORY = "Inventory";

    private final ItemStack pouch;
    private final ItemStack[] slots = new ItemStack[SIZE];
    private boolean dirty;

    public InventoryPouch(ItemStack pouch) {
        this.pouch = pouch;
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        if (pouch.hasTagCompound()) {
            NBTTagList list = pouch.getTagCompound().getTagList(TAG_INVENTORY, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound entry = list.getCompoundTagAt(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot >= 0 && slot < SIZE) {
                    slots[slot] = new ItemStack(entry);
                }
            }
        }
    }

    /** Writes the whole array back into the pouch. Called on every change and on close. */
    public void flush() {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (slots[i].isEmpty()) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            slots[i].writeToNBT(entry);
            list.appendTag(entry);
        }
        if (!pouch.hasTagCompound()) {
            pouch.setTagCompound(new NBTTagCompound());
        }
        pouch.getTagCompound().setTag(TAG_INVENTORY, list);
        dirty = false;
    }

    public boolean isDirty() {
        return dirty;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return slots[index];
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (slots[index].isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack split = slots[index].splitStack(count);
        if (slots[index].isEmpty()) {
            slots[index] = ItemStack.EMPTY;
        }
        markDirty();
        return split;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        ItemStack stack = slots[index];
        slots[index] = ItemStack.EMPTY;
        markDirty();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        slots[index] = stack;
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {
        dirty = true;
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
    public void clear() {
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        markDirty();
    }

    @Override
    public String getName() {
        return "container.thaumictinkererreborn.ichor_pouch";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentString(getName());
    }
}
