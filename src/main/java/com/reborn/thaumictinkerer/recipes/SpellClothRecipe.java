package com.reborn.thaumictinkerer.recipes;

import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * Disenchanting with the Spell Cloth (1.7.10 {@code SpellClothRecipe}): exactly one
 * spell cloth plus exactly one enchanted item, output is that item with its "ench" tag
 * stripped. The cloth comes back with one more point of damage; the charge that brings
 * it to full damage is still usable once, matching the original's container item.
 */
public class SpellClothRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        int cloths = 0;
        int targets = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() == ModItems.spellCloth) {
                if (++cloths > 1) {
                    return false;
                }
            } else if (stack.isItemEnchanted()) {
                if (++targets > 1) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return cloths == 1 && targets == 1;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty() || stack.getItem() == ModItems.spellCloth || !stack.isItemEnchanted()) {
                continue;
            }
            ItemStack result = stack.copy();
            NBTTagCompound tag = result.hasTagCompound()
                    ? result.getTagCompound().copy() : new NBTTagCompound();
            tag.removeTag("ench");
            result.setTagCompound(tag);
            return result;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.spellCloth) {
                continue;
            }
            ItemStack left = stack.copy();
            left.setCount(1);
            int damage = left.getItemDamage() + 1;
            if (damage > left.getMaxDamage()) {
                continue; // last charge spent
            }
            left.setItemDamage(damage);
            remaining.set(i, left);
        }
        return remaining;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 2;
    }

    /** NBT based result: keep it out of the recipe book. */
    @Override
    public boolean isDynamic() {
        return true;
    }
}
