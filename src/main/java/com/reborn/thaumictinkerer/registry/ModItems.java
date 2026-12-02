package com.reborn.thaumictinkerer.registry;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemBase;
import com.reborn.thaumictinkerer.items.ItemConnector;
import com.reborn.thaumictinkerer.items.ItemGas;
import com.reborn.thaumictinkerer.items.ItemGasRemover;
import com.reborn.thaumictinkerer.items.ItemIchorPouch;
import com.reborn.thaumictinkerer.items.ItemInfusedGrain;
import com.reborn.thaumictinkerer.items.ItemInfusedPotion;
import com.reborn.thaumictinkerer.items.ItemInfusedSeeds;
import com.reborn.thaumictinkerer.items.ItemMobAspect;
import com.reborn.thaumictinkerer.items.ItemResource;
import com.reborn.thaumictinkerer.items.ItemShareBook;
import com.reborn.thaumictinkerer.items.ItemSoulMould;
import com.reborn.thaumictinkerer.items.armor.ItemIchorArmor;
import com.reborn.thaumictinkerer.items.armor.ItemIchorArmorAdv;
import com.reborn.thaumictinkerer.items.armor.ItemRevealingHelm;
import com.reborn.thaumictinkerer.items.baubles.ItemBaubleReborn;
import com.reborn.thaumictinkerer.items.foci.ItemFocusDeflect;
import com.reborn.thaumictinkerer.items.foci.ItemFocusDislocation;
import com.reborn.thaumictinkerer.items.foci.ItemFocusEnderChest;
import com.reborn.thaumictinkerer.items.foci.ItemFocusFlight;
import com.reborn.thaumictinkerer.items.foci.ItemFocusHeal;
import com.reborn.thaumictinkerer.items.foci.ItemFocusRecall;
import com.reborn.thaumictinkerer.items.foci.ItemFocusShadowbeam;
import com.reborn.thaumictinkerer.items.foci.ItemFocusSmelt;
import com.reborn.thaumictinkerer.items.foci.ItemFocusTelekinesis;
import com.reborn.thaumictinkerer.items.foci.ItemFocusXPDrain;
import com.reborn.thaumictinkerer.items.tools.ItemIchorAxe;
import com.reborn.thaumictinkerer.items.tools.ItemIchorPick;
import com.reborn.thaumictinkerer.items.tools.ItemIchorShovel;
import com.reborn.thaumictinkerer.items.tools.ItemIchorSword;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;

