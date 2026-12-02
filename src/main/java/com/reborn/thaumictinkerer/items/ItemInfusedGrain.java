package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

import javax.annotation.Nullable;
import java.util.List;

/** Imbued grain, one meta per primal aspect. */
public class ItemInfusedGrain extends ItemBase {

    private static final String[] NAMES = {"infused_grain_aer", "infused_grain_ignis",
            "infused_grain_terra", "infused_grain_aqua"};
    private static final Aspect[] ASPECTS = {Aspect.AIR, Aspect.FIRE, Aspect.EARTH, Aspect.WATER};

    public ItemInfusedGrain() {
        super("infused_grain");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int meta = Math.max(0, Math.min(3, stack.getMetadata()));
        return "item." + ThaumicTinkererReborn.MODID + "." + NAMES[meta];
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            items.add(new ItemStack(this, 1, i));
        }
    }

    public static ItemStack stack(int meta, int count) {
        return new ItemStack(ModItems.infusedGrain, count, Math.max(0, Math.min(3, meta)));
    }

    public static Aspect aspectFor(int meta) {
        return ASPECTS[Math.max(0, Math.min(3, meta))];
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.GOLD + aspectFor(stack.getMetadata()).getName());
    }
}
