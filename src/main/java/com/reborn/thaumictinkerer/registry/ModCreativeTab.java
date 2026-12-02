package com.reborn.thaumictinkerer.registry;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 1.12.2 CreativeTabs: createIcon() returns ItemStack and is side-safe.
 *
 * <p>The display order is pinned to {@link #TAB_ORDER} (the order our code
 * registers items in). Vanilla walks the item registry by ID, and registry IDs
 * in an existing world follow the save's persisted mapping — after any change
 * to the mod's registration list the server's creative tab would show a
 * different order than a fresh client world. Sorting by the captured call
 * order makes every side and every save show the same layout.</p>
 */
public class ModCreativeTab extends CreativeTabs {

    /** Items in canonical registration order; display order is fixed to this. */
    public static final List<Item> TAB_ORDER = new ArrayList<>();

    private final Supplier<ItemStack> icon;

    public ModCreativeTab(String label, Supplier<ItemStack> icon) {
        super(label);
        this.icon = icon;
        setBackgroundImageName("item_search.png");
    }

    @Override
    public ItemStack createIcon() {
        ItemStack stack = icon == null ? null : icon.get();
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /** Forge gates the search field (and search behaviour) on this flag. */
    @Override
    public boolean hasSearchBar() {
        return true;
    }

    /**
     * Fills the tab in {@link #TAB_ORDER} instead of registry-ID order. The
     * sort is stable, so a multi-variant item (resources, grains, potions,
     * seeds...) keeps its own meta order grouped together.
     */
    @Override
    public void displayAllRelevantItems(NonNullList<ItemStack> list) {
        NonNullList<ItemStack> all = NonNullList.create();
        super.displayAllRelevantItems(all);
        Map<Item, Integer> rank = new IdentityHashMap<>();
        for (int i = 0; i < TAB_ORDER.size(); i++) {
            rank.putIfAbsent(TAB_ORDER.get(i), i);
        }
        all.sort(Comparator
                .comparingInt((ItemStack stack) ->
                        rank.getOrDefault(stack.getItem(), Integer.MAX_VALUE))
                .thenComparing(stack -> {
                    ResourceLocation id = stack.getItem().getRegistryName();
                    return id == null ? "" : id.toString();
                }));
        list.addAll(all);
    }
}
