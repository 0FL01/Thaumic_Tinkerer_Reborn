package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.items.ItemResource;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Dimensional shard drops: an enderman killed by a player in the End, or a zombie
 * pigman killed by a player in the Nether, drops its shard 0.65% of the time.
 *
 * <p>The mob list and dimensions follow the 1.7.10 handler; only the chance is set
 * to the 0.65% figure.</p>
 */
public class DimensionalShardHandler {

    /** 0.65% per player kill, for both shards. */
    private static final float ENDER_CHANCE = 0.0065F;
    private static final float NETHER_CHANCE = 0.0065F;

    @SubscribeEvent
    public void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityPlayer)) {
            return;
        }
        World world = event.getEntityLiving().world;
        if (world.isRemote) {
            return;
        }

        int drop = -1;
        if (event.getEntityLiving() instanceof EntityEnderman
                && world.provider.getDimension() == 1
                && world.rand.nextFloat() < ENDER_CHANCE) {
            drop = ItemResource.ENDER_SHARD;
        } else if (event.getEntityLiving() instanceof EntityPigZombie
                && world.provider.getDimension() == -1
                && world.rand.nextFloat() < NETHER_CHANCE) {
            drop = ItemResource.NETHER_SHARD;
        }
        if (drop < 0) {
            return;
        }

        event.getDrops().add(new EntityItem(world,
                event.getEntityLiving().posX, event.getEntityLiving().posY,
                event.getEntityLiving().posZ, ItemResource.stack(drop, 1)));
    }
}
