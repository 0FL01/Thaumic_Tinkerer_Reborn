package com.reborn.thaumictinkerer.items.tools;

import net.minecraft.item.ItemStack;

/**
 * Implemented by every awakened ichor tool so shared code (the mode key, the
 * client model lookup) can read the current mode without knowing the class.
 */
public interface IModeTool {

    int MODE_COUNT = 3;

    /** Current mode index, 0..MODE_COUNT-1. */
    int modeOf(ItemStack stack);
}
