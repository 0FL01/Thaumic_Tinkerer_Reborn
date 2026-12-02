package com.reborn.thaumictinkerer.client.render;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.tiles.TileTablet;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Arm and overlay renderer for the Animation Tablet, ported from the 1.7.10 version. */
public class RenderTileTablet extends TileEntitySpecialRenderer<TileTablet> {

    private static final ResourceLocation CENTER = texture("textures/misc/atcenter.png");
    private static final ResourceLocation LEFT = texture("textures/misc/atleft.png");
    private static final ResourceLocation RIGHT = texture("textures/misc/atright.png");
    private static final ResourceLocation INDENT = texture("textures/misc/atfacingindent.png");

    private static ResourceLocation texture(String path) {
        return new ResourceLocation(ThaumicTinkererReborn.MODID, path);
    }

    @Override
    public void render(TileTablet tile, double x, double y, double z, float partialTicks,
                       int destroyStage, float alpha) {
        EnumFacing facing = facingOf(tile);
        int rotation = rotation(facing);
        float[] shift = shift(facing);

        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.translate(x, y, z);

        renderOverlay(CENTER, 0.0F, 0.65F, 0.13F);
        renderOverlay(tile.leftClick ? LEFT : RIGHT, 0.0F, 1.0F, tile.leftClick ? 0.13F : 0.131F);
        renderOverlay(INDENT, rotation + 90.0F, 0.5F, 0.13F);

        GlStateManager.rotate(rotation, 0.0F, 1.0F, 0.0F);
        double ticks = tile.getWorld().getTotalWorldTime() + partialTicks;
        GlStateManager.translate(0.1F, 0.2F + Math.cos(ticks / 12.0D) / 18.0F, 0.5F);
        GlStateManager.translate(shift[0], shift[1], shift[2]);
        GlStateManager.scale(0.8F, 0.8F, 0.8F);
        GlStateManager.translate(0.5F, 0.0F, 0.5F);
        GlStateManager.rotate(tile.swingProgress, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(-0.5F, 0.0F, -0.5F);
        GlStateManager.translate(-tile.swingProgress / 250.0F, tile.swingProgress / 1000.0F, 0.0F);
        GlStateManager.rotate((float) Math.cos(ticks / 8.0D) * 5.0F, 1.0F, 0.0F, 1.0F);
        renderItem(tile);

        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderItem(TileTablet tile) {
        ItemStack stack = tile.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 0.55F, 0.0F);
        GlStateManager.scale(1.5F, 1.5F, 1.5F);
        net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack,
                ItemCameraTransforms.TransformType.GROUND);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void renderOverlay(ResourceLocation texture, float degrees, float size, float height) {
        bindTexture(texture);
        GlStateManager.pushMatrix();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableLighting();
        GlStateManager.translate(0.5F, height, 0.5F);
        GlStateManager.rotate(degrees, 0.0F, 1.0F, 0.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        float half = size / 2.0F;
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-half, 0.0D, half).tex(0.0D, 1.0D).endVertex();
        buffer.pos(half, 0.0D, half).tex(1.0D, 1.0D).endVertex();
        buffer.pos(half, 0.0D, -half).tex(1.0D, 0.0D).endVertex();
        buffer.pos(-half, 0.0D, -half).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static EnumFacing facingOf(TileTablet tile) {
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() instanceof BlockDevice) {
            return state.getValue(BlockDevice.FACING);
        }
        return EnumFacing.NORTH;
    }

    private static int rotation(EnumFacing facing) {
        switch (facing) {
            case NORTH:
                return 270;
            case SOUTH:
                return 90;
            case WEST:
                return 0;
            default:
                return 180;
        }
    }

    private static float[] shift(EnumFacing facing) {
        switch (facing) {
            case NORTH:
                return new float[]{0.0F, 0.0F, -1.0F};
            case SOUTH:
                return new float[]{-1.0F, 0.0F, 0.0F};
            case WEST:
                return new float[]{0.0F, 0.0F, 0.0F};
            default:
                return new float[]{-1.0F, 0.0F, -1.0F};
        }
    }
}
