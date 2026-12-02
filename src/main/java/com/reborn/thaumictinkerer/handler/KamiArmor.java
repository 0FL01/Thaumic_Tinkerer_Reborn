package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.items.armor.ItemIchorArmorAdv;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;

/**
 * Awakened (kami) armour state.
 *
 * <p>Each piece remembers on/off in its own metadata (0 = on, 1 = off), so the
 * state survives world reloads and is synced with the normal inventory packets.
 * Pieces act independently; the U key switches them all on or all off.</p>
 */
public final class KamiArmor {

    public static final EntityEquipmentSlot[] SLOTS = {
            EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
            EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    private KamiArmor() {
    }

    /** Slot index used by the num1..num4 keys and the toggle packet. */
    public static EntityEquipmentSlot slotFor(int index) {
        if (index < 0 || index >= SLOTS.length) {
            return null;
        }
        return SLOTS[index];
    }

    public static boolean isOn(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof ItemIchorArmorAdv
                && stack.getMetadata() == 0;
    }

    /** The worn, switched-on awakened piece in that slot, or an empty stack. */
    public static ItemStack worn(EntityPlayer player, EntityEquipmentSlot slot) {
        ItemStack stack = player.getItemStackFromSlot(slot);
        return isOn(stack) ? stack : ItemStack.EMPTY;
    }

    /** The worn piece in that slot regardless of its on/off state. */
    public static ItemStack piece(EntityPlayer player, EntityEquipmentSlot slot) {
        ItemStack stack = player.getItemStackFromSlot(slot);
        return !stack.isEmpty() && stack.getItem() instanceof ItemIchorArmorAdv
                ? stack : ItemStack.EMPTY;
    }

    public static boolean anyOn(EntityPlayer player) {
        for (EntityEquipmentSlot slot : SLOTS) {
            if (!worn(player, slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /* ------------------------------------------------------------------ toggles */

    public static boolean toggle(EntityPlayer player, EntityEquipmentSlot slot) {
        ItemStack stack = piece(player, slot);
        if (stack.isEmpty()) {
            return false;
        }
        stack.setItemDamage(~stack.getItemDamage() & 1);
        player.inventory.markDirty();
        return stack.getItemDamage() == 0;
    }

    /**
     * The U key. Nothing switched on: turn every worn piece on. All on, or only some
     * of them on: turn every worn piece off.
     *
     * @return the resulting state ({@code true} = all on), or {@code null} when no
     *         awakened piece is worn at all
     */
    public static Boolean toggleAll(EntityPlayer player) {
        boolean anyWorn = false;
        boolean anyOn = false;
        for (EntityEquipmentSlot slot : SLOTS) {
            ItemStack stack = piece(player, slot);
            if (stack.isEmpty()) {
                continue;
            }
            anyWorn = true;
            if (stack.getItemDamage() == 0) {
                anyOn = true;
            }
        }
        if (!anyWorn) {
            return null;
        }
        int damage = anyOn ? 1 : 0;
        for (EntityEquipmentSlot slot : SLOTS) {
            ItemStack stack = piece(player, slot);
            if (!stack.isEmpty()) {
                stack.setItemDamage(damage);
            }
        }
        player.inventory.markDirty();
        return !anyOn;
    }
}
