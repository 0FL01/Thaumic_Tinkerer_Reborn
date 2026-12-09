package com.reborn.thaumictinkerer.research;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.enchantment.ModEnchantments;
import com.reborn.thaumictinkerer.items.ItemResource;
import com.reborn.thaumictinkerer.recipes.ModRecipes;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategoryList;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

import java.util.ArrayList;
import java.util.List;

/** The Thaumic Tinkerer research tab, laid out from the original coordinates. */
public final class ModResearch {

    public static final String CATEGORY = "THAUMICTINKERER";
    private static final String PREFIX = "thaumictinkererreborn.research_page.";

    private ModResearch() {
    }

    public static void registerCategory() {
        ResearchCategories.registerCategory(CATEGORY,
                new ResourceLocation(ThaumicTinkererReborn.MODID, "textures/misc/r_enchanting.png"),
                new ResourceLocation(ThaumicTinkererReborn.MODID, "textures/misc/background.png"));
    }

    public static void register() {
        // ---- fundamentals --------------------------------------------------
        root("DARK_QUARTZ", -4, -4, new ItemStack(ModItems.darkQuartz),
                new AspectList().add(Aspect.CRYSTAL, 2).add(Aspect.ORDER, 1),
                textPage("DARK_QUARTZ"), arcane("DarkQuartz"));

        child("INTERFACE", -3, -4, 1, new ItemStack(ModBlocks.transvectorInterface),
                new AspectList().add(Aspect.ENTROPY, 4).add(Aspect.ORDER, 4), "DARK_QUARTZ",
                textPage("INTERFACE"), arcane("Interface"), textPage("INTERFACE_2"),
                arcane("Connector"));

        secondary("CONNECTOR", -2, -4, new ItemStack(ModItems.connector),
                new AspectList().add(Aspect.ORDER, 1), "INTERFACE",
                textPage("CONNECTOR"), arcane("Connector"));

        root("GASEOUS_LIGHT", 0, -4, new ItemStack(ModItems.gaseousLightItem),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.LIGHT, 2),
                textPage("GASEOUS_LIGHT"), crucible("GaseousLight"));

