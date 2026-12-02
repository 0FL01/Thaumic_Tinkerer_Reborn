package com.reborn.thaumictinkerer;

import com.reborn.thaumictinkerer.dim.ModDimensions;
import com.reborn.thaumictinkerer.network.ModNetwork;
import com.reborn.thaumictinkerer.recipes.ModRecipes;
import com.reborn.thaumictinkerer.registry.ModWands;
import com.reborn.thaumictinkerer.research.ModResearch;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Thaumic Tinkerer Reborn.
 *
 * <p>This is a port of Vazkii's Thaumic Tinkerer 1.7.10 to Minecraft 1.12.2
 * running on the FOREVA Thaumcraft 4 API, not the official Thaumcraft 6 port.
 * Every piece of content therefore targets TC4's aspect/research/wand model.</p>
 *
 * <p>Original mod: Thaumic Tinkerer by Vazkii and contributors, licensed
 * CC BY-NC-SA 3.0. This port keeps the same licence. See LICENSE.</p>
 */
@Mod(
        modid = ThaumicTinkererReborn.MODID,
        name = ThaumicTinkererReborn.NAME,
        version = ThaumicTinkererReborn.VERSION,
        dependencies = "required-after:thaumcraft;after:baubles",
        acceptedMinecraftVersions = "[1.12.2]"
)
public class ThaumicTinkererReborn {

    public static final String MODID = "thaumictinkererreborn";
    public static final String NAME = "Thaumic Tinkerer Reborn";
    public static final String VERSION = "1.0.0";

    @net.minecraftforge.fml.common.SidedProxy(
            clientSide = "com.reborn.thaumictinkerer.proxy.ClientProxy",
            serverSide = "com.reborn.thaumictinkerer.proxy.CommonProxy")
    public static com.reborn.thaumictinkerer.proxy.CommonProxy proxy;

    public static final Logger LOG = LogManager.getLogger(NAME);

    @Mod.Instance(MODID)
    public static ThaumicTinkererReborn instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Config.load(event.getSuggestedConfigurationFile());
        ModNetwork.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.ArmorEventHandler());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.BaubleEventHandler());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.SoulHeartHandler());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.BloodSwordHandler());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.SwordPierceHandler());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                new com.reborn.thaumictinkerer.handler.DimensionalShardHandler());
        ModDimensions.register();
        proxy.preInit(event);
        LOG.info("[TTR] preInit complete (kami={}, bedrockDim={})",
                Config.enableKami, Config.bedrockDimensionId);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // Wand parts need the registered item stacks, which only exist after the
        // registry events; preInit runs before them.
        ModWands.init();
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE
                .registerGuiHandler(this, proxy);

        long items = Item.REGISTRY.getKeys().stream()
                .filter(key -> MODID.equals(key.getNamespace())).count();
        LOG.info("[TTR] init: {} items under {}", items, MODID);
        if (items == 0) {
            LOG.error("[TTR] no items registered; Thaumcraft must load first");
        }
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModResearch.registerCategory();
        ModRecipes.register();
        ModResearch.register();
        LOG.info("[TTR] postInit: recipes={}, research={}",
                thaumcraft.api.ThaumcraftApi.getCraftingRecipes().size(),
                thaumcraft.api.research.ResearchCategories.researchCategories.size());
    }
}
