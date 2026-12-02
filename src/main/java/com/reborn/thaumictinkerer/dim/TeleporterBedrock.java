package com.reborn.thaumictinkerer.dim;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

/** Places travellers at the exact coordinates the portal asked for; no portal search, no obsidian. */
public class TeleporterBedrock extends Teleporter {

    public TeleporterBedrock(WorldServer world) {
        super(world);
    }

    @Override
    public void placeInPortal(Entity entity, float rotationYaw) {
        // Coordinates were already set by changeDimension; keep them.
        entity.motionX = 0.0D;
        entity.motionY = 0.0D;
        entity.motionZ = 0.0D;
        entity.fallDistance = 0.0F;
    }

    @Override
    public boolean placeInExistingPortal(Entity entity, float rotationYaw) {
        return true;
    }

    @Override
    public boolean makePortal(Entity entity) {
        return true;
    }

    /** Finds the first free spot above the bedrock shell at the given column. */
    public BlockPos findSurface(BlockPos origin) {
        BlockPos pos = new BlockPos(origin.getX(), 255, origin.getZ());
        while (pos.getY() > 1 && !world.isAirBlock(pos)) {
            pos = pos.down();
        }
        return pos.up();
    }
}