@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ModItems {

    public static final CreativeTabs TAB = new ModCreativeTab(
            ThaumicTinkererReborn.MODID,
            () -> new ItemStack(ModItems.awakenedChest == null ? ModItems.darkQuartz : ModItems.awakenedChest));

    // ---- materials --------------------------------------------------------
    public static Item darkQuartz;
    public static Item resource;
    public static Item mobAspect;
    public static Item infusedGrain;
    public static Item infusedSeeds;
    public static Item brightNitor;
    public static Item protoclay;
    public static Item placementMirror;
    public static Item spellCloth;
    public static Item skyPearl;
    public static Item gaseousLightItem;
    public static Item gaseousShadowItem;
    public static Item gasRemover;
    public static Item connector;

    // ---- utility ----------------------------------------------------------
    public static Item shareBook;
    public static Item soulMould;
    public static Item ichorPouch;
    public static Item infusedPotion;

    // ---- equipment --------------------------------------------------------
    public static Item revealingHelm;
    public static Item ichorHelm;
    public static Item ichorChest;
    public static Item ichorLegs;
    public static Item ichorBoots;
    public static Item awakenedHelm;
    public static Item awakenedChest;
    public static Item awakenedLegs;
    public static Item awakenedBoots;

    // ---- tools ------------------------------------------------------------
    public static Item bloodSword;
    public static Item ichorSword;
    public static Item ichorPick;
    public static Item ichorAxe;
    public static Item ichorShovel;
    public static Item awakenedSword;
    public static Item awakenedPick;
    public static Item awakenedAxe;
    public static Item awakenedShovel;

    // ---- baubles ----------------------------------------------------------
    public static Item xpTalisman;
    public static Item cleansingTalisman;
    public static Item catAmulet;
    public static Item blockTalisman;

    // ---- foci -------------------------------------------------------------
    public static Item focusHeal;
    public static Item focusEnderChest;
    public static Item focusFlight;
    public static Item focusDislocation;
    public static Item focusSmelt;
    public static Item focusTelekinesis;
    public static Item focusDeflect;
    public static Item focusShadowbeam;
    public static Item focusXPDrain;
    public static Item focusRecall;

    private ModItems() {
    }

    @SubscribeEvent
    public static void onRegisterItems(RegistryEvent.Register<Item> event) {
        IForgeRegistry<Item> reg = event.getRegistry();

        darkQuartz = reg(reg, new ItemBase("dark_quartz"), "dark_quartz");
        resource = reg(reg, new ItemResource(), "resource");
        mobAspect = reg(reg, new ItemMobAspect(), "mob_aspect");
        infusedGrain = reg(reg, new ItemInfusedGrain(), "infused_grain");
        infusedSeeds = reg(reg, new ItemInfusedSeeds(), "infused_seeds");
        brightNitor = reg(reg, new com.reborn.thaumictinkerer.items.ItemBrightNitor(), "bright_nitor");
        protoclay = reg(reg, new ItemBase("protoclay"), "protoclay");
        placementMirror = reg(reg, new com.reborn.thaumictinkerer.items.ItemPlacementMirror(
                "placement_mirror"), "placement_mirror");
        spellCloth = reg(reg, new com.reborn.thaumictinkerer.items.ItemSpellCloth(), "spell_cloth");
        skyPearl = reg(reg, new com.reborn.thaumictinkerer.items.ItemSkyPearl(), "sky_pearl");
        gaseousLightItem = reg(reg, new ItemGas("gaseous_light_item", true), "gaseous_light_item");
        gaseousShadowItem = reg(reg, new ItemGas("gaseous_shadow_item", false), "gaseous_shadow_item");
        gasRemover = reg(reg, new ItemGasRemover(), "gas_remover");
        connector = reg(reg, new ItemConnector(), "connector");

        shareBook = reg(reg, new ItemShareBook(), "share_book");
        soulMould = reg(reg, new ItemSoulMould(), "soul_mould");
        ichorPouch = reg(reg, new ItemIchorPouch(), "ichor_pouch");
        infusedPotion = reg(reg, new ItemInfusedPotion(), "infused_potion");

        revealingHelm = reg(reg, new ItemRevealingHelm(), "revealing_helm");
        ichorHelm = reg(reg, new ItemIchorArmor(EntityEquipmentSlot.HEAD), "ichorcloth_helm");
        ichorChest = reg(reg, new ItemIchorArmor(EntityEquipmentSlot.CHEST), "ichorcloth_chest");
        ichorLegs = reg(reg, new ItemIchorArmor(EntityEquipmentSlot.LEGS), "ichorcloth_legs");
        ichorBoots = reg(reg, new ItemIchorArmor(EntityEquipmentSlot.FEET), "ichorcloth_boots");
        awakenedHelm = reg(reg, new ItemIchorArmorAdv(EntityEquipmentSlot.HEAD), "awakened_ichorcloth_helm");
        awakenedChest = reg(reg, new ItemIchorArmorAdv(EntityEquipmentSlot.CHEST), "awakened_ichorcloth_chest");
        awakenedLegs = reg(reg, new ItemIchorArmorAdv(EntityEquipmentSlot.LEGS), "awakened_ichorcloth_legs");
        awakenedBoots = reg(reg, new ItemIchorArmorAdv(EntityEquipmentSlot.FEET), "awakened_ichorcloth_boots");

        bloodSword = reg(reg, new com.reborn.thaumictinkerer.items.tools.ItemBloodSword(), "blood_sword");
        ichorSword = reg(reg, new ItemIchorSword("ichor_sword", false), "ichor_sword");
        ichorPick = reg(reg, new ItemIchorPick("ichor_pick", false), "ichor_pick");
        ichorAxe = reg(reg, new ItemIchorAxe("ichor_axe", false), "ichor_axe");
        ichorShovel = reg(reg, new ItemIchorShovel("ichor_shovel", false), "ichor_shovel");
        awakenedSword = reg(reg, new ItemIchorSword("awakened_ichor_sword", true), "awakened_ichor_sword");
        awakenedPick = reg(reg, new ItemIchorPick("awakened_ichor_pick", true), "awakened_ichor_pick");
        awakenedAxe = reg(reg, new ItemIchorAxe("awakened_ichor_axe", true), "awakened_ichor_axe");
        awakenedShovel = reg(reg, new ItemIchorShovel("awakened_ichor_shovel", true), "awakened_ichor_shovel");

        // Baubles is a soft dependency: only touch those classes when the mod is present.
        if (net.minecraftforge.fml.common.Loader.isModLoaded("baubles")) {
            xpTalisman = reg(reg, new ItemBaubleReborn("xp_talisman",
                    ItemBaubleReborn.Kind.XP), "xp_talisman");
            cleansingTalisman = reg(reg, new ItemBaubleReborn("cleansing_talisman",
                    ItemBaubleReborn.Kind.CLEANSING), "cleansing_talisman");
            catAmulet = reg(reg, new ItemBaubleReborn("cat_amulet",
                    ItemBaubleReborn.Kind.CAT), "cat_amulet");
            blockTalisman = reg(reg, new ItemBaubleReborn("black_hole_ring",
                    ItemBaubleReborn.Kind.BLOCK), "black_hole_ring");
        }

        focusHeal = reg(reg, new ItemFocusHeal(), "focus_heal");
        focusEnderChest = reg(reg, new ItemFocusEnderChest(), "focus_ender_chest");
        focusFlight = reg(reg, new ItemFocusFlight(), "focus_flight");
        focusDislocation = reg(reg, new ItemFocusDislocation(), "focus_dislocation");
        focusSmelt = reg(reg, new ItemFocusSmelt(), "focus_smelt");
        focusTelekinesis = reg(reg, new ItemFocusTelekinesis(), "focus_telekinesis");
        focusDeflect = reg(reg, new ItemFocusDeflect(), "focus_deflect");
        focusShadowbeam = reg(reg, new ItemFocusShadowbeam(), "focus_shadowbeam");
        focusXPDrain = reg(reg, new ItemFocusXPDrain(), "focus_xp_drain");
        focusRecall = reg(reg, new ItemFocusRecall(), "focus_recall");
    }

    private static Item reg(IForgeRegistry<Item> reg, Item item, String name) {
        if (item.getRegistryName() == null) {
            item.setRegistryName(ThaumicTinkererReborn.MODID, name);
        }
        item.setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        item.setCreativeTab(TAB);
        // Pin the creative tab layout: registry IDs drift between saves, so the
        // tab must not rely on them (see ModCreativeTab).
        ModCreativeTab.TAB_ORDER.add(item);
        reg.register(item);
        return item;
    }
}
