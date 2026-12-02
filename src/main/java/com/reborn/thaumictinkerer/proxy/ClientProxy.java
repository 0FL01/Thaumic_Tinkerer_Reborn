package com.reborn.thaumictinkerer.proxy;

import com.reborn.thaumictinkerer.client.ClientKeyHandler;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client half: registers the awakened-armour key binding. */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        for (net.minecraft.client.settings.KeyBinding binding : ClientKeyHandler.PIECE_KEYS) {
            ClientRegistry.registerKeyBinding(binding);
        }
        ClientRegistry.registerKeyBinding(ClientKeyHandler.TOGGLE_ALL);
        ClientRegistry.registerKeyBinding(ClientKeyHandler.TOOL_MODE);
        ClientRegistry.registerKeyBinding(ClientKeyHandler.XP_TALISMAN);
        MinecraftForge.EVENT_BUS.register(new ClientKeyHandler());
        MinecraftForge.EVENT_BUS.register(new com.reborn.thaumictinkerer.client.ClientSoulHearts());
        MinecraftForge.EVENT_BUS.register(com.reborn.thaumictinkerer.client.ClientAreaHighlight.class);
        MinecraftForge.EVENT_BUS.register(com.reborn.thaumictinkerer.client.ClientBeamRenderer.class);
        MinecraftForge.EVENT_BUS.register(com.reborn.thaumictinkerer.client.ClientGasFog.class);
        ClientRegistry.bindTileEntitySpecialRenderer(
                com.reborn.thaumictinkerer.tiles.TileDevice.class,
                new com.reborn.thaumictinkerer.client.render.RenderTileDevice());
        ClientRegistry.bindTileEntitySpecialRenderer(
                com.reborn.thaumictinkerer.tiles.TileTablet.class,
                new com.reborn.thaumictinkerer.client.render.RenderTileTablet());
        ClientRegistry.bindTileEntitySpecialRenderer(
                com.reborn.thaumictinkerer.tiles.TileRelay.class,
                new com.reborn.thaumictinkerer.client.render.RenderTileRelay());
        // All device blocks (magnets, repairer, mobilizer, relay, funnel, ...)
        // use baked JSON element models bound through the blockstate
        // "inventory" variant, like the official 1.12.2 build.
    }

    @Override
    public Object getClientGuiElement(int id, net.minecraft.entity.player.EntityPlayer player,
                                      net.minecraft.world.World world, int x, int y, int z) {
        if (id == 0) {
            return new com.reborn.thaumictinkerer.client.gui.GuiIchorPouch(player,
                    net.minecraft.util.EnumHand.values()[Math.max(0, Math.min(1, x))]);
        }
        net.minecraft.tileentity.TileEntity tile = world.getTileEntity(
                new net.minecraft.util.math.BlockPos(x, y, z));
        if (id == 3 && tile instanceof com.reborn.thaumictinkerer.tiles.TileEnchanter) {
            return new com.reborn.thaumictinkerer.client.gui.GuiOsmoticEnchanter(player,
                    (com.reborn.thaumictinkerer.tiles.TileEnchanter) tile);
        }
        if (id == 4 && tile instanceof com.reborn.thaumictinkerer.tiles.TileTablet) {
            return new com.reborn.thaumictinkerer.client.gui.GuiTablet(player,
                    (com.reborn.thaumictinkerer.tiles.TileTablet) tile);
        }
        if (id == 5 && tile instanceof com.reborn.thaumictinkerer.tiles.TileDevice) {
            return new com.reborn.thaumictinkerer.client.gui.GuiMagnet(player,
                    (com.reborn.thaumictinkerer.tiles.TileDevice) tile);
        }
        return null;
    }

    /** Opens the Celestial Pearl coordinate book (client only). */
    @SideOnly(Side.CLIENT)
    public static void openPearlBook(net.minecraft.util.EnumHand hand) {
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
                new com.reborn.thaumictinkerer.client.gui.GuiRecall(
                        com.reborn.thaumictinkerer.client.gui.GuiRecall.Mode.PEARL, hand));
    }

    /** Opens the recall focus's destination book (client only). */
    @SideOnly(Side.CLIENT)
    public static void openRecallBook() {
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
                new com.reborn.thaumictinkerer.client.gui.GuiRecall());
    }
}
