package com.reborn.thaumictinkerer.items;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

/**
 * Spell Cloth (魅惑之布), ported from 1.7.10 {@code ItemSpellCloth}.
 *
 * <p>35 durability, one point per disenchanting use. Because the last charge is kept
 * while the bar already reads empty, one cloth removes exactly 36 enchantments, just
 * like the original (container-item semantics). The actual disenchanting is done by
 * {@code SpellClothRecipe}.</p>
 */
public class ItemSpellCloth extends ItemBase {

    public static final int USES = 35;

    public ItemSpellCloth() {
        super("spell_cloth");
        setMaxStackSize(1);
        setMaxDamage(USES);
        setNoRepair();
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }
}
