package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemConnector;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Sneak-LEFT-click binding for the vector transvector dislocator (矢量转位仪):
 * with a dislocator bound in the binder, sneaking and left-clicking a block
 * assigns it as the SECOND swap position. Right-click assignments are handled
 * by {@link ItemConnector#onItemUse}.
 */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ConnectorEventHandler {

    private ConnectorEventHandler() {
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (!player.isSneaking()) {
            return;
        }
        ItemStack held = player.getHeldItem(EnumHand.MAIN_HAND);
        if (held.isEmpty() || !(held.getItem() instanceof ItemConnector)) {
            held = player.getHeldItem(EnumHand.OFF_HAND);
            if (held.isEmpty() || !(held.getItem() instanceof ItemConnector)) {
                return;
            }
        }
        if (ItemConnector.bindSecond(player, event.getWorld(), held, event.getPos())) {
            event.setCanceled(true);
        }
    }
}
