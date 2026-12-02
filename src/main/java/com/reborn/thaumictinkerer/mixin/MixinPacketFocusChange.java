package com.reborn.thaumictinkerer.mixin;

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import thaumcraft.common.lib.network.misc.PacketFocusChangeToServer;

/**
 * Server-side twin of {@link MixinKeyHandler}: FOREVA's focus-change packet
 * rejects sceptres outright, which blocked the Forbidden Magic cosmic
 * neutronium wand from ever carrying a focus.
 */
@Mixin(PacketFocusChangeToServer.class)
public class MixinPacketFocusChange {

    @Redirect(method = "handleFocusChange",
            at = @At(value = "INVOKE",
                    target = "Lthaumcraft/common/items/wands/ItemWandCasting;isSceptre(Lnet/minecraft/item/ItemStack;)Z"))
    private static boolean ttr$sceptresCarryFoci(ItemStack stack) {
        return false;
    }
}
