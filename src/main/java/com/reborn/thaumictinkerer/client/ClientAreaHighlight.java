package com.reborn.thaumictinkerer.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Translucent green films marking a magnet's working box. Purely client-side:
 * no collision, entities walk straight through, stays on screen until the same
 * magnet hides it again.
 */
@SideOnly(Side.CLIENT)
public class ClientAreaHighlight {

    private static final java.util.Map<BlockPos, AxisAlignedBB> SHOWN =
            new java.util.LinkedHashMap<>();
    private static final int FILL = 0x3C64FF64;   // green, ~24% opacity (RGBA)
    private static final int EDGE = 0xC864FF64;

    private ClientAreaHighlight() {
    }

    /** Shows (or refreshes) the film for the magnet at {@code pos}. */
    public static void show(BlockPos pos, AxisAlignedBB box) {
        SHOWN.put(pos, box);
    }

    /** Hides the film for the magnet at {@code pos}. */
    public static void hide(BlockPos pos) {
        SHOWN.remove(pos);
    }

    /** True when the film for the magnet at {@code pos} is currently on screen. */
    public static boolean isShown(BlockPos pos) {
        return SHOWN.containsKey(pos);
    }

    public static void clear() {
        SHOWN.clear();
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (SHOWN.isEmpty()) {
            return;
        }
        net.minecraft.world.World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        // Drop every film whose magnet no longer exists there (broken block,
        // dimension change) — the highlight must never outlive its magnet.
        SHOWN.keySet().removeIf(pos -> {
            net.minecraft.tileentity.TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof com.reborn.thaumictinkerer.tiles.TileDevice)) {
                return true;
            }
            com.reborn.thaumictinkerer.tiles.TileDevice device =
                    (com.reborn.thaumictinkerer.tiles.TileDevice) tile;
            return device.getKind() != com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.MAGNET
                    && device.getKind() != com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.MOB_MAGNET;
        });
        if (SHOWN.isEmpty()) {
            return;
        }
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        if (view == null) {
            return;
        }
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.getPartialTicks();
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.getPartialTicks();
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.getPartialTicks();

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        try {
            Tessellator tes = Tessellator.getInstance();
            BufferBuilder buf = tes.getBuffer();
            for (AxisAlignedBB b : SHOWN.values()) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(-px, -py, -pz);
                buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                face(buf, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, FILL);
                tes.draw();
                // crisp frame on every edge so the box reads at any angle
                GlStateManager.depthMask(true);
                buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
                edges(buf, b, EDGE);
                tes.draw();
                GlStateManager.depthMask(false);
                GlStateManager.popMatrix();
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    private static void face(BufferBuilder buf, double x0, double y0, double z0,
                             double x1, double y1, double z1, int rgba) {
        int r = (rgba >> 16) & 0xFF;
        int g = (rgba >> 8) & 0xFF;
        int b = rgba & 0xFF;
        int a = (rgba >>> 24) & 0xFF;
        // six faces of the box
        // bottom (y0)
        buf.pos(x0, y0, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y0, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y0, z1).color(r, g, b, a).endVertex();
        buf.pos(x0, y0, z1).color(r, g, b, a).endVertex();
        // top (y1)
        buf.pos(x0, y1, z0).color(r, g, b, a).endVertex();
        buf.pos(x0, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z0).color(r, g, b, a).endVertex();
        // north (z0)
        buf.pos(x0, y0, z0).color(r, g, b, a).endVertex();
        buf.pos(x0, y1, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y0, z0).color(r, g, b, a).endVertex();
        // south (z1)
        buf.pos(x0, y0, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y0, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x0, y1, z1).color(r, g, b, a).endVertex();
        // west (x0)
        buf.pos(x0, y0, z0).color(r, g, b, a).endVertex();
        buf.pos(x0, y0, z1).color(r, g, b, a).endVertex();
        buf.pos(x0, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x0, y1, z0).color(r, g, b, a).endVertex();
        // east (x1)
        buf.pos(x1, y0, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z0).color(r, g, b, a).endVertex();
        buf.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x1, y0, z1).color(r, g, b, a).endVertex();
    }

    private static void edges(BufferBuilder buf, AxisAlignedBB b, int rgba) {
        int r = (rgba >> 16) & 0xFF;
        int g = (rgba >> 8) & 0xFF;
        int bl = rgba & 0xFF;
        int a = (rgba >>> 24) & 0xFF;
        double[][] c = {
                {b.minX, b.minY, b.minZ}, {b.maxX, b.minY, b.minZ},
                {b.maxX, b.minY, b.maxZ}, {b.minX, b.minY, b.maxZ},
                {b.minX, b.maxY, b.minZ}, {b.maxX, b.maxY, b.minZ},
                {b.maxX, b.maxY, b.maxZ}, {b.minX, b.maxY, b.maxZ},
        };
        int[][] e = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] edge : e) {
            double[] p = c[edge[0]];
            double[] q = c[edge[1]];
            buf.pos(p[0], p[1], p[2]).color(r, g, bl, a).endVertex();
            buf.pos(q[0], q[1], q[2]).color(r, g, bl, a).endVertex();
        }
    }
}
