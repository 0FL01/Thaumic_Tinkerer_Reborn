package com.reborn.thaumictinkerer.mixin;

import com.reborn.thaumictinkerer.client.CreativeSearch;
import net.minecraft.client.util.ISearchTree;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Creative-inventory search: vanilla matches only the localized display name
 * through {@code ISearchTree.search}. Redirecting that single call lets
 * {@link CreativeSearch} additionally match English names and pinyin (full and
 * initials), while vanilla's empty-query and scrollbar handling stays intact.
 *
 * <p>Names are hardcoded SRG ({@code updateCreativeSearch = func_147053_i},
 * {@code search = func_194038_a}) because this build ships no refmap; class
 * names stay MCP at runtime. Client-only: registered under the config's
 * {@code client} array.</p>
 */
@Mixin(targets = "net.minecraft.client.gui.inventory.GuiContainerCreative")
public class MixinGuiContainerCreative {

    @Redirect(method = "func_147053_i", remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/client/util/ISearchTree;func_194038_a(Ljava/lang/String;)Ljava/util/List;"))
    private List<ItemStack> ttr$enhancedSearch(ISearchTree tree, String query) {
        return CreativeSearch.filter(query);
    }
}
