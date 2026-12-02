package com.reborn.thaumictinkerer.client.render;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.tiles.TileRelay;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Relay model plus the beam it throws to its partner. The 1.7.10 version only spawned
 * sparkle particles; the beam is drawn here as two crossed translucent quads.
 */
public class RenderTileRelay extends TileEntitySpecialRenderer<TileRelay> {

    @Override
    public void render(TileRelay tile, double x, double y, double z, float partialTicks,
                       int destroyStage, float alpha) {
        // The relay block itself is a baked cube now; this TESR only throws the
        // light-blue beam to its partner.
        if (tile.hasPartner && ownsBeam(tile)) {
            renderBeam(tile, x, y, z);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Only the relay with the smaller coordinate draws, so the beam is not doubled. */
    private static boolean ownsBeam(TileRelay tile) {
        if (tile.getPos().getX() != tile.partnerX) {
            return tile.getPos().getX() < tile.partnerX;
        }
        return tile.getPos().getZ() < tile.partnerZ;
    }

    private void renderBeam(TileRelay tile, double x, double y, double z) {
        double dx = tile.partnerX - tile.getPos().getX();
        double dz = tile.partnerZ - tile.getPos().getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4D) {
            return;
        }
        double px = -dz / length;
        double pz = dx / length;
        float half = 0.06F;
        double yBase = 1.05D;
        double height = 0.10D;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        float r = 0.35F;
        float g = 0.85F;
        float b = 1.0F;
        float a = 0.45F;

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        // vertical ribbon
        buffer.pos(px * half, yBase, pz * half).color(r, g, b, a).endVertex();
        buffer.pos(px * half, yBase + height, pz * half).color(r, g, b, a).endVertex();
        buffer.pos(dx + px * half, yBase + height, dz + pz * half).color(r, g, b, a).endVertex();
        buffer.pos(dx + px * half, yBase, dz + pz * half).color(r, g, b, a).endVertex();
        buffer.pos(-px * half, yBase, -pz * half).color(r, g, b, a).endVertex();
        buffer.pos(-px * half, yBase + height, -pz * half).color(r, g, b, a).endVertex();
        buffer.pos(dx - px * half, yBase + height, dz - pz * half).color(r, g, b, a).endVertex();
        buffer.pos(dx - px * half, yBase, dz - pz * half).color(r, g, b, a).endVertex();
        // flat ribbon
        buffer.pos(px * half, yBase, pz * half).color(r, g, b, a * 0.6F).endVertex();
        buffer.pos(-px * half, yBase, -pz * half).color(r, g, b, a * 0.6F).endVertex();
        buffer.pos(dx - px * half, yBase, dz - pz * half).color(r, g, b, a * 0.6F).endVertex();
        buffer.pos(dx + px * half, yBase, dz + pz * half).color(r, g, b, a * 0.6F).endVertex();
        tessellator.draw();

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}
