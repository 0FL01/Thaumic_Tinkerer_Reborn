package com.reborn.thaumictinkerer.enchant;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vis price list for the Osmotic Enchanter, ported from the 1.7.10
 * {@code EnchantmentManager}.
 *
 * <p>Every enchantment has a level-1 price in primal aspects; the actual price of level
 * {@code l} is {@code base * l * (1 + 0.2l)}, so level 1 costs 1.2x the base, level 2
 * costs 2.8x, level 3 costs 4.8x and so on. Prices of several enchantments simply add
 * up, exactly as the handbook describes.</p>
 *
 * <p>Only the six primal aspects can be paid, because the enchanter can only pull those
 * out of a wand. The original listed Beast for Lure, which made it impossible to finish;
 * following the handbook, that part is folded into Water here.</p>
 */
public final class EnchantCosts {

    public static final Aspect[] PRIMALS = {
            Aspect.AIR, Aspect.FIRE, Aspect.WATER, Aspect.EARTH, Aspect.ORDER, Aspect.ENTROPY
    };

    private static final Map<Enchantment, AspectList> BASE = new LinkedHashMap<>();
    /** Enchantments inside one group exclude each other. */
    private static final List<Enchantment[]> EXCLUSIVE = new ArrayList<>();
    /** Every enchantment the enchanter offers, in display order. */
    private static final List<Enchantment> ALL = new ArrayList<>();

    private static boolean inited;

    private EnchantCosts() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;

        add(Enchantments.PROTECTION, Aspect.EARTH, 10, Aspect.ENTROPY, 7);
        add(Enchantments.FIRE_PROTECTION, Aspect.FIRE, 10, Aspect.ENTROPY, 3, Aspect.WATER, 4);
        add(Enchantments.FEATHER_FALLING, Aspect.AIR, 16, Aspect.ORDER, 5);
        add(Enchantments.BLAST_PROTECTION, Aspect.EARTH, 5, Aspect.FIRE, 5, Aspect.ENTROPY, 8);
        add(Enchantments.PROJECTILE_PROTECTION, Aspect.AIR, 10, Aspect.ENTROPY, 7);
        add(Enchantments.RESPIRATION, Aspect.WATER, 10, Aspect.AIR, 8, Aspect.ORDER, 5);
        add(Enchantments.AQUA_AFFINITY, Aspect.WATER, 25, Aspect.ORDER, 20, Aspect.EARTH, 5);
        add(Enchantments.THORNS, Aspect.EARTH, 10, Aspect.ENTROPY, 12);

        add(Enchantments.SHARPNESS, Aspect.ORDER, 10);
        add(Enchantments.SMITE, Aspect.ORDER, 5, Aspect.AIR, 5);
        add(Enchantments.BANE_OF_ARTHROPODS, Aspect.ORDER, 5, Aspect.FIRE, 5);
        add(Enchantments.KNOCKBACK, Aspect.ENTROPY, 5, Aspect.AIR, 10);
        add(Enchantments.FIRE_ASPECT, Aspect.FIRE, 15, Aspect.EARTH, 4);
        add(Enchantments.LOOTING, Aspect.AIR, 10, Aspect.FIRE, 10, Aspect.WATER, 10,
                Aspect.EARTH, 10, Aspect.ORDER, 15, Aspect.ENTROPY, 15);

        add(Enchantments.EFFICIENCY, Aspect.ENTROPY, 12, Aspect.EARTH, 4);
        add(Enchantments.SILK_TOUCH, Aspect.ORDER, 50, Aspect.EARTH, 10, Aspect.ENTROPY, 10);
        add(Enchantments.UNBREAKING, Aspect.ORDER, 15, Aspect.WATER, 8, Aspect.EARTH, 8);
        add(Enchantments.FORTUNE, Aspect.AIR, 10, Aspect.FIRE, 10, Aspect.WATER, 10,
                Aspect.EARTH, 10, Aspect.ORDER, 15, Aspect.ENTROPY, 15);

        add(Enchantments.POWER, Aspect.EARTH, 5, Aspect.ORDER, 10);
        add(Enchantments.PUNCH, Aspect.AIR, 4, Aspect.EARTH, 10, Aspect.ENTROPY, 5);
        add(Enchantments.FLAME, Aspect.ENTROPY, 5, Aspect.FIRE, 20, Aspect.EARTH, 5);
        add(Enchantments.INFINITY, Aspect.ENTROPY, 40, Aspect.ORDER, 40, Aspect.EARTH, 10);

