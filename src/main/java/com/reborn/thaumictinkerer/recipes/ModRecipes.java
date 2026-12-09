package com.reborn.thaumictinkerer.recipes;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.enchantment.ModEnchantments;
import com.reborn.thaumictinkerer.items.ItemMobAspect;
import com.reborn.thaumictinkerer.items.ItemResource;
import com.reborn.thaumictinkerer.soul.MobSoulTable;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.init.PotionTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;

import java.util.HashMap;
import java.util.Map;

/** Original TT recipes mapped onto FOREVA's TC4 recipe API. */
public final class ModRecipes {

    public static final Map<String, Object> RECIPES = new HashMap<>();

    private ModRecipes() {
    }

    public static void register() {
        com.reborn.thaumictinkerer.enchant.EnchantCosts.init();
        darkQuartz();
        disenchanting();
        interfaceAndConnector();
        foci();
        gases();
        oddities();
        souls();
        ichorium();
        gear();
        devices();
        potionsAndFire();
        enchantments();
        kamiExtras();
        baubles();
    }

    /** Spell cloth: one cloth + one enchanted item, output without the "ench" tag. */
    private static void disenchanting() {
        SpellClothRecipe recipe = new SpellClothRecipe();
        recipe.setRegistryName(loc("spell_cloth_disenchant"));
        net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES.register(recipe);
    }

    private static void darkQuartz() {
        GameRegistry.addShapedRecipe(loc("dark_quartz"), null,
                new ItemStack(ModItems.darkQuartz, 8),
                "QQQ", "QCQ", "QQQ", 'Q', Items.QUARTZ, 'C', Items.COAL);
        GameRegistry.addShapedRecipe(loc("dark_quartz_charcoal"), null,
                new ItemStack(ModItems.darkQuartz, 8),
                "QQQ", "QCQ", "QQQ", 'Q', Items.QUARTZ,
                'C', new ItemStack(Items.COAL, 1, 1));
        RECIPES.put("DarkQuartz", new ItemStack(ModItems.darkQuartz, 8));

        GameRegistry.addShapedRecipe(loc("dark_quartz_block"), null,
                new ItemStack(ModBlocks.darkQuartzBlock),
                "QQ", "QQ", 'Q', ModItems.darkQuartz);
        // Chiselled comes from two slabs stacked, exactly like vanilla quartz.
        GameRegistry.addShapedRecipe(loc("dark_quartz_chiseled"), null,
                new ItemStack(ModBlocks.darkQuartzChiseled),
                "Q", "Q", 'Q', ModBlocks.darkQuartzSlab);
        GameRegistry.addShapedRecipe(loc("dark_quartz_pillar"), null,
                new ItemStack(ModBlocks.darkQuartzPillar, 2),
                "Q", "Q", 'Q', ModBlocks.darkQuartzBlock);
        GameRegistry.addShapedRecipe(loc("dark_quartz_slab"), null,
                new ItemStack(ModBlocks.darkQuartzSlab, 6),
                "QQQ", 'Q', ModBlocks.darkQuartzBlock);
        GameRegistry.addShapedRecipe(loc("dark_quartz_stairs"), null,
                new ItemStack(ModBlocks.darkQuartzStairs, 4),
                "  Q", " QQ", "QQQ", 'Q', ModBlocks.darkQuartzBlock);
        // Mirrored layout: the original registers both orientations.
        GameRegistry.addShapedRecipe(loc("dark_quartz_stairs_mirror"), null,
                new ItemStack(ModBlocks.darkQuartzStairs, 4),
                "Q  ", "QQ ", "QQQ", 'Q', ModBlocks.darkQuartzBlock);
    }

