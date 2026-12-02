package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.container.ContainerTablet;
import com.reborn.thaumictinkerer.network.MessageTabletConfig;
import com.reborn.thaumictinkerer.network.ModNetwork;
import com.reborn.thaumictinkerer.tiles.TileTablet;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.io.IOException;

/**
 * Animation Tablet screen: left/right click picker and the redstone toggle, laid over the
 * original 1.7.10 background texture.
 */
@SideOnly(Side.CLIENT)
public class GuiTablet extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            "thaumictinkererreborn", "textures/gui/animationtablet.png");

    private static final int LEFT_X = 52;
    private static final int RIGHT_X = 111;
    private static final int RADIO_Y = 15;
    private static final int RADIO_SIZE = 14;
    private static final int TOGGLE_X = 81;
    private static final int TOGGLE_Y = 60;
    private static final int TOGGLE_SIZE = 14;

    private final TileTablet tablet;
    private final BlockPos tabletPos;

    public GuiTablet(EntityPlayer player, TileTablet tablet) {
        super(new ContainerTablet(player, tablet));
        this.tablet = tablet;
        this.tabletPos = tablet.getPos();
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        // Forge 1.12.2 GuiContainer.drawScreen never renders slot tooltips on
        // its own (each concrete GUI calls renderHoveredToolTip itself).
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        // The two radio boxes and the redstone toggle use the 13x13 button
        // sprites stored at (176, 0/13) on the same sheet, exactly like the
        // official GuiButtonAT / GuiButtonATRadio.
        button(LEFT_X, RADIO_Y, tablet.leftClick);
        button(RIGHT_X, RADIO_Y, !tablet.leftClick);
        button(TOGGLE_X, TOGGLE_Y, tablet.redstoneMode);
    }

    /** One 13x13 button sprite: lit frame when enabled, dark one when off. */
    private void button(int x, int y, boolean enabled) {
        drawTexturedModalRect(guiLeft + x, guiTop + y, 176, enabled ? 13 : 0, 13, 13);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String left = I18n.format("ttmisc.leftClick");
        String right = I18n.format("ttmisc.rightClick");
        String redstone = I18n.format("ttmisc.redstoneControl");
        fontRenderer.drawString(left, 48 - fontRenderer.getStringWidth(left), 18, 0x999999);
        fontRenderer.drawString(right, 128, 18, 0x999999);
        fontRenderer.drawString(redstone, xSize / 2 - fontRenderer.getStringWidth(redstone) / 2,
                50, 0x999999);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        boolean left = tablet.leftClick;
        boolean redstone = tablet.redstoneMode;
        boolean changed = false;
        if (inside(x, y, LEFT_X, RADIO_Y, RADIO_SIZE)) {
            left = true;
            changed = true;
        } else if (inside(x, y, RIGHT_X, RADIO_Y, RADIO_SIZE)) {
            left = false;
            changed = true;
        } else if (inside(x, y, TOGGLE_X, TOGGLE_Y, TOGGLE_SIZE)) {
            redstone = !redstone;
            changed = true;
        }
        if (changed) {
            tablet.leftClick = left;
            tablet.redstoneMode = redstone;
            ModNetwork.INSTANCE.sendToServer(
                    new MessageTabletConfig(tabletPos, left, redstone));
        }
    }

    private static boolean inside(int x, int y, int bx, int by, int size) {
        return x >= bx && x < bx + size && y >= by && y < by + size;
    }
}