        add(Enchantments.LURE, Aspect.WATER, 40);
        add(Enchantments.LUCK_OF_THE_SEA, Aspect.ENTROPY, 20, Aspect.WATER, 20);

        add(Enchantments.FROST_WALKER, Aspect.ENTROPY, 16, Aspect.WATER, 16);
        add(Enchantments.DEPTH_STRIDER, Aspect.WATER, 16, Aspect.AIR, 16);
        add(Enchantments.MENDING, Aspect.WATER, 20, Aspect.FIRE, 20, Aspect.EARTH, 20,
                Aspect.AIR, 20, Aspect.ORDER, 20, Aspect.ENTROPY, 5);

        // Thaumcraft wand enchantments, straight from the original table.
        addQuietly(thaumcraft.common.config.Config.enchPotency, Aspect.ORDER, 15);
        addQuietly(thaumcraft.common.config.Config.enchFrugal,
                Aspect.WATER, 10, Aspect.EARTH, 10, Aspect.ENTROPY, 10);
        addQuietly(thaumcraft.common.config.Config.enchWandFortune,
                Aspect.AIR, 10, Aspect.FIRE, 10, Aspect.WATER, 10, Aspect.EARTH, 10,
                Aspect.ORDER, 15, Aspect.ENTROPY, 15);
        addQuietly(thaumcraft.common.config.Config.enchHaste,
                Aspect.AIR, 10, Aspect.ENTROPY, 5, Aspect.EARTH, 5);
        addQuietly(thaumcraft.common.config.Config.enchRepair,
                Aspect.WATER, 20, Aspect.FIRE, 20, Aspect.EARTH, 20, Aspect.AIR, 20,
                Aspect.ORDER, 20, Aspect.ENTROPY, 5);

        EXCLUSIVE.add(new Enchantment[]{Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION,
                Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION});
        EXCLUSIVE.add(new Enchantment[]{Enchantments.SHARPNESS, Enchantments.SMITE,
                Enchantments.BANE_OF_ARTHROPODS});
        EXCLUSIVE.add(new Enchantment[]{Enchantments.SILK_TOUCH, Enchantments.FORTUNE});
        EXCLUSIVE.add(new Enchantment[]{Enchantments.INFINITY, Enchantments.MENDING});
        EXCLUSIVE.add(new Enchantment[]{Enchantments.FROST_WALKER, Enchantments.DEPTH_STRIDER});
        // Aqua Affinity and Respiration do stack in vanilla, so they are not exclusive.

