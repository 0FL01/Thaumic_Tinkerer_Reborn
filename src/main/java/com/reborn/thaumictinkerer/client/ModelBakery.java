package com.reborn.thaumictinkerer.client;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemMobAspect;
import com.reborn.thaumictinkerer.items.tools.IModeTool;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Explicit item model binding: 1.12.2 does not infer models from registry names. */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID, value = Side.CLIENT)
public final class ModelBakery {

    /** Items whose metadata selects a different model file. */
    private static final Map<String, Integer> SUBTYPES = new HashMap<>();

    /** Items whose model file is not named after the registry name. */
    private static final Map<String, String> MODEL_ALIAS = new HashMap<>();

    /**
     * Awakened tools pick their icon from the mode stored in NBT, so they cannot
     * use the fixed "registry_name#inventory" binding: each one owns three models
     * (registry_name_0..2) that differ only in the colour of the gem.
     */
    private static final Set<String> MODE_MODELS = new HashSet<>(Arrays.asList(
            "awakened_ichor_pick", "awakened_ichor_axe",
            "awakened_ichor_shovel", "awakened_ichor_sword"));

    static {
        SUBTYPES.put("resource", 8);
        SUBTYPES.put("mob_aspect", 3);
        SUBTYPES.put("infused_grain", 4);
        SUBTYPES.put("infused_seeds", 4);
        SUBTYPES.put("infused_potion", 4);
        // The dark quartz block already owns "dark_quartz#inventory".
        MODEL_ALIAS.put("dark_quartz", "dark_quartz_item");
    }

    private ModelBakery() {
    }

    @SubscribeEvent
    public static void onModelRegistry(ModelRegistryEvent event) {
        int bound = 0;
        for (Field field : ModItems.class.getDeclaredFields()) {
            if (!Item.class.isAssignableFrom(field.getType())) {
                continue;
            }
            Item item;
            try {
                field.setAccessible(true);
                item = (Item) field.get(null);
            } catch (IllegalAccessException ignored) {
                continue;
            }
            if (item == null || item.getRegistryName() == null) {
                continue;
            }
            String name = item.getRegistryName().getPath();
            if (MODE_MODELS.contains(name)) {
                bindModeModels(item, name);
                bound += IModeTool.MODE_COUNT;
                continue;
            }
            String model = MODEL_ALIAS.containsKey(name) ? MODEL_ALIAS.get(name) : name;
            Integer count = SUBTYPES.get(name);
            if (count == null) {
                bind(item, 0, model);
                bound++;
            } else {
                for (int meta = 0; meta < count; meta++) {
                    bind(item, meta, model + "_" + meta);
                    bound++;
                }
            }
        }
        int blocks = bindBlockItems();
        ThaumicTinkererReborn.LOG.info("[TTR] model binding: {} item metas + {} block items", bound, blocks);
    }

    /**
     * Block items get no inventory model from vanilla, and Forge's inference
     * does not cover them either -- without this they render as the purple and
     * black missing model. Bind every ItemBlock of this mod to its blockstate
     * "inventory" variant, which every blockstate of ours defines.
     */
    private static int bindBlockItems() {
        int bound = 0;
        for (Block block : Block.REGISTRY) {
            ResourceLocation name = block.getRegistryName();
            if (name == null || !ThaumicTinkererReborn.MODID.equals(name.getNamespace())) {
                continue;
            }
            Item item = Item.getItemFromBlock(block);
            if (item == null || item.getRegistryName() == null) {
                continue;
            }
            ModelLoader.setCustomModelResourceLocation(item, 0,
                    new ModelResourceLocation(name, "inventory"));
            bound++;
        }
        return bound;
    }

    private static void bind(Item item, int meta, String model) {
        ModelLoader.setCustomModelResourceLocation(item, meta,
                new ModelResourceLocation(ThaumicTinkererReborn.MODID + ":" + model, "inventory"));
    }

    /**
     * Binds an awakened tool to its three per-mode models. The mode lives in NBT,
     * so a mesh definition is the only binding that can switch the icon live.
     */
    private static void bindModeModels(Item item, String name) {
        for (int mode = 0; mode < IModeTool.MODE_COUNT; mode++) {
            ModelLoader.registerItemVariants(item, modeModel(name, mode));
        }
        ModelLoader.setCustomMeshDefinition(item, stack -> {
            int mode = 0;
            if (stack.getItem() instanceof IModeTool) {
                mode = Math.floorMod(((IModeTool) stack.getItem()).modeOf(stack), IModeTool.MODE_COUNT);
            }
            return modeModel(stack.getItem().getRegistryName().getPath(), mode);
        });
    }

    private static ModelResourceLocation modeModel(String name, int mode) {
        return new ModelResourceLocation(
                new ResourceLocation(ThaumicTinkererReborn.MODID, name + "_" + mode), "inventory");
    }

    @SubscribeEvent
    public static void onItemColors(ColorHandlerEvent.Item event) {
        if (ModItems.mobAspect != null) {
            event.getItemColors().registerItemColorHandler(
                    (stack, tintIndex) -> ItemMobAspect.colorOf(stack), ModItems.mobAspect);
        }
        if (com.reborn.thaumictinkerer.registry.ModItems.spellCloth != null) {
            // Ported from 1.7.10 ItemSpellCloth.getColorFromItemStack: the hue is
            // fixed, the saturation fades in as the cloth is used up.
            event.getItemColors().registerItemColorHandler((stack, tintIndex) -> {
                int max = stack.getMaxDamage();
                int damage = Math.min(max, Math.max(0, stack.getItemDamage()));
                float saturation = max > 0 ? (float) (max - damage) / max * 0.5F : 0.5F;
                return java.awt.Color.HSBtoRGB(0.75F, saturation, 1.0F);
            }, com.reborn.thaumictinkerer.registry.ModItems.spellCloth);
        }
    }
}
