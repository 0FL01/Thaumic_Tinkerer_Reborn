package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

/** Metadata resource item: shards, ichor, ichorcloth, ichorium and wand parts. */
public class ItemResource extends ItemBase {

    public static final int NETHER_SHARD = 0;
    public static final int ENDER_SHARD = 1;
    public static final int ICHOR = 2;
    public static final int ICHOR_CLOTH = 3;
    public static final int ICHORIUM = 4;
    public static final int ICHOR_NUGGET = 5;
    public static final int ICHOR_CAP = 6;
    public static final int ICHORCLOTH_ROD = 7;

    private static final String[] NAMES = {
            "nether_shard", "ender_shard", "ichor", "ichor_cloth",
            "ichorium", "ichor_nugget", "ichor_cap", "ichorcloth_rod"
    };

    public ItemResource() {
        super("resource");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int meta = Math.max(0, Math.min(NAMES.length - 1, stack.getMetadata()));
        return "item." + ThaumicTinkererReborn.MODID + ".resource_" + meta;
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (int i = 0; i < NAMES.length; i++) {
            items.add(new ItemStack(this, 1, i));
        }
    }

    public static ItemStack stack(int meta, int count) {
        return new ItemStack(com.reborn.thaumictinkerer.registry.ModItems.resource, count, meta);
    }
}
