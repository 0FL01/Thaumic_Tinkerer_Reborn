package com.reborn.thaumictinkerer.enchantment;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.init.Enchantments;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

/** The fourteen Thaumic Tinkerer enchantments. */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ModEnchantments {

    public static Enchantment autoSmelt;
    public static Enchantment desintegrate;
    public static Enchantment shatter;
    public static Enchantment tunnel;
    public static Enchantment quickDraw;
    public static Enchantment slowFall;
    public static Enchantment shockwave;
    public static Enchantment ascentBoost;
    public static Enchantment pounce;
    public static Enchantment vampirism;
    public static Enchantment valiance;
    public static Enchantment dispersedStrikes;
    public static Enchantment focusedStrikes;
    public static Enchantment finalStrike;

    private ModEnchantments() {
    }

    @SubscribeEvent
    public static void onRegisterEnchantments(RegistryEvent.Register<Enchantment> event) {
        IForgeRegistry<Enchantment> reg = event.getRegistry();

        // Flaming Touch: wood-only digging, may rarely appear in a plain table.
        autoSmelt = reg(reg, (EnchantmentReborn) new EnchantmentReborn("autosmelt", Enchantment.Rarity.COMMON,
                EnumEnchantmentType.DIGGER, 1, true,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.EFFICIENCY));
        desintegrate = reg(reg, (EnchantmentReborn) new EnchantmentReborn("desintegrate", Enchantment.Rarity.UNCOMMON,
                EnumEnchantmentType.DIGGER, 1,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND));
        shatter = reg(reg, (EnchantmentReborn) new EnchantmentReborn("shatter", Enchantment.Rarity.RARE,
                EnumEnchantmentType.DIGGER, 5,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.EFFICIENCY));
        tunnel = reg(reg, (EnchantmentReborn) new EnchantmentReborn("tunnel", Enchantment.Rarity.RARE,
                EnumEnchantmentType.DIGGER, 5,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.EFFICIENCY));
        quickDraw = reg(reg, (EnchantmentReborn) new EnchantmentReborn("quickdraw", Enchantment.Rarity.UNCOMMON,
                EnumEnchantmentType.BOW, 5,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.PUNCH));
        slowFall = reg(reg, (EnchantmentReborn) new EnchantmentReborn("slowfall", Enchantment.Rarity.UNCOMMON,
                EnumEnchantmentType.ARMOR_FEET, 3, EntityEquipmentSlot.FEET)
                .conflictsWith(Enchantments.FEATHER_FALLING));
        shockwave = reg(reg, (EnchantmentReborn) new EnchantmentReborn("shockwave", Enchantment.Rarity.RARE,
                EnumEnchantmentType.ARMOR_FEET, 5, EntityEquipmentSlot.FEET)
                .conflictsWith(Enchantments.FEATHER_FALLING));
        // Ascent Boost: one extra block of jump per level, may rarely appear in a plain table.
        ascentBoost = reg(reg, new EnchantmentReborn("ascentboost", Enchantment.Rarity.UNCOMMON,
                EnumEnchantmentType.ARMOR_LEGS, 5, true, EntityEquipmentSlot.LEGS));
        pounce = reg(reg, new EnchantmentReborn("pounce", Enchantment.Rarity.UNCOMMON,
                EnumEnchantmentType.ARMOR_LEGS, 5, EntityEquipmentSlot.LEGS));
        vampirism = reg(reg, (EnchantmentReborn) new EnchantmentReborn("vampirism", Enchantment.Rarity.RARE,
                EnumEnchantmentType.WEAPON, 1,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK,
                        Enchantments.FIRE_ASPECT, Enchantments.LOOTING));
        valiance = reg(reg, (EnchantmentReborn) new EnchantmentReborn("valiance", Enchantment.Rarity.RARE,
                EnumEnchantmentType.WEAPON, 1,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK,
                        Enchantments.FIRE_ASPECT, Enchantments.LOOTING));
        dispersedStrikes = reg(reg, (EnchantmentReborn) new EnchantmentReborn("dispersedstrikes", Enchantment.Rarity.RARE,
                EnumEnchantmentType.WEAPON, 1,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK,
                        Enchantments.FIRE_ASPECT, Enchantments.LOOTING));
        focusedStrikes = reg(reg, (EnchantmentReborn) new EnchantmentReborn("focusedstrikes", Enchantment.Rarity.RARE,
                EnumEnchantmentType.WEAPON, 1,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK,
                        Enchantments.FIRE_ASPECT, Enchantments.LOOTING));
        finalStrike = reg(reg, (EnchantmentReborn) new EnchantmentReborn("finalstrike", Enchantment.Rarity.VERY_RARE,
                EnumEnchantmentType.WEAPON, 5,
                EntityEquipmentSlot.MAINHAND, EntityEquipmentSlot.OFFHAND)
                .conflictsWith(Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK,
                        Enchantments.FIRE_ASPECT, Enchantments.LOOTING));

        // Shared digging conflicts: the four digger enchants exclude each other.
        diggerConflict(autoSmelt, shatter, tunnel, desintegrate);
        diggerConflict(shatter, autoSmelt, tunnel, desintegrate);
        diggerConflict(tunnel, autoSmelt, shatter, desintegrate);

        // The five strike enchantments exclude each other.
        strikeConflict(vampirism, valiance, dispersedStrikes, focusedStrikes, finalStrike);
        strikeConflict(valiance, vampirism, dispersedStrikes, focusedStrikes, finalStrike);
        strikeConflict(dispersedStrikes, vampirism, valiance, focusedStrikes, finalStrike);
        strikeConflict(focusedStrikes, vampirism, valiance, dispersedStrikes, finalStrike);
        strikeConflict(finalStrike, vampirism, valiance, dispersedStrikes, focusedStrikes);

        // Slow fall and shockwave exclude each other as well.
        diggerConflict(slowFall, shockwave);
        diggerConflict(shockwave, slowFall);

        // Desintegrate refuses everything except Unbreaking (and Thaumcraft's Repair).
        EnchantmentReborn des = (EnchantmentReborn) desintegrate;
        for (Enchantment enchantment : ForgeRegistries.ENCHANTMENTS.getValues()) {
            if (enchantment == null || enchantment == desintegrate || enchantment == Enchantments.UNBREAKING
                    || isTcRepair(enchantment)) {
                continue;
            }
            des.conflictsWith(enchantment);
        }
    }

    /** Thaumcraft's automatic repair enchant may coexist with anything, like Unbreaking. */
    private static boolean isTcRepair(Enchantment enchantment) {
        try {
            return enchantment == thaumcraft.common.config.Config.enchRepair;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void diggerConflict(Enchantment enchantment, Enchantment... others) {
        ((EnchantmentReborn) enchantment).conflictsWith(others);
    }

    private static void strikeConflict(Enchantment enchantment, Enchantment... others) {
        ((EnchantmentReborn) enchantment).conflictsWith(others);
    }

    private static Enchantment reg(IForgeRegistry<Enchantment> reg, Enchantment enchantment) {
        reg.register(enchantment);
        return enchantment;
    }
}
