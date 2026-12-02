package com.reborn.thaumictinkerer.potions;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Potion with a custom HUD icon and a translated name; has no vanilla effect of its own. */
public class PotionImbued extends Potion {

    private static final ResourceLocation ICONS =
            new ResourceLocation(ThaumicTinkererReborn.MODID, "textures/gui/potion_icons.png");

    private final String name;
    private final int color;

    public PotionImbued(String name, int color) {
        super(false, color);
        this.name = name;
        this.color = color;
        setPotionName("effect." + ThaumicTinkererReborn.MODID + "." + name);
        setIconIndex(0, 0);
    }

    /** Internal identifier of the potion (not the displayed name). */
    public String getId() {
        return name;
    }

    public int getColorValue() {
        return color;
    }

    @Override
    public boolean isInstant() {
        return false;
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        drawIcon(mc, x + 6, y + 7);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        drawIcon(mc, x + 3, y + 3);
    }

    @SideOnly(Side.CLIENT)
    private void drawIcon(Minecraft mc, int x, int y) {
        mc.getTextureManager().bindTexture(ICONS);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 18, 18, 18.0F, 18.0F);
    }
}
