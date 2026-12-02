package com.reborn.thaumictinkerer.dim;

import com.reborn.thaumictinkerer.Config;
import net.minecraft.world.DimensionType;
import net.minecraftforge.common.DimensionManager;

/** Registers the Bedrock world provider. */
public final class ModDimensions {

    public static DimensionType BEDROCK;

    private ModDimensions() {
    }

    public static void register() {
        if (!Config.enableBedrockDimension) {
            return;
        }
        int id = Config.bedrockDimensionId;
        while (id == 0 || id == -1 || id == 1 || DimensionManager.isDimensionRegistered(id)) {
            id++;
        }
        Config.bedrockDimensionId = id;

        BEDROCK = DimensionType.register("BEDROCK", "_bedrock", id, WorldProviderBedrock.class, false);
        DimensionManager.registerDimension(id, BEDROCK);
    }

    public static int id() {
        return Config.bedrockDimensionId;
    }
}
