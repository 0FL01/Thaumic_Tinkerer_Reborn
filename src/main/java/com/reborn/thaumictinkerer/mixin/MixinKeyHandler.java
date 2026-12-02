package com.reborn.thaumictinkerer.mixin;

import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import thaumcraft.client.lib.KeyHandler;

/**
 * FOREVA refuses to open the focus radial for sceptres. The Forbidden Magic
 * cosmic neutronium wand ("镶嵌奥利哈康杖端宇宙中子法杖") is the sceptre form,
 * and the user expects it to carry a focus like any other wand, so the client
 * gate is removed here.
 */
@Mixin(KeyHandler.class)
public class MixinKeyHandler {

    @Redirect(method = "handleFocusKey",
            at = @At(value = "INVOKE",
                    target = "Lthaumcraft/common/items/wands/ItemWandCasting;isSceptre(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean ttr$sceptresCarryFoci(ItemStack stack) {
        return false;
    }
}