        // Modded enchantments: everything registered beyond the table above is
        // offered too, priced from its rarity and target category so any mod's
        // enchantments can be bought with vis.
        for (Enchantment enchantment : ForgeRegistries.ENCHANTMENTS.getValues()) {
            if (enchantment == null || BASE.containsKey(enchantment)
                    || enchantment.getRegistryName() == null) {
                continue;
            }
            add(enchantment, fallbackCost(enchantment));
        }
    }

    /** Rough vis price for an enchantment the original table does not list. */
    private static Object[] fallbackCost(Enchantment enchantment) {
        int base;
        switch (enchantment.getRarity()) {
            case COMMON:
                base = 8;
                break;
            case UNCOMMON:
                base = 12;
                break;
            case RARE:
                base = 16;
                break;
            default:
                base = 24;
                break;
        }
        Aspect primary = aspectFor(enchantment.type);
        return new Object[]{primary, base, Aspect.ENTROPY, Math.max(2, base / 3)};
    }

    private static Aspect aspectFor(net.minecraft.enchantment.EnumEnchantmentType type) {
        if (type == null) {
            return Aspect.ORDER;
        }
        switch (type) {
            case ARMOR:
            case ARMOR_FEET:
            case ARMOR_LEGS:
            case ARMOR_CHEST:
            case ARMOR_HEAD:
            case WEARABLE:
                return Aspect.EARTH;
            case WEAPON:
                return Aspect.ORDER;
            case DIGGER:
                return Aspect.ENTROPY;
            case BOW:
                return Aspect.AIR;
            case FISHING_ROD:
            case BREAKABLE:
                return Aspect.WATER;
            default:
                return Aspect.ORDER;
        }
    }

    private static void add(Enchantment enchantment, Object... pairs) {
        if (enchantment == null) {
            return;
        }
        AspectList list = new AspectList();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            list.add((Aspect) pairs[i], (Integer) pairs[i + 1]);
        }
        BASE.put(enchantment, list);
        ALL.add(enchantment);
    }

    /** Thaumcraft's enchantments may not exist if the API changes; skip them then. */
    private static void addQuietly(Enchantment enchantment, Object... pairs) {
        try {
            add(enchantment, pairs);
        } catch (Throwable ignored) {
            // Field missing or not yet initialised: the enchanter simply will not offer it.
        }
    }

    public static List<Enchantment> all() {
        init();
        return ALL;
    }

    public static AspectList base(Enchantment enchantment) {
        init();
        AspectList list = BASE.get(enchantment);
        return list == null ? new AspectList() : list;
    }

    public static boolean known(Enchantment enchantment) {
        init();
        return enchantment != null && BASE.containsKey(enchantment);
    }

    public static int maxLevel(Enchantment enchantment) {
        return enchantment == null ? 0 : Math.max(1, enchantment.getMaxLevel());
    }

    public static int minLevel(Enchantment enchantment) {
        return enchantment == null ? 1 : Math.max(1, enchantment.getMinLevel());
    }

    /** Price of one enchantment at one level, already rounded like the original. */
    public static AspectList cost(Enchantment enchantment, int level) {
        AspectList base = base(enchantment);
        AspectList out = new AspectList();
        double factor = level * (1.0D + level * 0.2D);
        for (Aspect aspect : base.getAspects()) {
            int amount = (int) (base.getAmount(aspect) * factor);
            if (amount > 0) {
                out.add(aspect, amount);
            }
        }
        return out;
    }

    /** May {@code enchantment} be added to {@code stack} next to what is already chosen? */
    public static boolean canApply(ItemStack stack, Enchantment enchantment, List<Integer> chosen) {
        init();
        if (stack.isEmpty() || enchantment == null || !ALL.contains(enchantment)) {
            return false;
        }
        if (chosen.contains(Enchantment.getEnchantmentID(enchantment))) {
            return false;
        }
        if (enchantment.type == null || !enchantment.type.canEnchantItem(stack.getItem())
                || !enchantment.canApply(stack)) {
            return false;
        }
        // Modded enchantments declare their own conflicts, so honour them in
        // addition to the hand-written exclusivity groups of the original.
        for (int id : chosen) {
            Enchantment other = Enchantment.getEnchantmentByID(id);
            if (other != null && !other.isCompatibleWith(enchantment)) {
                return false;
            }
        }
        for (Enchantment[] group : EXCLUSIVE) {
            if (!contains(group, enchantment)) {
                continue;
            }
            for (Enchantment other : group) {
                if (other != enchantment && chosen.contains(Enchantment.getEnchantmentID(other))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean contains(Enchantment[] group, Enchantment enchantment) {
        for (Enchantment entry : group) {
            if (entry == enchantment) {
                return true;
            }
        }
        return false;
    }

    /** Everything this item could still take, in table order. */
    public static List<Enchantment> available(ItemStack stack, List<Integer> chosen) {
        List<Enchantment> out = new ArrayList<>();
        // Like the original: an item that already carries enchantments is left alone.
        if (stack.isEmpty() || stack.getItem().getItemEnchantability() <= 0
                || stack.isItemEnchanted()) {
            return out;
        }
        for (Enchantment enchantment : all()) {
            if (canApply(stack, enchantment, chosen)) {
                out.add(enchantment);
            }
        }
        return out;
    }

    /** Total price of a whole selection; used by the tile and by the button check. */
    public static AspectList total(List<Integer> ids, List<Integer> levels) {
        AspectList out = new AspectList();
        for (int i = 0; i < ids.size() && i < levels.size(); i++) {
            Enchantment enchantment = Enchantment.getEnchantmentByID(ids.get(i));
            if (enchantment == null) {
                continue;
            }
            AspectList price = cost(enchantment, levels.get(i));
            for (Aspect aspect : price.getAspects()) {
                out.add(aspect, price.getAmount(aspect));
            }
        }
        return out;
    }
}
