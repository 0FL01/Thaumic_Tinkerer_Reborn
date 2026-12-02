package com.reborn.thaumictinkerer.registry;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockBedrockPortal;
import com.reborn.thaumictinkerer.blocks.BlockDarkQuartz;
import com.reborn.thaumictinkerer.blocks.BlockDarkQuartzSlab;
import com.reborn.thaumictinkerer.blocks.BlockDarkQuartzStairs;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.blocks.BlockGas;
import com.reborn.thaumictinkerer.blocks.BlockGuard;
import com.reborn.thaumictinkerer.blocks.BlockInfusedCrop;
import com.reborn.thaumictinkerer.blocks.BlockInfusedFire;
import com.reborn.thaumictinkerer.blocks.BlockInfusedSoil;
import com.reborn.thaumictinkerer.blocks.BlockNitorGlow;
import com.reborn.thaumictinkerer.blocks.BlockTransvectorInterface;
import com.reborn.thaumictinkerer.tiles.TileBedrockPortal;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import com.reborn.thaumictinkerer.tiles.TileInfusedCrop;
import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import com.reborn.thaumictinkerer.tiles.TileGuard;
import com.reborn.thaumictinkerer.tiles.TileRelay;
import com.reborn.thaumictinkerer.tiles.TileTablet;
import com.reborn.thaumictinkerer.tiles.TileInfusedSoil;
import com.reborn.thaumictinkerer.tiles.TileTransvectorInterface;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ModBlocks {

    /* Decorative blocks. */
    public static BlockDarkQuartz darkQuartzBlock;
    public static BlockDarkQuartz darkQuartzChiseled;
    public static BlockDarkQuartz darkQuartzPillar;
    public static BlockDarkQuartzStairs darkQuartzStairs;
    public static BlockDarkQuartzSlab darkQuartzSlab;
    public static BlockDarkQuartzSlab darkQuartzDoubleSlab;

    /* Gases. */
    public static Block gaseousLight;
    public static Block gaseousShadow;
    public static Block nitorGas;
    public static Block nitorGlow;

    /* Interface. */
    public static BlockTransvectorInterface transvectorInterface;

    /* Devices, one block per kind. */
    public static final Map<BlockDevice.Kind, BlockDevice> DEVICES =
            new EnumMap<>(BlockDevice.Kind.class);

    /* Imbued farming. */
    public static BlockInfusedSoil infusedSoil;
    public static BlockInfusedCrop infusedCropAer;
    public static BlockInfusedCrop infusedCropIgnis;
    public static BlockInfusedCrop infusedCropTerra;
    public static BlockInfusedCrop infusedCropAqua;

    /* Elemental fire. */
    public static BlockInfusedFire fireAer;
    public static BlockInfusedFire fireIgnis;
    public static BlockInfusedFire fireTerra;
    public static BlockInfusedFire fireAqua;
    public static BlockInfusedFire fireOrdo;
    public static BlockInfusedFire firePerditio;

    /* Dimension. */
    public static BlockBedrockPortal bedrockPortal;
    public static com.reborn.thaumictinkerer.blocks.BlockGuard guard;

    private static final List<Block> WITH_ITEM = new ArrayList<>();

    /** Blocks whose ItemBlock is registered but kept out of the creative tab. */
    private static final List<Block> VIRTUAL_ITEM = new ArrayList<>();

    private ModBlocks() {
    }

    @SubscribeEvent
    public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        IForgeRegistry<Block> reg = event.getRegistry();

        darkQuartzBlock = reg(reg, new BlockDarkQuartz("dark_quartz_block"), "dark_quartz_block", true);
        darkQuartzChiseled = reg(reg, new BlockDarkQuartz("dark_quartz_chiseled"),
                "dark_quartz_chiseled", true);
        darkQuartzPillar = reg(reg, new BlockDarkQuartz("dark_quartz_pillar"), "dark_quartz_pillar", true);
        darkQuartzStairs = reg(reg, new BlockDarkQuartzStairs("dark_quartz_stairs",
                darkQuartzBlock.getDefaultState()), "dark_quartz_stairs", true);

        darkQuartzSlab = reg(reg, new BlockDarkQuartzSlab("dark_quartz_slab", false),
                "dark_quartz_slab", false);
        darkQuartzDoubleSlab = reg(reg, new BlockDarkQuartzSlab("dark_quartz_double_slab", true),
                "dark_quartz_double_slab", false);

        gaseousLight = reg(reg, new BlockGas("gaseous_light", true), "gaseous_light", false);
        gaseousShadow = reg(reg, new BlockGas("gaseous_shadow", false), "gaseous_shadow", false);
        nitorGas = reg(reg, new com.reborn.thaumictinkerer.blocks.BlockNitorGas(), "nitor_gas", false);
        nitorGlow = reg(reg, new BlockNitorGlow(), "nitor_glow", false);

        transvectorInterface = reg(reg, new BlockTransvectorInterface(), "transvector_interface", true);

        for (BlockDevice.Kind kind : BlockDevice.Kind.values()) {
            // The forcefield keeps a virtual item so /give can hand it out,
            // but that item never appears in the creative tab.
            BlockDevice device = reg(reg, new BlockDevice(kind), kind.id, true);
            if (kind == BlockDevice.Kind.FORCEFIELD) {
                VIRTUAL_ITEM.add(device);
            }
            DEVICES.put(kind, device);
        }

        infusedSoil = reg(reg, new BlockInfusedSoil(), "infused_soil", true);
        infusedCropAer = reg(reg, new BlockInfusedCrop("infused_crop_aer", 0), "infused_crop_aer", false);
        infusedCropIgnis = reg(reg, new BlockInfusedCrop("infused_crop_ignis", 1), "infused_crop_ignis", false);
        infusedCropTerra = reg(reg, new BlockInfusedCrop("infused_crop_terra", 2), "infused_crop_terra", false);
        infusedCropAqua = reg(reg, new BlockInfusedCrop("infused_crop_aqua", 3), "infused_crop_aqua", false);

        fireAer = reg(reg, BlockInfusedFire.air("fire_aer"), "fire_aer", true);
        fireIgnis = reg(reg, BlockInfusedFire.ignis("fire_ignis"), "fire_ignis", true);
        fireTerra = reg(reg, BlockInfusedFire.terra("fire_terra"), "fire_terra", true);
        fireAqua = reg(reg, BlockInfusedFire.aqua("fire_aqua"), "fire_aqua", true);
        fireOrdo = reg(reg, BlockInfusedFire.ordo("fire_ordo"), "fire_ordo", true);
        firePerditio = reg(reg, BlockInfusedFire.perditio("fire_perditio",
                fireAer, fireIgnis, fireTerra, fireAqua, fireOrdo), "fire_perditio", true);

        bedrockPortal = reg(reg, new BlockBedrockPortal(), "bedrock_portal", false);

        // The Dislocation focus film; no item, hidden from the creative tab.
        guard = reg(reg, new BlockGuard(), "guard", false);
        guard.setCreativeTab(null);

        GameRegistry.registerTileEntity(TileTransvectorInterface.class, id("transvector_interface"));
        GameRegistry.registerTileEntity(TileDevice.class, id("device"));
        GameRegistry.registerTileEntity(TileBedrockPortal.class, id("bedrock_portal"));
        GameRegistry.registerTileEntity(TileInfusedSoil.class, id("infused_soil"));
        GameRegistry.registerTileEntity(TileInfusedCrop.class, id("infused_crop"));
        GameRegistry.registerTileEntity(TileEnchanter.class, id("enchanter"));
        GameRegistry.registerTileEntity(TileTablet.class, id("animation_tablet"));
        GameRegistry.registerTileEntity(TileRelay.class, id("mobilizer_relay"));
        GameRegistry.registerTileEntity(TileGuard.class, id("guard"));
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(ThaumicTinkererReborn.MODID, name);
    }

    private static <T extends Block> T reg(IForgeRegistry<Block> reg, T block, String name,
                                          boolean withItem) {
        // Forge 1.12.2 throws if a name is already set, even to the same value,
        // so only fill it in when the subclass did not do it in its constructor.
        if (block.getRegistryName() == null) {
            block.setRegistryName(ThaumicTinkererReborn.MODID, name);
        }
        block.setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        block.setCreativeTab(ModItems.TAB);
        reg.register(block);
        if (withItem) {
            WITH_ITEM.add(block);
        }
        return block;
    }

    @SubscribeEvent
    public static void onRegisterItemBlocks(RegistryEvent.Register<Item> event) {
        // The slab item needs both halves, so it is created explicitly.
        ItemSlab slabItem = new ItemSlab(darkQuartzSlab, darkQuartzSlab, darkQuartzDoubleSlab);
        slabItem.setRegistryName(darkQuartzSlab.getRegistryName());
        slabItem.setCreativeTab(ModItems.TAB);
        ModCreativeTab.TAB_ORDER.add(slabItem);
        event.getRegistry().register(slabItem);

        for (Block block : WITH_ITEM) {
            ItemBlock item = new ItemBlock(block);
            item.setRegistryName(block.getRegistryName());
            boolean inTab = !VIRTUAL_ITEM.contains(block);
            item.setCreativeTab(inTab ? ModItems.TAB : null);
            if (inTab) {
                ModCreativeTab.TAB_ORDER.add(item);
            }
            event.getRegistry().register(item);
        }
    }

    public static Block block(BlockDevice.Kind kind) {
        return DEVICES.get(kind);
    }

    /** Item form of a registered block, or null when it has none. */
    public static Item itemOf(Block block) {
        return Item.getItemFromBlock(block);
    }
}
