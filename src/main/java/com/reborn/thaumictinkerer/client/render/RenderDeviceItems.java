package com.reborn.thaumictinkerer.client.render;

import com.reborn.thaumictinkerer.tiles.TileRelay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Inventory icon of the mobilizer relay draws the same 3D model the placed
 * block uses. The other TESR devices (magnet, mob magnet, repairer) use baked
 * JSON element models for their icons, like the official 1.12.2 build, so only
 * the relay needs this renderer.
 */
@SideOnly(Side.CLIENT)
public class RenderDeviceItems extends TileEntityItemStackRenderer {

    public static final RenderDeviceItems INSTANCE = new RenderDeviceItems();

    private final RenderTileRelay relayRenderer = new RenderTileRelay();
    private final TileRelay relay = new TileRelay();

    private RenderDeviceItems() {
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        ResourceLocation name = stack.getItem().getRegistryName();
        if (name == null) {
            return;
        }
        if ("mobilizer_relay".equals(name.getPath())) {
            relayRenderer.render(relay, 0, 0, 0, partialTicks, 0, 1.0F);
        }
    }
}
