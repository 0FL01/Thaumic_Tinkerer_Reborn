package com.reborn.thaumictinkerer.client.gui;

import com.reborn.thaumictinkerer.container.ContainerIchorPouch;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Ichor Pouch (无底袋), following the original's look: the 256x256 pouch sheet
 * with the 13x9 grid and the player inventory drawn on it. Hovered stacks get
 * the standard container tooltip (name, lore, enchantments) automatically.
 *
 * <p>The sheet is taller than a standard 176x166 container, so it extends
 * {@link GuiFittedContainer}: on windows shorter than 256 the screen is shrunk
 * to fit instead of being centred into negative coordinates (which used to
 * push the top slots off-screen).
 */
@SideOnly(Side.CLIENT)
public class GuiIchorPouch extends GuiFittedContainer {

    private static final ResourceLocation GUI =
            new ResourceLocation("thaumictinkererreborn", "textures/gui/ichorPouch.png");

    public GuiIchorPouch(EntityPlayer player, EnumHand hand) {
        super(new ContainerIchorPouch(player, hand));
        this.xSize = 256;
        this.ySize = 256;
    }

    /** Hotbar keys are ignored while the pouch is open (the original's dupe fix). */
    @Override
    protected boolean checkHotbarKeys(int keyCode) {
        if (this.mc.gameSettings.keyBindsHotbar[this.mc.player.inventory.currentItem]
                .getKeyCode() == keyCode) {
            return false;
        }
        return super.checkHotbarKeys(keyCode);
    }

    @Override
    public void initGui() {
        super.initGui();
        // Belt and braces: even if the fit scale bottoms out, never hand a
        // negative origin to the slot maths (it would clip the top row).
        this.guiLeft = Math.max(0, (this.width - this.xSize) / 2);
        this.guiTop = Math.max(0, (this.height - this.ySize) / 2);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        this.mc.getTextureManager().bindTexture(GUI);
        drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
        net.minecraft.client.renderer.GlStateManager.disableBlend();
    }
}
