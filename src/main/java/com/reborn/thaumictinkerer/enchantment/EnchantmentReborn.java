package com.reborn.thaumictinkerer.enchantment;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * Common base for every Thaumic Tinkerer enchantment.
 *
 * <p>Most are infusion-only (the osmotic enchanter), but two of them — Flaming
 * Touch and Ascent Boost — may also appear in a plain enchanting table, so
 * {@code tableAllowed} controls that per enchantment.</p>
 */
public class EnchantmentReborn extends Enchantment {

    private final int maxLevel;
    private final String simpleName;
    private final boolean tableAllowed;
    private final Set<Enchantment> conflicts = new HashSet<>();

    protected EnchantmentReborn(String name, Rarity rarity, EnumEnchantmentType type, int maxLevel,
                                EntityEquipmentSlot... slots) {
        this(name, rarity, type, maxLevel, false, slots);
    }

    protected EnchantmentReborn(String name, Rarity rarity, EnumEnchantmentType type, int maxLevel,
                                boolean tableAllowed, EntityEquipmentSlot... slots) {
        super(rarity, type, slots);
        this.simpleName = name;
        this.maxLevel = maxLevel;
        this.tableAllowed = tableAllowed;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setName(name);
    }

    /** Declares the enchantments this one refuses to coexist with. */
    public EnchantmentReborn conflictsWith(Enchantment... others) {
        for (Enchantment other : others) {
            if (other != null) {
                conflicts.add(other);
            }
        }
        return this;
    }

    public String getSimpleName() {
        return simpleName;
    }

    @Override
    public String getName() {
        return "enchantment." + ThaumicTinkererReborn.MODID + "." + simpleName;
    }

    @Override
    public int getMaxLevel() {
        return maxLevel;
    }

    @Override
    public int getMinEnchantability(int level) {
        return 1 + (level - 1) * 10;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return getMinEnchantability(level) + 40;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return tableAllowed && super.canApplyAtEnchantingTable(stack);
    }

    @Override
    public boolean isAllowedOnBooks() {
        return true;
    }

    @Override
    public boolean canApplyTogether(Enchantment other) {
        return other != null && !conflicts.contains(other) && super.canApplyTogether(other);
    }

    /** Total level of this enchantment across every armour piece, for armour-borne effects. */
    public int totalOnArmour(EntityLivingBase entity) {
        int total = 0;
        for (ItemStack stack : entity.getArmorInventoryList()) {
            if (!stack.isEmpty()) {
                total += net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(this, stack);
            }
        }
        return total;
    }

    /** Level on one specific armour slot. */
    public int onSlot(EntityLivingBase entity, EntityEquipmentSlot slot) {
        ItemStack stack = entity.getItemStackFromSlot(slot);
        return stack.isEmpty() ? 0
                : net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(this, stack);
    }

    protected static boolean isHolding(EntityLivingBase entity, Enchantment enchantment) {
        return net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(enchantment,
                entity.getHeldItemMainhand()) > 0;
    }

    protected static int levelOn(Enchantment enchantment, EntityLivingBase entity) {
        return net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(enchantment,
                entity.getHeldItemMainhand());
    }

    protected boolean attackerHas(Entity source) {
        return source instanceof EntityLivingBase && levelOn(this, (EntityLivingBase) source) > 0;
    }
}