    private static void interfaceAndConnector() {
        IArcaneRecipe connector = ThaumcraftApi.addArcaneCraftingRecipe("INTERFACE",
                new ItemStack(ModItems.connector),
                new AspectList().add(Aspect.ORDER, 2),
                " I ", " WI", "S  ",
                'I', Items.IRON_INGOT, 'W', Items.STICK,
                'S', new ItemStack(ConfigItems.itemShard, 1, 4));
        RECIPES.put("Connector", connector);

        IArcaneRecipe transvector = ThaumcraftApi.addArcaneCraftingRecipe("INTERFACE",
                new ItemStack(ModBlocks.transvectorInterface),
                new AspectList().add(Aspect.ORDER, 12).add(Aspect.ENTROPY, 16),
                "BRB", "LEL", "BRB",
                'B', new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 6),
                'R', Items.REDSTONE,
                'L', new ItemStack(Items.DYE, 1, 4),
                'E', Items.ENDER_PEARL);
        RECIPES.put("Interface", transvector);
    }

    private static void foci() {
        // 原作：火焰焦点 + 耀光石 + 挖掘焦点，形状 FNE。
        IArcaneRecipe smelt = ThaumcraftApi.addArcaneCraftingRecipe("FOCUS_SMELT",
                new ItemStack(ModItems.focusSmelt),
                new AspectList().add(Aspect.FIRE, 10).add(Aspect.ORDER, 5).add(Aspect.ENTROPY, 6),
                "FNE",
                'F', ConfigItems.focusFire, 'N', new ItemStack(ConfigItems.itemResource, 1, 1),
                'E', ConfigItems.focusExcavation);
        RECIPES.put("FocusSmelt", smelt);

        // 原作：不稳定度 4，愈x10 灵x10 命x15，百事通治疗焦点为基底，金胡萝卜+金粒x3。
        RECIPES.put("FocusHeal", infusion("FOCUS_HEAL", ModItems.focusHeal, 4,
                new AspectList().add(Aspect.HEAL, 10).add(Aspect.SOUL, 10).add(Aspect.LIFE, 15),
                new ItemStack(ConfigItems.focusPech),
                new ItemStack(Items.GOLDEN_CARROT), new ItemStack(Items.GOLD_NUGGET),
                new ItemStack(Items.GOLD_NUGGET), new ItemStack(Items.GOLD_NUGGET)));

        // 原作：魔镜 + 末影之眼 + 便携洞焦点，竖排 MEP。
        IArcaneRecipe enderChest = ThaumcraftApi.addArcaneCraftingRecipe("FOCUS_ENDER_CHEST",
                new ItemStack(ModItems.focusEnderChest),
                new AspectList().add(Aspect.ORDER, 10).add(Aspect.ENTROPY, 10),
                "M", "E", "P",
                'M', ConfigBlocks.blockMirror, 'E', Items.ENDER_EYE,
                'P', ConfigItems.focusPortableHole);
        RECIPES.put("FocusEnderChest", enderChest);

        RECIPES.put("FocusFlight", infusion("FOCUS_FLIGHT", ModItems.focusFlight, 3,
                new AspectList().add(Aspect.AIR, 15).add(Aspect.MOTION, 20).add(Aspect.TRAVEL, 10),
                new ItemStack(Items.ENDER_PEARL),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(Items.FEATHER), new ItemStack(Items.FEATHER), shard(0)));

        RECIPES.put("FocusTelekinesis", infusion("FOCUS_TELEKINESIS", ModItems.focusTelekinesis, 5,
                new AspectList().add(Aspect.MOTION, 10).add(Aspect.AIR, 20)
                        .add(Aspect.ENTROPY, 20).add(Aspect.MIND, 10),
                new ItemStack(Items.ENDER_PEARL),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT), shard(0)));

        RECIPES.put("FocusDislocation", infusion("FOCUS_DISLOCATION", ModItems.focusDislocation, 8,
                new AspectList().add(Aspect.ELDRITCH, 20).add(Aspect.DARKNESS, 10)
                        .add(Aspect.VOID, 25).add(Aspect.MAGIC, 20).add(Aspect.TAINT, 5),
                new ItemStack(Items.ENDER_PEARL),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(Items.QUARTZ), new ItemStack(Items.QUARTZ),
                new ItemStack(ConfigItems.itemResource, 1, 6),
                new ItemStack(ConfigItems.itemResource, 1, 6),
                new ItemStack(ConfigItems.itemResource, 1, 6),
                new ItemStack(Items.DIAMOND)));

        RECIPES.put("FocusDeflect", infusion("FOCUS_DEFLECT", ModItems.focusDeflect, 5,
                new AspectList().add(Aspect.AIR, 15).add(Aspect.ARMOR, 5).add(Aspect.ORDER, 20),
                new ItemStack(ModItems.focusFlight),
                new ItemStack(ConfigItems.itemResource, 1, 10),
                new ItemStack(ConfigItems.itemResource, 1, 10),
                new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 3), shard(4)));

        // 回响法杖焦点：原作注魔（不稳定度 10），仙域珍珠为基底，灵液x2+末影珍珠+钻石+魔镜+便携洞焦点。
        if (ModItems.focusRecall != null) {
            RECIPES.put("FocusRecall", infusion("KAMI", ModItems.focusRecall, 10,
                    new AspectList().add(Aspect.TRAVEL, 100).add(Aspect.ELDRITCH, 64)
                            .add(Aspect.MAGIC, 50),
                    new ItemStack(ModItems.skyPearl),
                    comps(ItemResource.stack(ItemResource.ICHOR, 1),
                            ItemResource.stack(ItemResource.ICHOR, 1),
                            new ItemStack(Items.ENDER_PEARL),
                            new ItemStack(Items.DIAMOND),
                            new ItemStack(ConfigBlocks.blockMirror),
                            new ItemStack(ConfigItems.focusPortableHole))));
        }

        // 暗影射线焦点：原作注魔（不稳定度 12），闪电焦点为基底。
        if (ModItems.focusShadowbeam != null) {
            RECIPES.put("FocusShadowbeam", infusion("KAMI", ModItems.focusShadowbeam, 12,
                    new AspectList().add(Aspect.DARKNESS, 65).add(Aspect.ELDRITCH, 32)
                            .add(Aspect.MAGIC, 50).add(Aspect.WEAPON, 32),
                    new ItemStack(ConfigItems.focusShock),
                    comps(ItemResource.stack(ItemResource.ICHOR, 1),
                            new ItemStack(Items.ARROW),
                            new ItemStack(Items.DIAMOND),
                            new ItemStack(ConfigItems.focusExcavation),
                            new ItemStack(ModItems.focusDeflect),
                            ItemResource.stack(ItemResource.ICHOR, 1))));
        }

        // 汲取经验焦点：原作注魔（不稳定度 12），末影珍珠为基底。
        if (ModItems.focusXPDrain != null && ModItems.xpTalisman != null) {
            RECIPES.put("FocusXPDrain", infusion("XP_TALISMAN", ModItems.focusXPDrain, 12,
                    new AspectList().add(Aspect.MIND, 65).add(Aspect.TAINT, 16)
                            .add(Aspect.MAGIC, 50).add(Aspect.AURA, 32),
                    new ItemStack(Items.ENDER_PEARL),
                    comps(ItemResource.stack(ItemResource.ICHOR, 1),
                            new ItemStack(Items.EXPERIENCE_BOTTLE),
                            new ItemStack(Items.DIAMOND),
                            new ItemStack(ModItems.xpTalisman),
                            new ItemStack(net.minecraft.init.Blocks.ENCHANTING_TABLE),
                            ItemResource.stack(ItemResource.ICHOR, 1))));
        }
    }

    private static void gases() {
        // 原作：坩埚催化剂为玻璃瓶（itemEssence meta0），光=光16 气10 动8，暗=暗16 气10 动8。
        RECIPES.put("GaseousLight", ThaumcraftApi.addCrucibleRecipe("GASEOUS_LIGHT",
                new ItemStack(ModItems.gaseousLightItem),
                new ItemStack(ConfigItems.itemEssence, 1, 0),
                new AspectList().add(Aspect.LIGHT, 16).add(Aspect.AIR, 10).add(Aspect.MOTION, 8)));
        RECIPES.put("GaseousShadow", ThaumcraftApi.addCrucibleRecipe("GASEOUS_SHADOW",
                new ItemStack(ModItems.gaseousShadowItem),
                new ItemStack(ConfigItems.itemEssence, 1, 0),
                new AspectList().add(Aspect.DARKNESS, 16).add(Aspect.AIR, 10).add(Aspect.MOTION, 8)));
        // Original arcane layout: dark quartz frame, one of each gas, quartz bottom.
        RECIPES.put("GasRemover", ThaumcraftApi.addArcaneCraftingRecipe("GAS_REMOVER",
                new ItemStack(ModItems.gasRemover),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.ORDER, 2),
                "DDD", "T G", "QQQ",
                'D', ModItems.darkQuartz,
                'T', new ItemStack(ModItems.gaseousShadowItem),
                'G', new ItemStack(ModItems.gaseousLightItem),
                'Q', Items.QUARTZ));
    }

    /**
     * Soul aspect grades: nine of a kind condense on a crafting table, and nine dense
     * aspects infuse into the infused grade (which the Tablet of Necromancy keeps).
     */
    private static void souls() {
        // 魔导透镜扫描要素：原作为每个灵魂件注册"对应要素 x8"（ItemMobAspect
        // registerObjectTag）。普通件显式注册；凝缩/灌注件原作未注册，由 TC4
        // 的配方推导自动继承（九合一 → x72）。
        for (Aspect aspect : MobSoulTable.allAspects()) {
            ThaumcraftApi.registerComplexObjectTag(
                    ItemMobAspect.fromAspect(aspect, ItemMobAspect.NORMAL),
                    new AspectList().add(aspect, 8));
            registerCondense(aspect, ItemMobAspect.NORMAL, ItemMobAspect.CONDENSED);
            registerCondense(aspect, ItemMobAspect.CONDENSED, ItemMobAspect.INFUSED);
        }

        // 灵魂模具：原作坩埚配方（末影珍珠为基底，兽x4 识x8 感x8）。
        if (ModItems.soulMould != null) {
            RECIPES.put("SoulMould", ThaumcraftApi.addCrucibleRecipe("SOUL_ASPECT",
                    new ItemStack(ModItems.soulMould),
                    new ItemStack(Items.ENDER_PEARL),
                    new AspectList().add(Aspect.BEAST, 4).add(Aspect.MIND, 8)
                            .add(Aspect.SENSES, 8)));
        }

        for (Aspect aspect : MobSoulTable.allAspects()) {
            ItemStack[] dense = new ItemStack[8];
            for (int i = 0; i < dense.length; i++) {
                dense[i] = ItemMobAspect.fromAspect(aspect, ItemMobAspect.CONDENSED);
            }
            // 原作注魔：要素为灵魂件自身对应要素 x10（非固定要素组）。
            RECIPES.put("InfusedSoul_" + aspect.getTag(),
                    infusion("SOUL_ASPECT", ItemMobAspect.fromAspect(aspect, ItemMobAspect.INFUSED), 4,
                            new AspectList().add(aspect, 10),
                            ItemMobAspect.fromAspect(aspect, ItemMobAspect.CONDENSED), dense));
        }
    }

    /**
     * Nine soul aspects of one kind and grade condense on the crafting table.
     * A static shaped recipe with an NBT-aware ingredient: plain ingredients
     * ignore NBT, which would mix every aspect together, and the shape makes
     * the recipe visible in the recipe book.
     */
    private static void registerCondense(Aspect aspect, int from, int to) {
        ItemStack sample = ItemMobAspect.fromAspect(aspect, from);
        java.util.function.Predicate<ItemStack> matches = stack ->
                !stack.isEmpty() && stack.getItem() == sample.getItem()
                        && stack.getMetadata() == sample.getMetadata()
                        && ItemStack.areItemStackTagsEqual(stack, sample);
        net.minecraft.item.crafting.Ingredient ingredient =
                new net.minecraft.item.crafting.Ingredient(sample) {
                    @Override
                    public boolean apply(net.minecraft.item.ItemStack stack) {
                        return matches.test(stack);
                    }
                };
        net.minecraft.util.NonNullList<net.minecraft.item.crafting.Ingredient> grid =
                net.minecraft.util.NonNullList.withSize(9, ingredient);
        net.minecraft.item.crafting.ShapedRecipes recipe = new net.minecraft.item.crafting.ShapedRecipes(
                "ttreborn", 3, 3, grid, ItemMobAspect.fromAspect(aspect, to));
        recipe.setRegistryName(loc("condense_" + from + "_" + aspect.getTag()));
        net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES.register(recipe);
    }

    /** One-off items whose original recipes were individual crucible/infusion entries. */
    private static void oddities() {
        // 超能闪耀之光: crucible with a nitor as catalyst.
        RECIPES.put("BrightNitor", ThaumcraftApi.addCrucibleRecipe("BRIGHT_NITOR",
                new ItemStack(ModItems.brightNitor),
                new ItemStack(ConfigItems.itemResource, 1, 1),
                new AspectList().add(Aspect.ENERGY, 25).add(Aspect.LIGHT, 25)
                        .add(Aspect.AIR, 10).add(Aspect.FIRE, 10)));

        // 魅惑之布: crucible with enchanted fabric as catalyst.
        RECIPES.put("SpellCloth", ThaumcraftApi.addCrucibleRecipe("SPELL_CLOTH",
                new ItemStack(ModItems.spellCloth),
                new ItemStack(ConfigItems.itemResource, 1, 7),
                new AspectList().add(Aspect.MAGIC, 10).add(Aspect.ENTROPY, 6)
                        .add(Aspect.EXCHANGE, 4)));

        // 息壤：注魔粘土球，第 4 材料为末影碎片（原作）。
        RECIPES.put("Protoclay", infusion("PROTOCLAY", new ItemStack(ModItems.protoclay), 4,
                new AspectList().add(Aspect.MINE, 16).add(Aspect.TOOL, 16),
                new ItemStack(Items.CLAY_BALL),
                new ItemStack(net.minecraft.init.Blocks.DIRT),
                new ItemStack(net.minecraft.init.Blocks.STONE),
                new ItemStack(net.minecraft.init.Blocks.LOG),
                ItemResource.stack(ItemResource.ENDER_SHARD, 1)));

        // 仙域珍珠：注魔末影珍珠，材料为灵液、末影碎片、青金石块、钻石（原作）。
        RECIPES.put("SkyPearl", infusion("SOUL_ASPECT", new ItemStack(ModItems.skyPearl, 2), 6,
                new AspectList().add(Aspect.TRAVEL, 32).add(Aspect.ELDRITCH, 32)
                        .add(Aspect.FLIGHT, 32).add(Aspect.AIR, 16),
                new ItemStack(Items.ENDER_PEARL),
                ItemResource.stack(ItemResource.ICHOR, 1),
                ItemResource.stack(ItemResource.ENDER_SHARD, 1),
                new ItemStack(net.minecraft.init.Blocks.LAPIS_BLOCK),
                new ItemStack(Items.DIAMOND)));
    }

    // ------------------------------------------------------------------ ichor

    private static void ichorium() {
        ItemStack ichor = ItemResource.stack(ItemResource.ICHOR, 1);
        ItemStack cloth = ItemResource.stack(ItemResource.ICHOR_CLOTH, 1);

        // 灵液：注魔一次出 8 个。催化剂是下界之星，材料为钻石、
        // 8 个末影碎片、末影之眼与 8 个下界碎片（原作配方，meta7=末影、meta6=下界）。
        RECIPES.put("Ichor", infusion("ICHOR", ItemResource.stack(ItemResource.ICHOR, 8), 7,
                new AspectList().add(Aspect.MAN, 32).add(Aspect.LIGHT, 32).add(Aspect.SOUL, 64),
                new ItemStack(Items.NETHER_STAR),
                new ItemStack(Items.DIAMOND),
                ItemResource.stack(ItemResource.ENDER_SHARD, 8),
                new ItemStack(Items.ENDER_EYE),
                ItemResource.stack(ItemResource.NETHER_SHARD, 8)));

        // 灵布：奥术合成，一次 3 块：3 附魔布 + 3 灵液 + 3 钻石。
        arcaneItem("ICHOR_CLOTH", ItemResource.stack(ItemResource.ICHOR_CLOTH, 3),
                new AspectList().add(Aspect.FIRE, 125).add(Aspect.EARTH, 125)
                        .add(Aspect.WATER, 125).add(Aspect.AIR, 125)
                        .add(Aspect.ORDER, 125).add(Aspect.ENTROPY, 125),
                "CCC", "III", "DDD",
                'C', new ItemStack(ConfigItems.itemResource, 1, 7),
                'I', ichor,
                'D', new ItemStack(Items.DIAMOND));

        // 灵宝：用灵液在奥术工作台上浸染神秘锭与钻石。
        arcaneItem("ICHORIUM", ItemResource.stack(ItemResource.ICHORIUM, 1),
                new AspectList().add(Aspect.FIRE, 100).add(Aspect.EARTH, 100)
                        .add(Aspect.WATER, 100).add(Aspect.AIR, 100)
                        .add(Aspect.ORDER, 100).add(Aspect.ENTROPY, 100),
                " T ", "IDI", " I ",
                'T', new ItemStack(ConfigItems.itemResource, 1, 2),
                'I', ichor,
                'D', new ItemStack(Items.DIAMOND));

        // 灵宝杖端：一次 2 个，两个神秘杖端夹着灵液。
        arcaneItem("ICHOR_CAP", ItemResource.stack(ItemResource.ICHOR_CAP, 2),
                new AspectList().add(Aspect.FIRE, 100).add(Aspect.EARTH, 100)
                        .add(Aspect.WATER, 100).add(Aspect.AIR, 100)
                        .add(Aspect.ORDER, 100).add(Aspect.ENTROPY, 100),
                "ICI", " M ", "ICI",
                'I', ichor,
                'C', new ItemStack(ConfigItems.itemWandCap, 1, 2),
                'M', ichor);

        // 灵宝包层银树杖柄：注魔银树杖柄，围上灵液、灵布与世界盐。
        RECIPES.put("ICHORCLOTH_ROD", infusion("ICHORCLOTH_ROD",
                ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1), 9,
                new AspectList().add(Aspect.MAGIC, 100).add(Aspect.LIGHT, 32).add(Aspect.TOOL, 32),
                new ItemStack(ConfigItems.itemWandRod, 1, 2),
                ichor, cloth,
                new ItemStack(ConfigItems.itemResource, 1, 14),
                new ItemStack(Items.GHAST_TEAR),
                new ItemStack(ConfigItems.itemResource, 1, 14), cloth));

        // 灵宝粒：一个灵宝压成 9 粒。粒不能反合回灵宝（原作如此）。
        GameRegistry.addShapelessRecipe(loc("ichorium_nugget"), null,
                ItemResource.stack(ItemResource.ICHOR_NUGGET, 9),
                net.minecraft.item.crafting.Ingredient.fromStacks(
                        ItemResource.stack(ItemResource.ICHORIUM, 1)));
    }

    private static void gear() {
        // 灵宝工具：原作为奥术合成（单要素 x75），灵宝 + 银树杖柄搭建。
        // 研究键必须是 ICHOR_TOOLS —— 原版四件工具共用这一页，写成品名会
        // 指向不存在的研究，配方永远解不了锁（书里没有页，工作台也做不出）。
        arcaneItem("IchorSword", "ICHOR_TOOLS", new ItemStack(ModItems.ichorSword),
                new AspectList().add(Aspect.AIR, 75),
                " I ", " I ", " R ",
                'I', ItemResource.stack(ItemResource.ICHORIUM, 1),
                'R', new ItemStack(ConfigItems.itemWandRod, 1, 2));
        arcaneItem("IchorPick", "ICHOR_TOOLS", new ItemStack(ModItems.ichorPick),
                new AspectList().add(Aspect.FIRE, 75),
                "III", " R ", " R ",
                'I', ItemResource.stack(ItemResource.ICHORIUM, 1),
                'R', new ItemStack(ConfigItems.itemWandRod, 1, 2));
        arcaneItem("IchorAxe", "ICHOR_TOOLS", new ItemStack(ModItems.ichorAxe),
                new AspectList().add(Aspect.WATER, 75),
                "II ", "IR ", " R ",
                'I', ItemResource.stack(ItemResource.ICHORIUM, 1),
                'R', new ItemStack(ConfigItems.itemWandRod, 1, 2));
        arcaneItem("IchorShovel", "ICHOR_TOOLS", new ItemStack(ModItems.ichorShovel),
                new AspectList().add(Aspect.EARTH, 75),
                " I ", " R ", " R ",
                'I', ItemResource.stack(ItemResource.ICHORIUM, 1),
                'R', new ItemStack(ConfigItems.itemWandRod, 1, 2));

        // Ichorcloth armour: the original three-cloth arcane recipes, one 75 vis
        // primal per piece. The research key is ICHORCLOTH_ARMOR, the page the
        // four recipes live on (the original also uses it for all four).
        arcaneItem("IchorclothHelm", "ICHORCLOTH_ARMOR", new ItemStack(ModItems.ichorHelm),
                new AspectList().add(Aspect.WATER, 75), "CCC", "C C",
                'C', ItemResource.stack(ItemResource.ICHOR_CLOTH, 1));
        arcaneItem("IchorclothChest", "ICHORCLOTH_ARMOR", new ItemStack(ModItems.ichorChest),
                new AspectList().add(Aspect.AIR, 75), "C C", "CCC", "CCC",
                'C', ItemResource.stack(ItemResource.ICHOR_CLOTH, 1));
        arcaneItem("IchorclothLegs", "ICHORCLOTH_ARMOR", new ItemStack(ModItems.ichorLegs),
                new AspectList().add(Aspect.FIRE, 75), "CCC", "C C", "C C",
                'C', ItemResource.stack(ItemResource.ICHOR_CLOTH, 1));
        arcaneItem("IchorclothBoots", "ICHORCLOTH_ARMOR", new ItemStack(ModItems.ichorBoots),
                new AspectList().add(Aspect.EARTH, 75), "C C", "C C",
                'C', ItemResource.stack(ItemResource.ICHOR_CLOTH, 1));

        // Revealing helmet: goggles fused with a thaumium helmet.
        arcaneItem("RevealingHelm", "REVEALING_HELM", new ItemStack(ModItems.revealingHelm),
                new AspectList().add(Aspect.EARTH, 5).add(Aspect.FIRE, 5)
                        .add(Aspect.WATER, 5).add(Aspect.AIR, 5)
                        .add(Aspect.ORDER, 5).add(Aspect.ENTROPY, 5),
                "GH", 'G', new ItemStack(ConfigItems.itemGoggles),
                'H', new ItemStack(ConfigItems.itemHelmThaumium));

        // 觉醒灵宝工具：原作注魔（不稳定度 15，逐工具专属要素表），
        // 12 项材料：灵宝、灵液、元素工具 x2、挖掘/冰霜焦点 x2、TNT/仙人掌、
        // 朱砂/铁/金晶簇、钻石、灵布。
        ItemStack ichorium = ItemResource.stack(ItemResource.ICHORIUM, 1);
        ItemStack cloth = ItemResource.stack(ItemResource.ICHOR_CLOTH, 1);
        ItemStack ichorBead = ItemResource.stack(ItemResource.ICHOR, 1);
        ItemStack clusterIron = new ItemStack(ConfigItems.itemNugget, 1, 16);
        ItemStack clusterCinnabar = new ItemStack(ConfigItems.itemNugget, 1, 21);
        ItemStack clusterGold = new ItemStack(ConfigItems.itemNugget, 1, 31);

        RECIPES.put("AwakenedIchorSword", infusion("KAMI", ModItems.awakenedSword, 15,
                new AspectList().add(Aspect.AIR, 50).add(Aspect.HUNGER, 64)
                        .add(Aspect.SOUL, 32).add(Aspect.WEAPON, 32).add(Aspect.ENERGY, 32)
                        .add(Aspect.ORDER, 16).add(Aspect.CRYSTAL, 16),
                new ItemStack(ModItems.ichorSword),
                comps(ichorium, ichorBead,
                        new ItemStack(ConfigItems.itemSwordElemental),
                        new ItemStack(ConfigItems.focusFrost),
                        new ItemStack(net.minecraft.init.Blocks.CACTUS),
                        clusterCinnabar, clusterIron, clusterGold,
                        new ItemStack(Items.DIAMOND),
                        new ItemStack(ConfigItems.focusFrost),
                        new ItemStack(ConfigItems.itemSwordElemental),
                        cloth)));
        RECIPES.put("AwakenedIchorPick", infusion("KAMI", ModItems.awakenedPick, 15,
                new AspectList().add(Aspect.FIRE, 50).add(Aspect.MINE, 64)
                        .add(Aspect.METAL, 32).add(Aspect.EARTH, 32).add(Aspect.HARVEST, 32)
                        .add(Aspect.GREED, 16).add(Aspect.SENSES, 16),
                new ItemStack(ModItems.ichorPick),
                comps(ichorium, ichorBead,
                        new ItemStack(ConfigItems.itemPickElemental),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(net.minecraft.init.Blocks.TNT),
                        clusterCinnabar, clusterIron, clusterGold,
                        new ItemStack(Items.DIAMOND),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(ConfigItems.itemPickElemental),
                        cloth)));
        RECIPES.put("AwakenedIchorAxe", infusion("KAMI", ModItems.awakenedAxe, 15,
                new AspectList().add(Aspect.WATER, 50).add(Aspect.MINE, 64)
                        .add(Aspect.TOOL, 32).add(Aspect.TREE, 32).add(Aspect.HARVEST, 32)
                        .add(Aspect.CROP, 16).add(Aspect.SENSES, 16),
                new ItemStack(ModItems.ichorAxe),
                comps(ichorium, ichorBead,
                        new ItemStack(ConfigItems.itemAxeElemental),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(net.minecraft.init.Blocks.TNT),
                        clusterCinnabar, clusterIron, clusterGold,
                        new ItemStack(Items.DIAMOND),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(ConfigItems.itemAxeElemental),
                        cloth)));
        RECIPES.put("AwakenedIchorShovel", infusion("KAMI", ModItems.awakenedShovel, 15,
                new AspectList().add(Aspect.EARTH, 50).add(Aspect.MINE, 64)
                        .add(Aspect.TOOL, 32).add(Aspect.EARTH, 32).add(Aspect.HARVEST, 32)
                        .add(Aspect.TRAP, 16).add(Aspect.SENSES, 16),
                new ItemStack(ModItems.ichorShovel),
                comps(ichorium, ichorBead,
                        new ItemStack(ConfigItems.itemShovelElemental),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(net.minecraft.init.Blocks.TNT),
                        clusterCinnabar, clusterIron, clusterGold,
                        new ItemStack(Items.DIAMOND),
                        new ItemStack(ConfigItems.focusExcavation),
                        new ItemStack(ConfigItems.itemShovelElemental),
                        cloth)));

        awakenedArmor();
    }

    /**
     * The four awakened pieces. Instability, aspect cost and catalyst list follow
     * the original {@code ItemGemHelm/Chest/Legs/Boots} infusion recipes.
     */
    private static void awakenedArmor() {
        ItemStack primal = new ItemStack(ConfigItems.focusPrimal);
        ItemStack book = new ItemStack(ConfigItems.itemThaumonomicon);
        ItemStack ichorA = ItemResource.stack(ItemResource.ICHOR, 1);
        ItemStack ichorB = ItemResource.stack(ItemResource.ICHOR, 1);

        RECIPES.put("AwakenedIchorclothHelm", infusion("ICHOR", ModItems.awakenedHelm, 13,
                new AspectList().add(Aspect.WATER, 50).add(Aspect.ARMOR, 32)
                        .add(Aspect.HUNGER, 32).add(Aspect.AURA, 32).add(Aspect.LIGHT, 64)
                        .add(Aspect.FLESH, 16).add(Aspect.MIND, 16),
                new ItemStack(ModItems.ichorHelm),
                comps(new ItemStack(Items.DIAMOND), ichorA, ichorB, primal, book,
                        new ItemStack(Items.GOLDEN_HELMET), potion(PotionTypes.WATER_BREATHING),
                        new ItemStack(ConfigItems.itemGoggles),
                        ModItems.cleansingTalisman == null ? ItemStack.EMPTY
                                : new ItemStack(ModItems.cleansingTalisman),
                        new ItemStack(Items.FISH), new ItemStack(Items.CAKE),
                        new ItemStack(Items.ENDER_EYE))));

        RECIPES.put("AwakenedIchorclothChest", infusion("ICHOR", ModItems.awakenedChest, 13,
                new AspectList().add(Aspect.AIR, 50).add(Aspect.ARMOR, 32)
                        .add(Aspect.FLIGHT, 32).add(Aspect.ORDER, 32).add(Aspect.LIGHT, 64)
                        .add(Aspect.ELDRITCH, 16).add(Aspect.SENSES, 16),
                new ItemStack(ModItems.ichorChest),
                comps(new ItemStack(Items.DIAMOND), ichorA, ichorB, primal, book,
                        new ItemStack(Items.GOLDEN_CHESTPLATE),
                        new ItemStack(ModItems.focusFlight),
                        new ItemStack(ConfigItems.itemHoverHarness),
                        new ItemStack(ModItems.focusDeflect),
                        new ItemStack(Items.FEATHER), new ItemStack(Items.FIREWORKS),
                        new ItemStack(Items.ARROW))));

        RECIPES.put("AwakenedIchorclothLegs", infusion("ICHOR", ModItems.awakenedLegs, 13,
                new AspectList().add(Aspect.FIRE, 50).add(Aspect.ARMOR, 32)
                        .add(Aspect.HEAL, 32).add(Aspect.ENERGY, 32).add(Aspect.LIGHT, 64)
                        .add(Aspect.GREED, 16).add(Aspect.ELDRITCH, 16),
                new ItemStack(ModItems.ichorLegs),
                comps(new ItemStack(Items.DIAMOND), ichorA, ichorB, primal, book,
                        new ItemStack(Items.GOLDEN_LEGGINGS),
                        potion(PotionTypes.FIRE_RESISTANCE),
                        new ItemStack(ModItems.focusSmelt),
                        new ItemStack(ModItems.brightNitor),
                        new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.FIRE_CHARGE),
                        new ItemStack(Items.BLAZE_ROD))));

        RECIPES.put("AwakenedIchorclothBoots", infusion("ICHOR", ModItems.awakenedBoots, 13,
                new AspectList().add(Aspect.EARTH, 50).add(Aspect.ARMOR, 32)
                        .add(Aspect.MINE, 32).add(Aspect.MOTION, 32).add(Aspect.LIGHT, 64)
                        .add(Aspect.PLANT, 16).add(Aspect.TRAVEL, 16),
                new ItemStack(ModItems.ichorBoots),
                comps(new ItemStack(Items.DIAMOND), ichorA, ichorB, book, primal,
                        new ItemStack(Items.GOLDEN_BOOTS),
                        new ItemStack(net.minecraft.item.Item.getItemFromBlock(
                                net.minecraft.init.Blocks.GRASS)),
                        new ItemStack(net.minecraft.item.Item.getItemFromBlock(
                                ConfigBlocks.blockWoodenDevice), 1, 5),
                        new ItemStack(net.minecraft.item.Item.getItemFromBlock(
                                ConfigBlocks.blockMetalDevice), 1, 8),
                        new ItemStack(Items.WHEAT_SEEDS),
                        new ItemStack(net.minecraft.init.Blocks.WOOL),
                        new ItemStack(Items.LEAD))));
    }

    /** Drops empty entries so optional (mod-gated) components never break a recipe. */
    private static ItemStack[] comps(ItemStack... stacks) {
        java.util.List<ItemStack> list = new java.util.ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack != null && !stack.isEmpty()) {
                list.add(stack);
            }
        }
        return list.toArray(new ItemStack[0]);
    }

    private static ItemStack potion(net.minecraft.potion.PotionType type) {
        return net.minecraft.potion.PotionUtils.addPotionToItemStack(
                new ItemStack(Items.POTIONITEM), type);
    }

    // --------------------------------------------------------------- devices

    private static void devices() {
        // 附魔器：原作为注魔配方（不稳定度 15，法50 能20 玄20 空20 识10），
        // 附魔台为基底，材料：黑曜石砖 x5、神秘锭 x2、魅惑之布 x1。
        RECIPES.put("Enchanter", infusion("ENCHANTER",
                new ItemStack(ModBlocks.block(BlockDevice.Kind.ENCHANTER)), 15,
                new AspectList().add(Aspect.MAGIC, 50).add(Aspect.ENERGY, 20)
                        .add(Aspect.ELDRITCH, 20).add(Aspect.VOID, 20).add(Aspect.MIND, 10),
                new ItemStack(net.minecraft.init.Blocks.ENCHANTING_TABLE),
                comps(new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                        new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                        new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                        new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                        new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                        new ItemStack(ConfigItems.itemResource, 1, 2),
                        new ItemStack(ConfigItems.itemResource, 1, 2),
                        new ItemStack(ConfigItems.itemResource, 1, 7))));

        // 动画桌：原作奥术（气25 序15 火10），金锭x2 铁锭x3 傀儡核心 meta100。
        arcane("AnimationTablet", "ANIMATION_TABLET", ModBlocks.block(BlockDevice.Kind.ANIMATION_TABLET),
                new AspectList().add(Aspect.AIR, 25).add(Aspect.ORDER, 15).add(Aspect.FIRE, 10),
                "GIG", "ICI",
                'G', Items.GOLD_INGOT, 'I', Items.IRON_INGOT,
                'C', new ItemStack(ConfigItems.itemGolemCore, 1, 100));

        // 修复仪：原作注魔（不稳定度 8，工15 匠20 序10 法15），神秘块为基底，
        // 材料：铁锭/金锭/钻石/圆石/木板/皮革/魅惑之布/神秘锭 各 x1。
        RECIPES.put("Repairer", infusion("REPAIRER",
                new ItemStack(ModBlocks.block(BlockDevice.Kind.REPAIRER)), 8,
                new AspectList().add(Aspect.TOOL, 15).add(Aspect.CRAFT, 20)
                        .add(Aspect.ORDER, 10).add(Aspect.MAGIC, 15),
                new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 4),
                comps(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT),
                        new ItemStack(Items.DIAMOND),
                        new ItemStack(net.minecraft.init.Blocks.COBBLESTONE),
                        new ItemStack(net.minecraft.init.Blocks.PLANKS),
                        new ItemStack(Items.LEATHER),
                        new ItemStack(ConfigItems.itemResource, 1, 7),
                        new ItemStack(ConfigItems.itemResource, 1, 2))));

        // 磁体：原作奥术（气20 序5 地15 熵5），铁锭x2 气碎片 地碎片x2 魔木原木x2 念力焦点。
        arcane("Magnet", "MAGNET", ModBlocks.block(BlockDevice.Kind.MAGNET),
                new AspectList().add(Aspect.AIR, 20).add(Aspect.ORDER, 5)
                        .add(Aspect.EARTH, 15).add(Aspect.ENTROPY, 5),
                " I ", "SIs", "WFW",
                'I', Items.IRON_INGOT,
                'S', shard(0), 's', shard(3),
                'W', new ItemStack(ConfigBlocks.blockMagicalLog),
                'F', new ItemStack(ModItems.focusTelekinesis));

        // 生物磁体：原作奥术（同磁体要素），金锭替代铁锭。
        arcane("MobMagnet", "MOB_MAGNET", ModBlocks.block(BlockDevice.Kind.MOB_MAGNET),
                new AspectList().add(Aspect.AIR, 20).add(Aspect.ORDER, 5)
                        .add(Aspect.EARTH, 15).add(Aspect.ENTROPY, 5),
                " G ", "SGs", "WFW",
                'G', Items.GOLD_INGOT,
                'S', shard(0), 's', shard(3),
                'W', new ItemStack(ConfigBlocks.blockMagicalLog),
                'F', new ItemStack(ModItems.focusTelekinesis));

        // 要素漏斗：原作奥术（序1 熵1），石头x2 神秘锭x1。
        arcane("Funnel", "FUNNEL", ModBlocks.block(BlockDevice.Kind.FUNNEL),
                new AspectList().add(Aspect.ORDER, 1).add(Aspect.ENTROPY, 1),
                "STS",
                'S', new ItemStack(net.minecraft.init.Blocks.STONE),
                'T', new ItemStack(ConfigItems.itemResource, 1, 2));

        // 矢量转位仪：原作奥术（地5 熵5），镜面玻璃+位域界面+红石比较器。
        arcane("Dislocator", "DISLOCATOR", ModBlocks.block(BlockDevice.Kind.DISLOCATOR),
                new AspectList().add(Aspect.EARTH, 5).add(Aspect.ENTROPY, 5),
                " M ", " I ", " C ",
                'M', new ItemStack(ConfigItems.itemResource, 1, 10),
                'I', new ItemStack(ModBlocks.transvectorInterface),
                'C', Items.REPEATER);

        // 灵魂召唤器（死灵祭坛）：原作召唤方块配方，奥术（序50 熵50），黑曜石砖x3 石头x3。
        arcane("Spawner", "SPAWNER", ModBlocks.block(BlockDevice.Kind.SPAWNER),
                new AspectList().add(Aspect.ORDER, 50).add(Aspect.ENTROPY, 50),
                "WWW", "SSS",
                'W', new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1),
                'S', new ItemStack(net.minecraft.init.Blocks.STONE));

        // 仙域之门：原作注魔（不稳定度 8，行64 玄50 飞50），铺路石为基底，
        // 材料：灵液、末影碎片、矢量转位仪、下界碎片、钻石、羽毛。
        RECIPES.put("WarpGate", infusion("WARP_GATE",
                new ItemStack(ModBlocks.block(BlockDevice.Kind.WARP_GATE)), 8,
                new AspectList().add(Aspect.TRAVEL, 64).add(Aspect.ELDRITCH, 50)
                        .add(Aspect.FLIGHT, 50),
                new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 2),
                comps(ItemResource.stack(ItemResource.ICHOR, 1),
                        ItemResource.stack(ItemResource.ENDER_SHARD, 1),
                        new ItemStack(ModBlocks.block(BlockDevice.Kind.DISLOCATOR)),
                        ItemResource.stack(ItemResource.NETHER_SHARD, 1),
                        new ItemStack(Items.DIAMOND), new ItemStack(Items.FEATHER))));

        // 悬浮平台：原作奥术（气2 熵4），产出 x2：魔木木板x1 银木木板x2。
        arcane("Platform", "KAMI", ModBlocks.block(BlockDevice.Kind.PLATFORM),
                new AspectList().add(Aspect.AIR, 2).add(Aspect.ENTROPY, 4),
                " S ", "G G",
                'S', new ItemStack(ConfigBlocks.blockWoodenDevice, 1, 7),
                'G', new ItemStack(ConfigBlocks.blockWoodenDevice, 1, 6));

        // 仙域平台（机车）：原作注魔（不稳定度 4，动15 序20 法15），升降台为基底，
        // 材料：铁锭x2 羽毛x1 黑曜石砖x1。
        RECIPES.put("Mobilizer", infusion("KAMI",
                new ItemStack(ModBlocks.block(BlockDevice.Kind.MOBILIZER)), 4,
                new AspectList().add(Aspect.MOTION, 15).add(Aspect.ORDER, 20).add(Aspect.MAGIC, 15),
                new ItemStack(ConfigBlocks.blockLifter),
                comps(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.FEATHER),
                        new ItemStack(Items.IRON_INGOT),
                        new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 1))));

        // 悬浮平台中继：原作奥术（气20 序5 地15），魔木原木x4 气碎片x2 地碎片x2 铁锭x1 玻璃x2。
        arcane("MobilizerRelay", "KAMI", ModBlocks.block(BlockDevice.Kind.MOBILIZER_RELAY),
                new AspectList().add(Aspect.AIR, 20).add(Aspect.ORDER, 5).add(Aspect.EARTH, 15),
                "WFW", "SIs", "WFW",
                'I', Items.IRON_INGOT,
                'S', shard(0), 's', shard(3),
                'W', new ItemStack(ConfigBlocks.blockMagicalLog),
                'F', net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.GLASS));
    }

    private static void arcane(String key, net.minecraft.block.Block block, AspectList aspects,
                               Object... recipe) {
        arcane(key, key, block, aspects, recipe);
    }

    /** Arcane block recipe whose research entry differs from its lookup key. */
    private static void arcane(String key, String research, net.minecraft.block.Block block,
                               AspectList aspects, Object... recipe) {
        if (block == null) {
            return;
        }
        RECIPES.put(key, ThaumcraftApi.addArcaneCraftingRecipe(research, new ItemStack(block),
                aspects, recipe));
    }

    private static void arcaneItem(String key, ItemStack result, AspectList aspects,
                                   Object... recipe) {
        arcaneItem(key, key, result, aspects, recipe);
    }

    /**
     * Arcane recipe whose research entry differs from the key used to look the
     * recipe up for a research page (the original {@code ThaumicTinkererArcaneRecipe}
     * takes both: a recipe name and the research that unlocks it).
     */
    private static void arcaneItem(String key, String research, ItemStack result,
                                   AspectList aspects, Object... recipe) {
        if (result.isEmpty()) {
            return;
        }
        RECIPES.put(key, ThaumcraftApi.addArcaneCraftingRecipe(research, result, aspects, recipe));
    }

    // ------------------------------------------------------- potions and fire

    private static void potionsAndFire() {
        // Grain in the crucible, one recipe per aspect (1.7.10: aura 5 + aspect 5).
        RECIPES.put("InfusedPotionAer", ThaumcraftApi.addCrucibleRecipe("POTION",
                new ItemStack(ModItems.infusedPotion, 1, 0),
                new ItemStack(ModItems.infusedGrain, 1, 0),
                new AspectList().add(Aspect.AURA, 5).add(Aspect.AIR, 5)));
        RECIPES.put("InfusedPotionIgnis", ThaumcraftApi.addCrucibleRecipe("POTION",
                new ItemStack(ModItems.infusedPotion, 1, 1),
                new ItemStack(ModItems.infusedGrain, 1, 1),
                new AspectList().add(Aspect.AURA, 5).add(Aspect.FIRE, 5)));
        RECIPES.put("InfusedPotionTerra", ThaumcraftApi.addCrucibleRecipe("POTION",
                new ItemStack(ModItems.infusedPotion, 1, 2),
                new ItemStack(ModItems.infusedGrain, 1, 2),
                new AspectList().add(Aspect.AURA, 5).add(Aspect.EARTH, 5)));
        RECIPES.put("InfusedPotionAqua", ThaumcraftApi.addCrucibleRecipe("POTION",
                new ItemStack(ModItems.infusedPotion, 1, 3),
                new ItemStack(ModItems.infusedGrain, 1, 3),
                new AspectList().add(Aspect.AURA, 5).add(Aspect.WATER, 5)));

        RECIPES.put("FireAer", ThaumcraftApi.addCrucibleRecipe("FIRE_AER",
                new ItemStack(ModBlocks.fireAer),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 5).add(Aspect.MAGIC, 5).add(Aspect.AIR, 5)));
        RECIPES.put("FireIgnis", ThaumcraftApi.addCrucibleRecipe("FIRE_IGNIS",
                new ItemStack(ModBlocks.fireIgnis),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 10).add(Aspect.AIR, 5)));
        RECIPES.put("FireTerra", ThaumcraftApi.addCrucibleRecipe("FIRE_TERRA",
                new ItemStack(ModBlocks.fireTerra),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 5).add(Aspect.MAGIC, 5).add(Aspect.EARTH, 5)));
        RECIPES.put("FireAqua", ThaumcraftApi.addCrucibleRecipe("FIRE_AQUA",
                new ItemStack(ModBlocks.fireAqua),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 5).add(Aspect.MAGIC, 5).add(Aspect.WATER, 5)));
        RECIPES.put("FireOrdo", ThaumcraftApi.addCrucibleRecipe("FIRE_ORDO",
                new ItemStack(ModBlocks.fireOrdo),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 5).add(Aspect.MAGIC, 5).add(Aspect.ORDER, 5)));
        RECIPES.put("FirePerditio", ThaumcraftApi.addCrucibleRecipe("FIRE_PERDITIO",
                new ItemStack(ModBlocks.firePerditio),
                new ItemStack(ModItems.brightNitor),
                new AspectList().add(Aspect.FIRE, 5).add(Aspect.MAGIC, 5).add(Aspect.ENTROPY, 5)));

        // 注入种子：原作为注魔（不稳定度 5，农x32 收x32），小麦种子为基底，对应碎片 x4。
        RECIPES.put("InfusedSeeds", infusion("INFUSED_SEEDS",
                new ItemStack(ModItems.infusedSeeds, 1, 0), 5,
                new AspectList().add(Aspect.CROP, 32).add(Aspect.HARVEST, 32),
                new ItemStack(Items.WHEAT_SEEDS), shard(0), shard(0), shard(0), shard(0)));
        RECIPES.put("InfusedSeedsIgnis", infusion("INFUSED_SEEDS",
                new ItemStack(ModItems.infusedSeeds, 1, 1), 5,
                new AspectList().add(Aspect.CROP, 32).add(Aspect.HARVEST, 32),
                new ItemStack(Items.WHEAT_SEEDS), shard(1), shard(1), shard(1), shard(1)));
        RECIPES.put("InfusedSeedsTerra", infusion("INFUSED_SEEDS",
                new ItemStack(ModItems.infusedSeeds, 1, 2), 5,
                new AspectList().add(Aspect.CROP, 32).add(Aspect.HARVEST, 32),
                new ItemStack(Items.WHEAT_SEEDS), shard(3), shard(3), shard(3), shard(3)));
        RECIPES.put("InfusedSeedsAqua", infusion("INFUSED_SEEDS",
                new ItemStack(ModItems.infusedSeeds, 1, 3), 5,
                new AspectList().add(Aspect.CROP, 32).add(Aspect.HARVEST, 32),
                new ItemStack(Items.WHEAT_SEEDS), shard(2), shard(2), shard(2), shard(2)));
        GameRegistry.addShapedRecipe(loc("infused_soil"), null,
                new ItemStack(ModBlocks.infusedSoil),
                "SE", "ES",
                'S', Items.WHEAT_SEEDS, 'E', new ItemStack(ConfigItems.itemShard, 1, 0));
    }


    // ------------------------------------------------------------- baubles

    /** The four baubles, with the 1.7.10 infusion catalysts and aspect costs. */
    private static void baubles() {
        ItemStack darkQuartz = new ItemStack(ModItems.darkQuartz);
        ItemStack ichor = ItemResource.stack(ItemResource.ICHOR, 1);

        // 汇魔护身符：原作要素（贪x20 换x10 兽x10 机x5），金锭为基底，
        // 材料：石英、黑石英、僵尸之脑、钻石。FOREVA 中僵尸之脑已废弃不可获得，
        // 以金锭替代（保留催化剂为金锭不变）。
        if (ModItems.xpTalisman != null) {
            RECIPES.put("XPTalisman", infusion("XP_TALISMAN", new ItemStack(ModItems.xpTalisman), 6,
                    new AspectList().add(Aspect.GREED, 20).add(Aspect.EXCHANGE, 10)
                            .add(Aspect.BEAST, 10).add(Aspect.MECHANISM, 5),
                    new ItemStack(Items.GOLD_INGOT),
                    comps(new ItemStack(Items.QUARTZ), darkQuartz,
                            new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND))));
        }

        // 防身护身符：原作要素（愈x10 工x10 人x20 命x10），末影珍珠为基底，
        // 材料：黑石英x4 恶魂之泪 耀光石。
        if (ModItems.cleansingTalisman != null) {
            RECIPES.put("CleansingTalisman",
                    infusion("CLEANSING_TALISMAN", new ItemStack(ModItems.cleansingTalisman), 5,
                            new AspectList().add(Aspect.HEAL, 10).add(Aspect.TOOL, 10)
                                    .add(Aspect.MAN, 20).add(Aspect.LIFE, 10),
                            new ItemStack(Items.ENDER_PEARL),
                            comps(darkQuartz, darkQuartz, darkQuartz, darkQuartz,
                                    new ItemStack(Items.GHAST_TEAR),
                                    new ItemStack(ConfigItems.itemResource, 1, 1))));
        }

        // 猫神护身符：原作要素（暗x16 序x32 识x16），石英块为基底。
        if (ModItems.catAmulet != null) {
            RECIPES.put("CatAmulet", infusion("CAT_AMULET", new ItemStack(ModItems.catAmulet), 8,
                    new AspectList().add(Aspect.DARKNESS, 16).add(Aspect.ORDER, 32)
                            .add(Aspect.MIND, 16),
                    new ItemStack(net.minecraft.init.Blocks.QUARTZ_BLOCK),
                    comps(ichor, new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.GOLD_INGOT),
                            new ItemStack(Items.DYE, 1, 3),
                            new ItemStack(net.minecraft.init.Blocks.LEAVES, 1, 3),
                            new ItemStack(Items.FISH))));
        }

        // 黑洞指环：原作要素（空x65 暗 x32 法x50 玄x32），便携洞焦点为基底（原作如此），
        // 材料：灵液x2 末影箱 钻石 污染粘液 防腐罐。
        if (ModItems.blockTalisman != null) {
            RECIPES.put("BlockTalisman",
                    infusion("BLOCK_TALISMAN", new ItemStack(ModItems.blockTalisman), 9,
                            new AspectList().add(Aspect.VOID, 65).add(Aspect.DARKNESS, 32)
                                    .add(Aspect.MAGIC, 50).add(Aspect.ELDRITCH, 32),
                            new ItemStack(ConfigItems.focusPortableHole),
                            comps(ichor, new ItemStack(net.minecraft.init.Blocks.ENDER_CHEST),
                                    new ItemStack(Items.DIAMOND), ichor,
                                    new ItemStack(ConfigItems.itemResource, 1, 11),
                                    new ItemStack(ConfigBlocks.blockJar, 1, 3))));
        }

        // 血之剑（诅咒灵刃）：原作注魔（不稳定度 6），神秘剑为基底，
        // 材料：腐肉、生猪排、牛肉、骨头、钻石、恶魂之泪 各 x1。
        if (ModItems.bloodSword != null) {
            RECIPES.put("BloodSword", infusion("KAMI", new ItemStack(ModItems.bloodSword), 6,
                    new AspectList().add(Aspect.HUNGER, 20).add(Aspect.DARKNESS, 5)
                            .add(Aspect.SOUL, 10).add(Aspect.MAN, 6),
                    new ItemStack(ConfigItems.itemSwordThaumium),
                    comps(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.PORKCHOP),
                            new ItemStack(Items.BEEF), new ItemStack(Items.BONE),
                            new ItemStack(Items.DIAMOND), new ItemStack(Items.GHAST_TEAR))));
        }

        // 知识共享之书：原作工作台合成（墨水瓶、神秘典籍、纸张 x4）。
        if (ModItems.shareBook != null) {
            GameRegistry.addShapedRecipe(loc("share_book"), null,
                    new ItemStack(ModItems.shareBook),
                    " I ", "PTP", " P ",
                    'I', new ItemStack(ConfigItems.itemInkwell),
                    'T', new ItemStack(ConfigItems.itemThaumonomicon),
                    'P', Items.PAPER);
        }
    }

    // ------------------------------------------------------- kami leftovers

    private static void kamiExtras() {
        // 无底袋：原作注魔（不稳定度 9），收纳袋焦点为基底，材料：灵布x2 便携洞焦点 钻石 饥饿之箱 防腐罐。
        if (ModItems.ichorPouch != null) {
            RECIPES.put("IchorPouch", infusion("KAMI", new ItemStack(ModItems.ichorPouch), 9,
                    new AspectList().add(Aspect.VOID, 64).add(Aspect.MAN, 32)
                            .add(Aspect.CLOTH, 32).add(Aspect.ELDRITCH, 32).add(Aspect.AIR, 64),
                    new ItemStack(ConfigItems.itemFocusPouch),
                    comps(ItemResource.stack(ItemResource.ICHOR_CLOTH, 1),
                            new ItemStack(ConfigItems.focusPortableHole),
                            new ItemStack(Items.DIAMOND),
                            ItemResource.stack(ItemResource.ICHOR_CLOTH, 1),
                            new ItemStack(ConfigBlocks.blockChestHungry),
                            new ItemStack(ConfigBlocks.blockJar, 1, 3))));
        }

        // Placement Mirror (世界塑造者的观察镜): stores a block and paints a square of it.
        // The black hole ring is a Baubles item and may be absent, so it is only
        // used as the infusion catalyst when it actually registered.
        if (ModItems.blockTalisman != null) {
            RECIPES.put("PlacementMirror", infusion("ICHOR", new ItemStack(ModItems.placementMirror), 12,
                new AspectList().add(Aspect.CRAFT, 65).add(Aspect.CRYSTAL, 32)
                        .add(Aspect.MAGIC, 50).add(Aspect.MIND, 32),
                new ItemStack(ModItems.blockTalisman),
                ItemResource.stack(ItemResource.ICHORIUM, 1),
                new ItemStack(net.minecraft.init.Blocks.DROPPER),
                new ItemStack(Items.DIAMOND),
                new ItemStack(net.minecraft.init.Blocks.GLASS),
                new ItemStack(Items.BLAZE_POWDER),
                ItemResource.stack(ItemResource.ICHORIUM, 1)));
        }

        // Ichor wand (灵宝杖端灵布包层银树杖柄法杖): TC4 has no wand item of its own,
        // wands are assembled, so this recipe produces the assembled stack with the
        // rod, cap and a full vis buffer already written into its NBT.
        ItemStack wand = ConfigItems.itemWandCasting == null
                ? ItemStack.EMPTY : new ItemStack(ConfigItems.itemWandCasting);
        if (!wand.isEmpty()) {
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            tag.setString("rod", "ichorcloth");
            tag.setString("cap", "ichor");
            for (Aspect aspect : Aspect.getPrimalAspects()) {
                tag.setInteger(aspect.getTag(), 100000);
            }
            wand.setTagCompound(tag);
            RECIPES.put("IchorWand", ThaumcraftApi.addArcaneCraftingRecipe("ICHOR", wand,
                    new AspectList().add(Aspect.AIR, 50).add(Aspect.FIRE, 50)
                            .add(Aspect.EARTH, 50).add(Aspect.WATER, 50)
                            .add(Aspect.ORDER, 50).add(Aspect.ENTROPY, 50),
                    " C ", " R ", " C ",
                    'C', ItemResource.stack(ItemResource.ICHOR_CAP, 1),
                    'R', ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1)));

            // Celestial staff (灵宝手杖): the plain wand shape plus a fusing ichor
            // bead; a StaffRod makes the wand a real staff with double vis capacity.
            ItemStack staff = new ItemStack(ConfigItems.itemWandCasting);
            net.minecraft.nbt.NBTTagCompound staffTag = new net.minecraft.nbt.NBTTagCompound();
            staffTag.setString("rod", "ichorcloth_staff");
            staffTag.setString("cap", "ichor");
            for (Aspect aspect : Aspect.getPrimalAspects()) {
                staffTag.setInteger(aspect.getTag(), 2000);
            }
            staff.setTagCompound(staffTag);
            RECIPES.put("IchorStaff", ThaumcraftApi.addArcaneCraftingRecipe("ICHOR", staff,
                    new AspectList().add(Aspect.AIR, 50).add(Aspect.FIRE, 50)
                            .add(Aspect.EARTH, 50).add(Aspect.WATER, 50)
                            .add(Aspect.ORDER, 50).add(Aspect.ENTROPY, 50),
                    "C",
                    "R",
                    "I",
                    'C', ItemResource.stack(ItemResource.ICHOR_CAP, 1),
                    'R', ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1),
                    'I', ItemResource.stack(ItemResource.ICHOR, 1)));

            // Celestial sceptre (灵宝权杖): the FOREVA sceptre shape; its NBT flag
            // gives 150% vis capacity (it cannot carry a focus, like vanilla).
            ItemStack sceptre = new ItemStack(ConfigItems.itemWandCasting);
            net.minecraft.nbt.NBTTagCompound sceptreTag = new net.minecraft.nbt.NBTTagCompound();
            sceptreTag.setString("rod", "ichorcloth");
            sceptreTag.setString("cap", "ichor");
            sceptreTag.setBoolean("sceptre", true);
            for (Aspect aspect : Aspect.getPrimalAspects()) {
                sceptreTag.setInteger(aspect.getTag(), 1500);
            }
            sceptre.setTagCompound(sceptreTag);
            RECIPES.put("IchorSceptre", ThaumcraftApi.addArcaneCraftingRecipe("ICHOR", sceptre,
                    new AspectList().add(Aspect.AIR, 50).add(Aspect.FIRE, 50)
                            .add(Aspect.EARTH, 50).add(Aspect.WATER, 50)
                            .add(Aspect.ORDER, 50).add(Aspect.ENTROPY, 50),
                    " TF",
                    " RT",
                    "T  ",
                    'T', ItemResource.stack(ItemResource.ICHOR_CAP, 1),
                    'R', ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1),
                    'F', ItemResource.stack(ItemResource.ICHORIUM, 1)));
        }
    }

    // ---------------------------------------------------------- enchantments

    private static void enchantments() {
        infusionEnchant("ENCHANTMENT", ModEnchantments.autoSmelt, 2,
                new AspectList().add(Aspect.FIRE, 10).add(Aspect.CRAFT, 10),
                new ItemStack(Items.BLAZE_POWDER), shard(1));
        infusionEnchant("ENCHANTMENT", ModEnchantments.desintegrate, 2,
                new AspectList().add(Aspect.ENTROPY, 10).add(Aspect.TOOL, 10),
                new ItemStack(Items.GUNPOWDER), shard(5));
        infusionEnchant("ENCHANTMENT", ModEnchantments.shatter, 3,
                new AspectList().add(Aspect.ENTROPY, 15).add(Aspect.EARTH, 10),
                new ItemStack(Items.DIAMOND_PICKAXE), shard(3));
        infusionEnchant("ENCHANTMENT", ModEnchantments.tunnel, 3,
                new AspectList().add(Aspect.EARTH, 15).add(Aspect.MINE, 10),
                new ItemStack(Items.IRON_PICKAXE), shard(3));
        infusionEnchant("ENCHANTMENT", ModEnchantments.quickDraw, 2,
                new AspectList().add(Aspect.MOTION, 10).add(Aspect.AIR, 10),
                new ItemStack(Items.FEATHER), shard(0));
        infusionEnchant("ENCHANTMENT", ModEnchantments.slowFall, 2,
                new AspectList().add(Aspect.AIR, 10).add(Aspect.FLIGHT, 10),
                new ItemStack(Items.FEATHER), shard(0));
        infusionEnchant("ENCHANTMENT", ModEnchantments.shockwave, 3,
                new AspectList().add(Aspect.EARTH, 15).add(Aspect.ENERGY, 10),
                new ItemStack(Items.GUNPOWDER), shard(3));
        infusionEnchant("ENCHANTMENT", ModEnchantments.ascentBoost, 2,
                new AspectList().add(Aspect.AIR, 10).add(Aspect.MOTION, 10),
                new ItemStack(Items.RABBIT_FOOT), shard(0));
        infusionEnchant("ENCHANTMENT", ModEnchantments.pounce, 2,
                new AspectList().add(Aspect.BEAST, 10).add(Aspect.MOTION, 10),
                new ItemStack(Items.RABBIT_HIDE), shard(3));
        infusionEnchant("ENCHANTMENT", ModEnchantments.vampirism, 4,
                new AspectList().add(Aspect.LIFE, 20).add(Aspect.DEATH, 15)
                        .add(Aspect.DARKNESS, 10),
                new ItemStack(Items.GHAST_TEAR), shard(5));
        infusionEnchant("ENCHANTMENT", ModEnchantments.valiance, 3,
                new AspectList().add(Aspect.LIFE, 15).add(Aspect.ARMOR, 10),
                new ItemStack(Items.GOLDEN_APPLE), shard(4));
        infusionEnchant("ENCHANTMENT", ModEnchantments.dispersedStrikes, 4,
                new AspectList().add(Aspect.ENTROPY, 20).add(Aspect.MOTION, 15),
                new ItemStack(Items.IRON_SWORD), shard(5));
        infusionEnchant("ENCHANTMENT", ModEnchantments.focusedStrikes, 4,
                new AspectList().add(Aspect.ORDER, 20).add(Aspect.MIND, 15),
                new ItemStack(Items.IRON_SWORD), shard(4));
        infusionEnchant("ENCHANTMENT", ModEnchantments.finalStrike, 5,
                new AspectList().add(Aspect.DEATH, 25).add(Aspect.ENERGY, 20)
                        .add(Aspect.MAGIC, 10),
                new ItemStack(Items.NETHER_STAR), shard(5), shard(5));
    }

    private static void infusionEnchant(String research,
                                        net.minecraft.enchantment.Enchantment enchantment,
                                        int instability, AspectList aspects, ItemStack... components) {
        ThaumcraftApi.addInfusionEnchantmentRecipe(research, enchantment, instability, aspects, components);
    }

    private static InfusionRecipe infusion(String research, ItemStack result,
                                           int instability, AspectList aspects,
                                           ItemStack input, ItemStack... components) {
        if (result.isEmpty()) {
            return null;
        }
        return ThaumcraftApi.addInfusionCraftingRecipe(research, result,
                instability, aspects, input, components);
    }

    private static InfusionRecipe infusion(String research, net.minecraft.item.Item result,
                                           int instability, AspectList aspects,
                                           ItemStack input, ItemStack... components) {
        return ThaumcraftApi.addInfusionCraftingRecipe(research, new ItemStack(result),
                instability, aspects, input, components);
    }

    private static ItemStack shard(int meta) {
        return new ItemStack(ConfigItems.itemShard, 1, meta);
    }

    private static ResourceLocation loc(String name) {
        return new ResourceLocation(ThaumicTinkererReborn.MODID, name);
    }
}