        child("GASEOUS_SHADOW", 1, -4, 1, new ItemStack(ModItems.gaseousShadowItem),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.DARKNESS, 2), "GASEOUS_LIGHT",
                textPage("GASEOUS_SHADOW"), crucible("GaseousShadow"));

        child("BRIGHT_NITOR", 2, -4, 1, new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.LIGHT, 2).add(Aspect.ENERGY, 1)
                        .add(Aspect.FIRE, 1).add(Aspect.AIR, 1),
                "GASEOUS_LIGHT", textPage("BRIGHT_NITOR"), crucible("BrightNitor"));

        secondary("GAS_REMOVER", -2, -5, new ItemStack(ModItems.gasRemover),
                new AspectList().add(Aspect.DARKNESS, 2).add(Aspect.LIGHT, 2), "GASEOUS_SHADOW",
                textPage("GAS_REMOVER"), arcane("GasRemover"));

        child("SPELL_CLOTH", 3, 2, 2, new ItemStack(ModItems.spellCloth),
                new AspectList().add(Aspect.MAGIC, 2).add(Aspect.CLOTH, 1), "ENCHFABRIC",
                textPage("SPELL_CLOTH"), crucible("SpellCloth"));

        // ---- foci ----------------------------------------------------------
        new ResearchItem("FOCUS", CATEGORY, new AspectList().add(Aspect.MAGIC, 1), 0, -1, 0,
                new ItemStack(ModItems.focusSmelt))
                .setPages(textPage("FOCUS")).setStub().setRound().registerResearchItem();

        child("FOCUS_SMELT", 0, -2, 2, new ItemStack(ModItems.focusSmelt),
                new AspectList().add(Aspect.FIRE, 2).add(Aspect.ENERGY, 1).add(Aspect.MAGIC, 1),
                "FOCUS", textPage("FOCUS_SMELT"), arcane("FocusSmelt"));

        child("FOCUS_HEAL", 1, -2, 2, new ItemStack(ModItems.focusHeal),
                new AspectList().add(Aspect.LIFE, 2).add(Aspect.WATER, 2), "FOCUS_SMELT",
                textPage("FOCUS_HEAL"), infusion("FocusHeal"));
        child("FOCUS_ENDER_CHEST", 2, -2, 2, new ItemStack(ModItems.focusEnderChest),
                new AspectList().add(Aspect.ELDRITCH, 2).add(Aspect.VOID, 1).add(Aspect.MAGIC, 1),
                "FOCUS_SMELT", textPage("FOCUS_ENDER_CHEST"), arcane("FocusEnderChest"));
        child("FOCUS_FLIGHT", 1, -3, 2, new ItemStack(ModItems.focusFlight),
                new AspectList().add(Aspect.MOTION, 1).add(Aspect.MAGIC, 1).add(Aspect.AIR, 2),
                "FOCUS_SMELT", textPage("FOCUS_FLIGHT"), infusion("FocusFlight"));
        child("FOCUS_TELEKINESIS", 2, -3, 2, new ItemStack(ModItems.focusTelekinesis),
                new AspectList().add(Aspect.ELDRITCH, 2).add(Aspect.MAGIC, 1).add(Aspect.MOTION, 1),
                "FOCUS_FLIGHT", textPage("FOCUS_TELEKINESIS"), infusion("FocusTelekinesis"));
        child("FOCUS_DISLOCATION", 3, -3, 2, new ItemStack(ModItems.focusDislocation),
                new AspectList().add(Aspect.ELDRITCH, 2).add(Aspect.MAGIC, 1).add(Aspect.EXCHANGE, 1),
                "FOCUS_TELEKINESIS", textPage("FOCUS_DISLOCATION"), infusion("FocusDislocation"));
        child("FOCUS_DEFLECT", 3, -2, 3, new ItemStack(ModItems.focusDeflect),
                new AspectList().add(Aspect.MOTION, 2).add(Aspect.AIR, 1).add(Aspect.ORDER, 1),
                "FOCUS_ENDER_CHEST", textPage("FOCUS_DEFLECT"), infusion("FocusDeflect"));

        // 仙域召唤与阴影之束：原作各自独立一页（KamiResearchItem），配方是注魔。
        if (ModItems.focusRecall != null) {
            child("FOCUS_RECALL", 1, -1, 5, new ItemStack(ModItems.focusRecall),
                    new AspectList().add(Aspect.TRAVEL, 2).add(Aspect.ELDRITCH, 1)
                            .add(Aspect.FLIGHT, 1).add(Aspect.MAGIC, 1), "WARP_GATE",
                    textPage("FOCUS_RECALL"), infusion("FocusRecall"));
        }
        if (ModItems.focusShadowbeam != null) {
            child("FOCUS_SHADOWBEAM", 2, -1, 5, new ItemStack(ModItems.focusShadowbeam),
                    new AspectList().add(Aspect.DARKNESS, 2).add(Aspect.MAGIC, 1)
                            .add(Aspect.ELDRITCH, 1).add(Aspect.TAINT, 1), "ICHORCLOTH_ROD",
                    textPage("FOCUS_SHADOWBEAM"), infusion("FocusShadowbeam"));
        }

        // ---- machines ------------------------------------------------------
        child("ENCHANTER", -1, 0, 2, new ItemStack(ModBlocks.block(BlockDevice.Kind.ENCHANTER)),
                new AspectList().add(Aspect.MAGIC, 2).add(Aspect.MIND, 2), "DARK_QUARTZ",
                textPage("ENCHANTER"), arcane("Enchanter"));
        child("ANIMATION_TABLET", 3, 0, 3, new ItemStack(ModBlocks.block(BlockDevice.Kind.ANIMATION_TABLET)),
                new AspectList().add(Aspect.MOTION, 2).add(Aspect.MIND, 1)
                        .add(Aspect.MECHANISM, 1), "MAGNETS",
                textPage("ANIMATION_TABLET"), arcane("AnimationTablet"));
        child("REPAIRER", 1, 0, 2, new ItemStack(ModBlocks.block(BlockDevice.Kind.REPAIRER)),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.ORDER, 1), "DARK_QUARTZ",
                textPage("REPAIRER"), arcane("Repairer"));
        // 原作的磁铁只有一页（MAGNETS），两种磁铁的奥术配方都挂在这一页上。
        child("MAGNETS", 2, 0, 3, new ItemStack(ModBlocks.block(BlockDevice.Kind.MAGNET)),
                new AspectList().add(Aspect.MECHANISM, 2).add(Aspect.MOTION, 1)
                        .add(Aspect.SENSES, 1), "INTERFACE",
                textPage("MAGNETS"), arcane("Magnet"), arcane("MobMagnet"));
        child("FUNNEL", -1, 1, 2, new ItemStack(ModBlocks.block(BlockDevice.Kind.FUNNEL)),
                new AspectList().add(Aspect.WATER, 2).add(Aspect.EXCHANGE, 1), "BRIGHT_NITOR",
                textPage("FUNNEL"), arcane("Funnel"));
        child("DISLOCATOR", -2, 0, 3, new ItemStack(ModBlocks.block(BlockDevice.Kind.DISLOCATOR)),
                new AspectList().add(Aspect.EXCHANGE, 2).add(Aspect.TRAVEL, 2), "INTERFACE",
                textPage("DISLOCATOR"), arcane("Dislocator"));
        // 死灵祭坛（SUMMON）：原作以咒灵之剑为前置，配方是奥术合成。
        child("SUMMON", 2, 1, 4, new ItemStack(ModBlocks.block(BlockDevice.Kind.SPAWNER)),
                new AspectList().add(Aspect.BEAST, 2).add(Aspect.SOUL, 2), "BLOOD_SWORD",
                textPage("SUMMON"), arcane("Spawner"));
        // 咒灵之剑：原作独立一页（不稳定度 6 的注魔），不再挂在 KAMI 大页下面。
        child("BLOOD_SWORD", 4, 1, 3, new ItemStack(ModItems.bloodSword),
                new AspectList().add(Aspect.HUNGER, 2).add(Aspect.WEAPON, 1)
                        .add(Aspect.FLESH, 1).add(Aspect.SOUL, 1), "CLEANSING_TALISMAN",
                textPage("BLOOD_SWORD"), infusion("BloodSword"));
        // 悬浮平台与仙域平台（含中继）：原作同样是独立页。
        child("PLATFORM", 1, 2, 3, new ItemStack(ModBlocks.block(BlockDevice.Kind.PLATFORM)),
                new AspectList().add(Aspect.SENSES, 2).add(Aspect.TREE, 1)
                        .add(Aspect.MOTION, 1), "CLEANSING_TALISMAN",
                textPage("PLATFORM"), arcane("Platform"));
        child("LEVITATOR", 0, 2, 3, new ItemStack(ModBlocks.block(BlockDevice.Kind.MOBILIZER)),
                new AspectList().add(Aspect.MOTION, 2).add(Aspect.ORDER, 2), "MAGNETS",
                textPage("LEVITATOR"), infusion("Mobilizer"),
                textPage("LEVITATOR_2"), arcane("MobilizerRelay"));
        child("WARP_GATE", 0, 1, 4, new ItemStack(ModBlocks.block(BlockDevice.Kind.WARP_GATE)),
                new AspectList().add(Aspect.TRAVEL, 2).add(Aspect.ELDRITCH, 2), "ANIMATION_TABLET",
                textPage("WARP_GATE"), infusion("SkyPearl"), textPage("WARP_GATE_2"),
                arcane("WarpGate"));

        // ---- ichorium ------------------------------------------------------
        // The dimensional shards are common knowledge: a stub page, as in the original.
        stub("DIMENSION_SHARDS", 2, 2, ItemResource.stack(ItemResource.ENDER_SHARD, 1),
                textPage("DIMENSION_SHARDS"));

        // Ichor stays hidden until (nearly) everything else is done, like the original
        // KamiResearchItem: every research that has a parent becomes a hidden parent.
        kamiRoot("ICHOR", 0, 3, ItemResource.stack(ItemResource.ICHOR, 1),
                new AspectList().add(Aspect.MAGIC, 3).add(Aspect.LIFE, 2).add(Aspect.AURA, 2),
                textPage("ICHOR"), infusion("Ichor"), arcane("IchorWand"));

        child("ICHOR_CLOTH", 1, 3, 3, ItemResource.stack(ItemResource.ICHOR_CLOTH, 1),
                new AspectList().add(Aspect.CLOTH, 2).add(Aspect.LIGHT, 1).add(Aspect.CRAFT, 1),
                "ICHOR", textPage("ICHOR_CLOTH"), arcane("ICHOR_CLOTH"));

        // 无底袋：原作独立一页（父节点为灵布），配方是注魔。
        if (ModItems.ichorPouch != null) {
            child("ICHOR_POUCH", 0, 4, 5, new ItemStack(ModItems.ichorPouch),
                    new AspectList().add(Aspect.VOID, 2).add(Aspect.CLOTH, 1)
                            .add(Aspect.ELDRITCH, 1).add(Aspect.MAN, 1), "ICHOR_CLOTH",
                    textPage("ICHOR_POUCH"), infusion("IchorPouch"));
        }

        child("ICHORIUM", 1, 5, 3, ItemResource.stack(ItemResource.ICHORIUM, 1),
                new AspectList().add(Aspect.METAL, 2).add(Aspect.LIGHT, 1).add(Aspect.CRAFT, 1),
                "ICHOR_CLOTH", textPage("ICHORIUM"), arcane("ICHORIUM"));

        child("ICHOR_CAP", 2, 5, 3, ItemResource.stack(ItemResource.ICHOR_CAP, 1),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.METAL, 1).add(Aspect.MAGIC, 1),
                "ICHORIUM", textPage("ICHOR_CAP"), arcane("ICHOR_CAP"));

        // 灵宝工具：原作把四件工具放在同一页研究上（ICHOR_TOOLS），配方本身
        // 也以它为解锁键。缺了这页，四件工具的奥术合成永远不会出现。
        child("ICHOR_TOOLS", 3, 5, 5, new ItemStack(ModItems.ichorPick),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.WEAPON, 1)
                        .add(Aspect.METAL, 1).add(Aspect.CRAFT, 1),
                "ICHORIUM", textPage("ICHOR_TOOLS"),
                arcane("IchorPick"), arcane("IchorShovel"),
                arcane("IchorAxe"), arcane("IchorSword"));

        // Kami tier: the awakened tier keeps a shared page; every other recipe that
        // used to hide here (pouch, blood sword, both foci, mobilizer) now has its
        // own entry, as in the original.
        child("KAMI", 1, 6, 5, new ItemStack(ModItems.awakenedSword),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.MAGIC, 2)
                        .add(Aspect.CRAFT, 1).add(Aspect.ENERGY, 1),
                "ICHORIUM", textPage("KAMI"),
                infusion("AwakenedIchorSword"), infusion("AwakenedIchorPick"),
                infusion("AwakenedIchorAxe"), infusion("AwakenedIchorShovel"));

        child("ICHORCLOTH_ROD", 2, 4, 3, ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.CLOTH, 1).add(Aspect.MAGIC, 1),
                "ICHOR_CLOTH", textPage("ICHORCLOTH_ROD"), infusion("ICHORCLOTH_ROD"));

        child("PROTOCLAY", 3, 6, 5, new ItemStack(ModItems.protoclay),
                new AspectList().add(Aspect.TOOL, 2).add(Aspect.MINE, 1)
                        .add(Aspect.MAN, 1).add(Aspect.MECHANISM, 1),
                "ICHOR", textPage("PROTOCLAY"), infusion("Protoclay"));

        // 灵魂要素：两级提纯都走注魔，没有工作台配方，页面上各放一张示例。
        child("SOUL_ASPECT", 4, 2, 3, new ItemStack(ModItems.mobAspect),
                new AspectList().add(Aspect.SOUL, 2).add(Aspect.DEATH, 1)
                        .add(Aspect.BEAST, 1),
                "ICHOR", textPage("SOUL_ASPECT"),
                soulPage("CondensedSoul_"), soulPage("InfusedSoul_"));

        child("BEDROCK_DIMENSION", 0, 5, 5, new ItemStack(ModItems.awakenedPick),
                new AspectList().add(Aspect.ELDRITCH, 3).add(Aspect.TRAVEL, 3).add(Aspect.EARTH, 2),
                "ICHOR", textPage("BEDROCK_DIMENSION"));

        // ---- armour --------------------------------------------------------
        child("REVEALING_HELM", -2, 2, 1, new ItemStack(ModItems.revealingHelm),
                new AspectList().add(Aspect.AURA, 2).add(Aspect.ARMOR, 1), "GOGGLES",
                textPage("REVEALING_HELM"), arcane("RevealingHelm"));

        child("ICHORCLOTH_ARMOR", -1, 4, 5, new ItemStack(ModItems.ichorChest),
                new AspectList().add(Aspect.ARMOR, 2).add(Aspect.CLOTH, 1)
                        .add(Aspect.LIGHT, 1).add(Aspect.CRAFT, 1), "ICHOR",
                textPage("ICHORCLOTH_ARMOR"),
                arcane("IchorclothHelm"), arcane("IchorclothChest"),
                arcane("IchorclothLegs"), arcane("IchorclothBoots"));

        child("GEM_HELM", -2, 3, 5, new ItemStack(ModItems.awakenedHelm),
                new AspectList().add(Aspect.WATER, 2).add(Aspect.HEAL, 1)
                        .add(Aspect.HUNGER, 1).add(Aspect.AURA, 1), "ICHORCLOTH_ARMOR",
                textPage("GEM_HELM"), infusion("AwakenedIchorclothHelm"));

        child("GEM_CHEST", -3, 4, 5, new ItemStack(ModItems.awakenedChest),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.MOTION, 1)
                        .add(Aspect.FLIGHT, 1).add(Aspect.ELDRITCH, 1), "ICHORCLOTH_ARMOR",
                textPage("GEM_CHEST"), infusion("AwakenedIchorclothChest"));

        child("GEM_LEGS", -3, 5, 5, new ItemStack(ModItems.awakenedLegs),
                new AspectList().add(Aspect.FIRE, 2).add(Aspect.HEAL, 1)
                        .add(Aspect.GREED, 1).add(Aspect.ENERGY, 1), "ICHORCLOTH_ARMOR",
                textPage("GEM_LEGS"), infusion("AwakenedIchorclothLegs"),
                textPage("GEM_LEGS_2"));

        child("GEM_BOOTS", -2, 6, 5, new ItemStack(ModItems.awakenedBoots),
                new AspectList().add(Aspect.EARTH, 2).add(Aspect.TRAVEL, 1)
                        .add(Aspect.MINE, 1).add(Aspect.PLANT, 1), "ICHORCLOTH_ARMOR",
                textPage("GEM_BOOTS"), infusion("AwakenedIchorclothBoots"));

        // ---- baubles -------------------------------------------------------
        if (ModItems.xpTalisman != null) {
            child("XP_TALISMAN", -4, -2, 2, new ItemStack(ModItems.xpTalisman),
                    new AspectList().add(Aspect.GREED, 2).add(Aspect.MAGIC, 1).add(Aspect.MAN, 1),
                    "DARK_QUARTZ", textPage("XP_TALISMAN"), infusion("XPTalisman"));

            child("CLEANSING_TALISMAN", -4, -1, 2, new ItemStack(ModItems.cleansingTalisman),
                    new AspectList().add(Aspect.HEAL, 2).add(Aspect.ORDER, 1).add(Aspect.POISON, 1),
                    "DARK_QUARTZ", textPage("CLEANSING_TALISMAN"), infusion("CleansingTalisman"));
        }

        if (ModItems.catAmulet != null) {
            child("CAT_AMULET", -4, 2, 3, new ItemStack(ModItems.catAmulet),
                    new AspectList().add(Aspect.MIND, 2).add(Aspect.ORDER, 1)
                            .add(Aspect.DARKNESS, 1).add(Aspect.DEATH, 1),
                    "ICHOR", textPage("CAT_AMULET"), infusion("CatAmulet"));
        }

        if (ModItems.blockTalisman != null) {
            child("BLOCK_TALISMAN", -4, 3, 3, new ItemStack(ModItems.blockTalisman),
                    new AspectList().add(Aspect.VOID, 2).add(Aspect.DARKNESS, 1)
                            .add(Aspect.ELDRITCH, 1).add(Aspect.MAGIC, 1),
                    "ICHOR", textPage("BLOCK_TALISMAN"), infusion("BlockTalisman"));
        }

        child("ENCHANTMENT", 3, 1, 3, new ItemStack(Items.ENCHANTED_BOOK),
                new AspectList().add(Aspect.MAGIC, 2).add(Aspect.MIND, 3), "FOCUS",
                textPage("ENCHANTMENT"));

        // ---- elemental potions and fire ------------------------------------
        child("POTION", 2, 3, 3, new ItemStack(ModItems.infusedPotion, 1, 0),
                new AspectList().add(Aspect.WATER, 2).add(Aspect.MAGIC, 2), "ICHOR",
                textPage("POTION"), crucible("InfusedPotionAer"));

        child("FIRE_AER", 4, 3, 2, new ItemStack(ModBlocks.fireAer),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.FIRE, 2), "POTION",
                textPage("FIRE_AER"), crucible("FireAer"));
        secondary("FIRE_IGNIS", 5, 3, new ItemStack(ModBlocks.fireIgnis),
                new AspectList().add(Aspect.FIRE, 2), "FIRE_AER",
                textPage("FIRE_IGNIS"), crucible("FireIgnis"));
        secondary("FIRE_TERRA", 4, 4, new ItemStack(ModBlocks.fireTerra),
                new AspectList().add(Aspect.EARTH, 2), "FIRE_AER",
                textPage("FIRE_TERRA"), crucible("FireTerra"));
        secondary("FIRE_AQUA", 5, 4, new ItemStack(ModBlocks.fireAqua),
                new AspectList().add(Aspect.WATER, 2), "FIRE_AER",
                textPage("FIRE_AQUA"), crucible("FireAqua"));
        secondary("FIRE_ORDO", 4, 5, new ItemStack(ModBlocks.fireOrdo),
                new AspectList().add(Aspect.ORDER, 2), "FIRE_AER",
                textPage("FIRE_ORDO"), crucible("FireOrdo"));
        secondary("FIRE_PERDITIO", 5, 5, new ItemStack(ModBlocks.firePerditio),
                new AspectList().add(Aspect.ENTROPY, 2), "FIRE_AER",
                textPage("FIRE_PERDITIO"), crucible("FirePerditio"));

        child("INFUSED_SEEDS", 1, 4, 2, new ItemStack(ModItems.infusedSeeds),
                new AspectList().add(Aspect.CROP, 2).add(Aspect.LIFE, 2), "ICHOR",
                textPage("INFUSED_SEEDS"), crucible("InfusedSeeds"));

        // Enchantment entries so the infusion recipes are reachable.
        enchant("ENCHANT_AUTOSMELT", ModEnchantments.autoSmelt, 6, 0);
        enchant("ENCHANT_DESINTEGRATE", ModEnchantments.desintegrate, 7, 0);
        enchant("ENCHANT_SHATTER", ModEnchantments.shatter, 8, 0);
        enchant("ENCHANT_TUNNEL", ModEnchantments.tunnel, 9, 0);
        enchant("ENCHANT_QUICKDRAW", ModEnchantments.quickDraw, 6, 1);
        enchant("ENCHANT_SLOWFALL", ModEnchantments.slowFall, 7, 1);
        enchant("ENCHANT_SHOCKWAVE", ModEnchantments.shockwave, 8, 1);
        enchant("ENCHANT_ASCENTBOOST", ModEnchantments.ascentBoost, 9, 1);
        enchant("ENCHANT_POUNCE", ModEnchantments.pounce, 6, 2);
        enchant("ENCHANT_VAMPIRISM", ModEnchantments.vampirism, 7, 2);
        enchant("ENCHANT_VALIANCE", ModEnchantments.valiance, 8, 2);
        enchant("ENCHANT_DISPERSED", ModEnchantments.dispersedStrikes, 6, 3);
        enchant("ENCHANT_FOCUSED", ModEnchantments.focusedStrikes, 7, 3);
        enchant("ENCHANT_FINALSTRIKE", ModEnchantments.finalStrike, 8, 3);
    }

    /* ----------------------------------------------------------- helpers */

    /** Auto-unlocked stub entry: shows pages but needs no research. */
    private static void stub(String key, int col, int row, ItemStack icon, ResearchPage... pages) {
        new ResearchItem(key, CATEGORY, new AspectList(), col, row, 1, icon)
                .setPages(pages).setAutoUnlock().setRound().registerResearchItem();
    }

    /**
     * Kami root. Mirrors the original {@code KamiResearchItem}: every research that
     * has a parent (and is neither lost, virtual nor auto-unlocked) becomes a hidden
     * parent, so the entry only shows once the tree is essentially finished. The
     * original blacklist (MINILITH) and its {@code KAMI} suffix rule are kept.
     *
     * <p>Must run in postInit: Thaumcraft registers its own research in its own
     * postInit, and Thaumcraft loads first.</p>
     */
    private static void kamiRoot(String key, int col, int row, ItemStack icon,
                                 AspectList aspects, ResearchPage... pages) {
        List<String> hidden = new ArrayList<>();
        for (String category : ResearchCategories.researchCategories.keySet()) {
            ResearchCategoryList list = ResearchCategories.researchCategories.get(category);
            if (list == null) {
                continue;
            }
            for (ResearchItem research : list.research.values()) {
                if (research == null || research.key == null || research.key.equals(key)) {
                    continue;
                }
                if (research.isLost() || research.isVirtual() || research.isAutoUnlock()) {
                    continue;
                }
                if (research.parents == null && research.parentsHidden == null) {
                    continue;
                }
                if (research.key.startsWith("MINILITH") || research.key.endsWith("KAMI")) {
                    continue;
                }
                hidden.add(research.key);
            }
        }
        ResearchItem item = new ResearchItem(key, CATEGORY, aspects, col, row, 5, icon);
        item.setPages(pages);
        item.setParentsHidden(hidden.toArray(new String[0]));
        item.setRound().registerResearchItem();
    }

    private static void root(String key, int col, int row, ItemStack icon, AspectList aspects,
                             ResearchPage... pages) {
        new ResearchItem(key, CATEGORY, aspects, col, row, 1, icon)
                .setPages(pages).setRound().registerResearchItem();
    }

    private static void child(String key, int col, int row, int complexity, ItemStack icon,
                              AspectList aspects, String parent, ResearchPage... pages) {
        new ResearchItem(key, CATEGORY, aspects, col, row, complexity, icon)
                .setPages(pages).setParents(parent).setConcealed().setRound().registerResearchItem();
    }

    private static void secondary(String key, int col, int row, ItemStack icon, AspectList aspects,
                                  String parent, ResearchPage... pages) {
        new ResearchItem(key, CATEGORY, aspects, col, row, 1, icon)
                .setPages(pages).setParents(parent).setSecondary().setConcealed()
                .setRound().registerResearchItem();
    }

    private static void enchant(String key, net.minecraft.enchantment.Enchantment enchantment,
                                int col, int row) {
        new ResearchItem(key, CATEGORY,
                new AspectList().add(Aspect.MAGIC, 2).add(Aspect.MIND, 1),
                col, row, 2, new ItemStack(Items.ENCHANTED_BOOK))
                .setPages(textPage(key)).setParents("ENCHANTMENT").setSecondary().setConcealed()
                .setRound().registerResearchItem();
    }

    private static ResearchPage textPage(String key) {
        return new ResearchPage(PREFIX + key + ".1");
    }

    private static ResearchPage arcane(String recipe) {
        Object value = ModRecipes.RECIPES.get(recipe);
        return value instanceof IArcaneRecipe ? new ResearchPage((IArcaneRecipe) value)
                : genericPage();
    }

    private static ResearchPage infusion(String recipe) {
        Object value = ModRecipes.RECIPES.get(recipe);
        return value instanceof InfusionRecipe ? new ResearchPage((InfusionRecipe) value)
                : genericPage();
    }

    private static ResearchPage crucible(String recipe) {
        Object value = ModRecipes.RECIPES.get(recipe);
        return value instanceof CrucibleRecipe ? new ResearchPage((CrucibleRecipe) value)
                : genericPage();
    }

    /** Infusion page for whichever soul-aspect grade registered first. */
    private static ResearchPage soulPage(String prefix) {
        String key = ModRecipes.soulRecipeKey(prefix);
        return key == null ? genericPage() : infusion(key);
    }

    /** Page used when a recipe could not be registered; never points at a missing key. */
    private static ResearchPage genericPage() {
        return new ResearchPage(PREFIX + "GENERIC.1");
    }
}
