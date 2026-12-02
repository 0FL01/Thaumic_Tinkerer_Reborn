package com.reborn.thaumictinkerer.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Client-side shadow beam cache. The server sends the reflected segment list
 * once; every viewer draws the beam for 8 seconds (fading over the last 1.5),
 * then it is gone.
 */
@SideOnly(Side.CLIENT)
public final class ClientBeamRenderer {

    private static final long LIFETIME_MS = 8000L;
    private static final double CORE = 0.06D;
    private static final double GLOW = 0.18D;

    private static final class Beam {
        final double[] segs;
        final long born;

        Beam(double[] segs) {
            this.segs = segs;
            this.born = System.currentTimeMillis();
        }
    }

    private static final List<Beam> BEAMS = new ArrayList<>();

    private ClientBeamRenderer() {
    }

    public static void add(double[] segments) {
        BEAMS.add(new Beam(segments));
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (BEAMS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Beam> it = BEAMS.iterator();
        while (it.hasNext()) {
            if (now - it.next().born > LIFETIME_MS) {
                it.remove();
            }
        }
        if (BEAMS.isEmpty()) {
            return;
        }
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        if (view == null) {
            return;
        }
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.getPartialTicks();
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.getPartialTicks();
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.getPartialTicks();
        Vec3d viewLook = view.getLook(event.getPartialTicks());

        GlStateManager.pushMatrix();
        GlStateManager.translate(-px, -py, -pz);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        try {
            Tessellator tes = Tessellator.getInstance();
            BufferBuilder buf = tes.getBuffer();
            // Each drawBeams pass does its own begin()/draw() pair.
            for (Beam beam : BEAMS) {
                // Damage was already dealt the instant the beam was fired; the beam
                // is purely cosmetic and dissolves slowly over its whole lifetime.
                float age = (now - beam.born) / (float) LIFETIME_MS;
                float alpha = Math.max(0.0F, 1.0F - age);
                drawBeams(buf, beam.segs, 0.55F, 0.15F, 0.95F, alpha * 0.35F, GLOW, viewLook);
                drawBeams(buf, beam.segs, 0.90F, 0.45F, 1.00F, alpha, CORE, viewLook);
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableTexture2D();
            GlStateManager.enableCull();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }

    private static void drawBeams(BufferBuilder buf, double[] segs,
                                  float r, float g, float b, float a, double width,
                                  Vec3d viewLook) {
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i + 5 < segs.length; i += 6) {
            quadBetween(buf,
                    segs[i], segs[i + 1], segs[i + 2],
                    segs[i + 3], segs[i + 4], segs[i + 5],
                    width, r, g, b, a, viewLook);
        }
        tesDraw();
    }

    private static void tesDraw() {
        Tessellator.getInstance().draw();
    }

    /** Ribbon between two points, its broad face turned toward the camera. */
    private static void quadBetween(BufferBuilder buf,
                                    double x1, double y1, double z1,
                                    double x2, double y2, double z2,
                                    double width, float r, float g, float b, float a,
                                    Vec3d viewLook) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-3F) {
            return;
        }
        // Perpendicular of segment x view-direction: broad face faces camera.
        double fx = viewLook.x, fy = viewLook.y, fz = viewLook.z;
        double ux = fy * dz - fz * dy;
        double uy = fz * dx - fx * dz;
        double uz = fx * dy - fy * dx;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1.0e-4D) {
            // Segment parallel to the view; fall back to the vertical axis.
            ux = -dz;
            uy = 0.0D;
            uz = dx;
            ul = Math.sqrt(ux * ux + uz * uz);
            if (ul < 1.0e-4D) {
                return;
            }
        }
        double hw = width * 0.5D;
        double ox = ux / ul * hw;
        double oy = uy / ul * hw;
        double oz = uz / ul * hw;

        buf.pos(x1 + ox, y1 + oy, z1 + oz).color(r, g, b, a).endVertex();
        buf.pos(x2 + ox, y2 + oy, z2 + oz).color(r, g, b, a).endVertex();
        buf.pos(x2 - ox, y2 - oy, z2 - oz).color(r, g, b, a).endVertex();
        buf.pos(x1 - ox, y1 - oy, z1 - oz).color(r, g, b, a).endVertex();
    }
}
