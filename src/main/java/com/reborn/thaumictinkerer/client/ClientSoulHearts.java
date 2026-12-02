package com.reborn.thaumictinkerer.client;

import com.reborn.thaumictinkerer.handler.SoulHeartHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Client cache of the soul heart count plus the HUD bar above the armour bar.
 *
 * <p>The bar uses the same width and left edge as the vanilla armour row and
 * fills from left to right; the current soul value is printed just past its
 * right end.</p>
 */
@SideOnly(Side.CLIENT)
public class ClientSoulHearts extends Gui {

    /** Vanilla armour/hunger rows are 10 icons of 8px plus one trailing pixel. */
    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;

    private static final int OUTLINE = 0xC0100A18;
    private static final int EMPTY = 0xB0281F33;
    private static final int FILL = 0xFF7B4BC4;
    private static final int FILL_TOP = 0xFFC79BFF;
    private static final int TEXT = 0xFFC79BFF;

    private static int hearts;

    public static void set(int value) {
        hearts = Math.max(0, value);
    }

    public static int get() {
        return hearts;
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.EXPERIENCE) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (hearts <= 0 || mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) {
            return;
        }
        int width = event.getResolution().getScaledWidth();
        int height = event.getResolution().getScaledHeight();
        int x = width / 2 - 91;
        // Armour icons start at height - 49, so this sits directly above them.
        int y = height - 57;

        drawRect(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, OUTLINE);
        drawRect(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, EMPTY);

        int filled = (int) Math.round(BAR_WIDTH * (hearts / (double) SoulHeartHandler.MAX_HEARTS));
        if (filled > 0) {
            drawRect(x, y, x + filled, y + BAR_HEIGHT, FILL);
            drawRect(x, y, x + filled, y + 1, FILL_TOP);
        }

        String label = Integer.toString(hearts);
        mc.fontRenderer.drawStringWithShadow(label, x + BAR_WIDTH + 3, y - 1, TEXT);
    }
}
