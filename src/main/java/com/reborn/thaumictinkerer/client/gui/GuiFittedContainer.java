package com.reborn.thaumictinkerer.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.Container;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Container screen that never runs off the screen.
 *
 * <p>Plain {@code (height - ySize) / 2} centring goes negative as soon as the
 * window is shorter than the sheet, which pushes the whole screen above the
 * top edge and makes the upper slots impossible to click. Screens that are
 * bigger than a standard 176x166 container (the 256x256 ichor pouch, the
 * 246x248 magnet) hit that on small windows and low GUI scales.
 *
 * <p>The fix is the same virtual-resolution trick used by the osmotic
 * enchanter: the screen is laid out in a larger virtual resolution that always
 * fits, then the whole thing is drawn through one downscale. Because the
 * layout coordinates, the button bounds and the slot bounds all live in that
 * virtual space, hit testing stays consistent: {@code handleMouseInput} divides
 * by {@code this.width}, which is already the virtual width, while
 * {@code drawScreen} gets real-resolution coordinates from the render loop and
 * therefore converts them back by hand.
 */
@SideOnly(Side.CLIENT)
public abstract class GuiFittedContainer extends GuiContainer {

    /** Below this the text stops being readable; clamp instead of vanishing. */
    private static final float MIN_FIT = 0.30F;
    /** Leave a little air around the sheet once it is scaled down. */
    private static final float MARGIN = 1.06F;

    /** 1.0 when the screen fits as-is, smaller when it has to be shrunk. */
    protected float fitScale = 1.0F;

    /** Set while the scaled pass runs so the inner dim is not drawn twice. */
    private boolean scaledPass;

    protected GuiFittedContainer(Container slots) {
        super(slots);
    }

    @Override
    public void setWorldAndResolution(Minecraft mc, int width, int height) {
        // width/height here are the real scaled GUI size; xSize/ySize are set
        // by the concrete constructor before this is ever called.
        float sx = width / (float) Math.max(1, this.xSize);
        float sy = height / (float) Math.max(1, this.ySize);
        float fit = Math.min(sx, sy) / MARGIN;
        this.fitScale = Math.max(MIN_FIT, Math.min(1.0F, fit));
        super.setWorldAndResolution(mc,
                Math.max(1, Math.round(width / this.fitScale)),
                Math.max(1, Math.round(height / this.fitScale)));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (this.fitScale >= 0.999F) {
            super.drawScreen(mouseX, mouseY, partialTicks);
            // Forge 1.12.2 GuiContainer.drawScreen never renders slot tooltips
            // on its own, so every concrete screen has to ask for them.
            renderHoveredToolTip(mouseX, mouseY);
            return;
        }

        // Dim the real screen once, unscaled; the scaled pass would otherwise
        // only darken the fraction of the screen the shrunken GUI covers.
        super.drawDefaultBackground();

        GlStateManager.pushMatrix();
        GlStateManager.scale(this.fitScale, this.fitScale, 1.0F);
        int vx = Math.round(mouseX / this.fitScale);
        int vy = Math.round(mouseY / this.fitScale);
        this.scaledPass = true;
        try {
            super.drawScreen(vx, vy, partialTicks);
        } finally {
            this.scaledPass = false;
        }
        // Tooltips are drawn inside the same matrix so they stay attached to
        // their slots; they simply come out at the shrunk font size.
        renderHoveredToolTip(vx, vy);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Suppresses the duplicate, scaled-down dim drawn by GuiContainer#drawScreen. */
    @Override
    public void drawDefaultBackground() {
        if (!this.scaledPass) {
            super.drawDefaultBackground();
        }
    }
}
