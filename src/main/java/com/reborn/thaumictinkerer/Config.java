package com.reborn.thaumictinkerer;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/** Small config surface; defaults keep every piece of original content on. */
public final class Config {

    public static boolean enableKami = true;
    public static boolean enableFlight = true;
    public static boolean enableBloodSwordSoulHarvest = true;
    public static boolean enableBedrockDimension = true;
    public static int bedrockDimensionId = 19;
    public static int bedrockOreDensity = 1;
    public static boolean bedrockPortalOnBedrock = true;

    /** Ticks between two Tablet of Necromancy summoning attempts (20 = one second). */
    public static int altarInterval = 20;
    /** How many creatures one successful ritual brings in. */
    public static int altarSpawnCount = 3;
    /** Cap on the same creature type within the 5x5x5 cube around the altar. */
    public static int altarMobLimit = 5;
    /** Ticks the levitational locomotive waits between single-block moves. */
    public static int mobilizerInterval = 100;

    /**
     * Blocks the Boots of the Horizontal Shield may force-grow, as registry names.
     * Add your own (e.g. {@code minecraft:sapling}) to let the boots speed them up.
     */
    public static String[] growthWhitelist = {
            "minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots",
            "minecraft:pumpkin_stem", "minecraft:melon_stem", "minecraft:nether_wart",
            "minecraft:cocoa", "minecraft:sapling",
            "thaumictinkererreborn:infused_crop_aer", "thaumictinkererreborn:infused_crop_ignis",
            "thaumictinkererreborn:infused_crop_terra", "thaumictinkererreborn:infused_crop_aqua"
    };

    private static Configuration config;

    private Config() {
    }

    public static void load(File file) {
        config = new Configuration(file);
        config.load();

        enableKami = config.getBoolean("kami", Configuration.CATEGORY_GENERAL, true,
                "Enable the ichorium/KAMI tier (tools, armour, high-end foci).");
        enableFlight = config.getBoolean("flight", Configuration.CATEGORY_GENERAL, true,
                "Allow the Uprising focus to launch the caster.");
        enableBloodSwordSoulHarvest = config.getBoolean("bloodSwordSoulHarvest",
                Configuration.CATEGORY_GENERAL, true,
                "Cursed Spirit's Blade converts mob drops into soul aspects.");
        enableBedrockDimension = config.getBoolean("bedrockDimension",
                Configuration.CATEGORY_GENERAL, true,
                "Register the Bedrock dimension.");
        bedrockDimensionId = config.getInt("bedrockDimensionId", Configuration.CATEGORY_GENERAL, 19,
                -100, 100, "Dimension id for the Bedrock world.");
        bedrockOreDensity = config.getInt("bedrockOreDensity", Configuration.CATEGORY_GENERAL, 1,
                0, 16, "Vertical ore veins generated per chunk in the Bedrock world.");
        bedrockPortalOnBedrock = config.getBoolean("bedrockPortalOnBedrock",
                Configuration.CATEGORY_GENERAL, true,
                "Awakened Ichorium Pickaxe opens the Bedrock portal on bedrock below y=6.");

        altarInterval = config.getInt("altarInterval", Configuration.CATEGORY_GENERAL, 20, 20, 1200,
                "Ticks between two Tablet of Necromancy summoning attempts (20 = 1 second).");
        altarSpawnCount = config.getInt("altarSpawnCount", Configuration.CATEGORY_GENERAL, 3, 1, 16,
                "How many creatures one successful summoning brings in.");
        altarMobLimit = config.getInt("altarMobLimit", Configuration.CATEGORY_GENERAL, 5, 1, 64,
                "Maximum number of the same creature allowed in the 5x5x5 cube around the altar;"
                        + " a ritual will not spawn beyond this.");

        growthWhitelist = config.getStringList("growthWhitelist", Configuration.CATEGORY_GENERAL,
                growthWhitelist,
                "Blocks the Boots of the Horizontal Shield speeds up, as registry names."
                        + " Vanilla crops, saplings and this mod's infused crops are included"
                        + " by default; add any other seed or sapling block you want covered.");

        mobilizerInterval = config.getInt("mobilizerInterval", Configuration.CATEGORY_GENERAL, 100,
                20, 1200, "Ticks the levitational locomotive waits between single-block moves"
                        + " (100 = one block every five seconds, as in the original).");

        if (config.hasChanged()) {
            config.save();
        }
    }
}
