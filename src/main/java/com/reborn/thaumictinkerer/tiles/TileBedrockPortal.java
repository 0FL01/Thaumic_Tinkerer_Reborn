package com.reborn.thaumictinkerer.tiles;

import com.reborn.thaumictinkerer.Config;
import com.reborn.thaumictinkerer.dim.WorldProviderBedrock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.List;

/**
 * Teleports anything that walks into the bedrock portal, replicating the
 * 1.7.10 BlockBedrockPortal.onEntityCollidedWithBlock placement rules:
 *
 * <ul>
 * <li>Overworld -> bedrock world: the traveller lands in a pocket carved at
 *     the top of the bedrock world (y 251..253 air, y 254 portal) at the very
 *     same x/z, so the portal overhead always offers a way back.</li>
 * <li>Bedrock world -> overworld: lands on the surface at the corresponding
 *     coordinates (may well be inside a tree or a building; bring a tool).</li>
 * </ul>
 */
public class TileBedrockPortal extends TileEntity implements net.minecraft.util.ITickable {

    private static final AxisAlignedBB SCAN =
            new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);

    @Override
    public void update() {
        if (world == null || world.isRemote || !Config.enableBedrockDimension) {
            return;
        }
        List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, SCAN.offset(pos));
        for (Entity entity : entities) {
            if (entity.isRiding() || entity.isBeingRidden()) {
                entity.dismountRidingEntity();
            }
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (server == null) {
                continue;
            }
            boolean fromBedrock = world.provider instanceof WorldProviderBedrock;
            int destination = fromBedrock ? 0 : Config.bedrockDimensionId;
            WorldServer target = server.getWorld(destination);
            if (target == null) {
                continue;
            }

            int x = MathHelper.floor(entity.posX);
            int z = MathHelper.floor(entity.posZ);

            if (entity instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) entity;
                EntityPlayerMP arrived = (EntityPlayerMP) player
                        .changeDimension(destination, new com.reborn.thaumictinkerer.dim.TeleporterBedrock(target));
                if (arrived == null) {
                    continue;
                }
                placeArrived(arrived, target, x, z, fromBedrock);
            } else {
                entity.changeDimension(destination);
            }
        }
    }

    /** Original pocket/surface placement, applied after the dimension change. */
    private static void placeArrived(EntityPlayerMP player, WorldServer target,
                                     int x, int z, boolean fromBedrock) {
        if (fromBedrock) {
            // Overworld arrival: first solid surface at the same x/z.
            int y = target.getHeight(new BlockPos(x, 0, z)).getY();
            player.setPositionAndUpdate(x + 0.5D, y, z + 0.5D);
            target.playSound(null, x + 0.5D, y, z + 0.5D,
                    SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
            return;
        }
        // Bedrock arrival: carve the pocket and leave a portal overhead.
        for (int y = 251; y <= 253; y++) {
            if (target.getBlockState(new BlockPos(x, y, z)).getBlock() == Blocks.BEDROCK) {
                target.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), 2);
            }
        }
        if (target.getBlockState(new BlockPos(x, 254, z)).getBlock() == Blocks.BEDROCK) {
            target.setBlockState(new BlockPos(x, 254, z),
                    com.reborn.thaumictinkerer.registry.ModBlocks.bedrockPortal.getDefaultState(), 2);
        }
        player.setPositionAndUpdate(x + 0.5D, 252.0D, z + 0.5D);
        target.playSound(null, x + 0.5D, 252, z + 0.5D,
                SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }

    /** Safety net: keeps the portal registered even if the provider lookup happens early. */
    public BlockPos target() {
        return pos;
    }
}
