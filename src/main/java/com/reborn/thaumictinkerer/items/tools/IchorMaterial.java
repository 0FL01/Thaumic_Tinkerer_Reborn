package com.reborn.thaumictinkerer.items.tools;

import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraftforge.common.util.EnumHelper;

/** Ichorium tool material: harvest level 4, fast, unbreakable in practice. */
public final class IchorMaterial {

    public static final Item.ToolMaterial ICHORIUM = EnumHelper.addToolMaterial(
            "ICHORIUM", 4, 3000, 12.0F, 6.0F, 25);

    private IchorMaterial() {
    }
}
