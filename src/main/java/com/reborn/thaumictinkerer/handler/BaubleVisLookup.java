package com.reborn.thaumictinkerer.handler;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Reflective Baubles access so the mod still loads when Baubles is absent and keeps
 * working across both the legacy {@code getBaubles} and the newer
 * {@code getBaublesHandler} API shapes.
 */
final class BaubleVisLookup {

    private static Method method;
    private static boolean resolved;

    private BaubleVisLookup() {
    }

    static void collect(EntityPlayer player, List<ItemStack> out) throws Exception {
        Object handler = handler(player);
        if (handler == null) {
            return;
        }
        if (handler instanceof IInventory) {
            IInventory inv = (IInventory) handler;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack != null && !stack.isEmpty() && stack.hasTagCompound()) {
                    out.add(stack);
                }
            }
            return;
        }
        Method size = handler.getClass().getMethod("getSlots");
        Method get = handler.getClass().getMethod("getStackInSlot", int.class);
        int slots = (Integer) size.invoke(handler);
        for (int i = 0; i < slots; i++) {
            Object result = get.invoke(handler, i);
            if (result instanceof ItemStack) {
                ItemStack stack = (ItemStack) result;
                if (!stack.isEmpty() && stack.hasTagCompound()) {
                    out.add(stack);
                }
            }
        }
    }

    private static Object handler(EntityPlayer player) throws Exception {
        Class<?> api = Class.forName("baubles.api.BaublesApi");
        if (!resolved) {
            resolved = true;
            for (String name : new String[]{"getBaublesHandler", "getBaubles"}) {
                try {
                    method = api.getMethod(name, EntityPlayer.class);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // try the next name
                }
            }
        }
        return method == null ? null : method.invoke(null, player);
    }
}
