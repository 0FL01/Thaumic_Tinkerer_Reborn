package com.reborn.thaumictinkerer.client.render;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.client.model.ModelMagnet;
import com.reborn.thaumictinkerer.client.model.ModelRepairer;
import com.reborn.thaumictinkerer.client.model.ModelSpinningCubes;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Model renderer for the devices that are more than a cube: the two attractors, the
 * Thaumic Restorer and the Celestial Gateway. Ported from the 1.7.10 TESRs and models.
 */
public class RenderTileDevice extends TileEntitySpecialRenderer<TileDevice> {

    // bindTexture resolves the path verbatim (no textures/ prefix or .png is
    // added for us), so every path must carry both, exactly like vanilla GUI
    // texture locations. The old "model/magnetS" failed on the case rename and
    // drew the purple-black missing texture over the whole model.
    private static final ResourceLocation MAGNET_BLUE = texture("textures/model/magnets.png");
    private static final ResourceLocation MAGNET_RED = texture("textures/model/magnetn.png");
    private static final ResourceLocation MOB_BLUE = texture("textures/model/mobmagnets.png");
    private static final ResourceLocation MOB_RED = texture("textures/model/mobmagnetn.png");
    private static final ResourceLocation REPAIRER = texture("textures/model/repairer.png");
    private static final ResourceLocation REPAIR_GLOW = texture("textures/misc/repair.png");
    private static final ResourceLocation REPAIR_IDLE = texture("textures/misc/repairoff.png");

    private final ModelMagnet magnet = new ModelMagnet();
    private final ModelRepairer repairer = new ModelRepairer();
    private final ModelSpinningCubes cubes = new ModelSpinningCubes();

    private static ResourceLocation texture(String path) {
        return new ResourceLocation(ThaumicTinkererReborn.MODID, path);
    }

    @Override
    public void render(TileDevice tile, double x, double y, double z, float partialTicks,
                       int destroyStage, float alpha) {
        BlockDevice.Kind kind = tile.getKind();
        switch (kind) {
            case MAGNET:
            case MOB_MAGNET:
                renderMagnet(tile, kind == BlockDevice.Kind.MOB_MAGNET, x, y, z);
                break;
            case REPAIRER:
                renderRepairer(tile, x, y, z, partialTicks);
                break;
            case ENCHANTER:
                renderEnchanter(tile, x, y, z, partialTicks);
                break;
            case WARP_GATE:
                renderGateway(x, y, z, partialTicks);
                break;
            default:
                break;
        }
    }

    /* ---------------------------------------------------------------- enchanter */

    /** Floating item and wand above the table, ported from RenderTileEnchanter. */
    private void renderEnchanter(TileDevice tile, double x, double y, double z, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.translate(x, y + 0.75D, z);
        net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();

        ItemStack item = tile.getStackInSlot(com.reborn.thaumictinkerer.tiles.TileEnchanter.SLOT_ITEM);
        if (!item.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(0.7F, 0.7F, 0.7F);
            GlStateManager.translate(0.6F, -0.2F, 0.0F);
            GlStateManager.rotate(30.0F, 0.0F, 0.0F, 1.0F);
            Minecraft.getMinecraft().getRenderItem().renderItem(item,
                    ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
        }

        ItemStack wand = tile.getStackInSlot(com.reborn.thaumictinkerer.tiles.TileEnchanter.SLOT_WAND);
        if (!wand.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            GlStateManager.translate(0.6F, 1.5F, -0.1F);
            GlStateManager.rotate(-70.0F, 0.0F, 0.0F, 1.0F);
            long millis = System.currentTimeMillis();
            GlStateManager.translate(0.0F, 0.0F,
                    (float) (Math.cos(millis / 1000.0D) - 1.2D) / 10.0F);
            GlStateManager.translate(0.0F, 0.325F, 0.0F);
            GlStateManager.rotate((float) Math.cos(millis / 500.0D) * 5.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.325F, 0.0F);
            Minecraft.getMinecraft().getRenderItem().renderItem(wand,
                    ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
        }

        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ magnets */

    private void renderMagnet(TileDevice tile, boolean mob, double x, double y, double z) {
        boolean attract = tile.isActive();
        bindTexture(mob ? (attract ? MOB_BLUE : MOB_RED) : (attract ? MAGNET_BLUE : MAGNET_RED));
        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.translate(x, y, z);
        GlStateManager.translate(0.5F, 1.5F, 0.5F);
        GlStateManager.scale(1.0F, -1.0F, -1.0F);
        magnet.render();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ repairer */

    private void renderRepairer(TileDevice tile, double x, double y, double z, float partialTicks) {
        int rotation = rotation(tile);

        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.translate(x, y, z);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        bindTexture(REPAIRER);
        GlStateManager.translate(0.0F, 2.0F, 1.0F);
        GlStateManager.scale(1.0F, -1.0F, -1.0F);
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        GlStateManager.rotate(rotation, 0.0F, 1.0F, 0.0F);
        repairer.render();
        GlStateManager.disableBlend();
        GlStateManager.scale(1.0F, -1.0F, -1.0F);

        ItemStack item = tile.getStored();
        if (!item.isEmpty()) {
            GlStateManager.pushMatrix();
            float bob = (float) Math.sin((tile.getWorld().getTotalWorldTime() + partialTicks) / 10.0F) * 0.1F;
            GlStateManager.translate(0.0F, -1.25F + bob, 0.0F);
            GlStateManager.rotate((tile.getWorld().getTotalWorldTime() + partialTicks) * 0.75F % 360.0F,
                    0.0F, 1.0F, 0.0F);
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            RenderItem renderer = Minecraft.getMinecraft().getRenderItem();
            net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
            renderer.renderItem(item, ItemCameraTransforms.TransformType.GROUND);
            net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
        }

        GlStateManager.enableBlend();
        bindTexture(REPAIRER);
        GlStateManager.scale(1.0F, -1.0F, -1.0F);
        GlStateManager.rotate(rotation, 0.0F, 1.0F, 0.0F);
        repairer.renderGlass();
        GlStateManager.disableBlend();
        GlStateManager.scale(1.0F, -1.0F, -1.0F);

        float spin = (tile.getWorld().getTotalWorldTime() + partialTicks) * 0.75F % 360.0F;
        // The top swirl lights up only while durability is actually being
        // mended (official TileEntityRepairer.isTookLastTick semantics), not
        // merely when an item sits inside.
        renderQuad(tile.isRepairing() ? REPAIR_GLOW : REPAIR_IDLE, 1.25F, -0.525F, spin);
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ gateway */

    private void renderGateway(double x, double y, double z, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.translate(x + 0.5D, y + 2.5D, z + 0.5D);
        GlStateManager.rotate(180.0F, 1.0F, 0.0F, 1.0F);
        GlStateManager.disableLighting();
        cubes.renderSpinningCubes(12, 5, 5);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /* ------------------------------------------------------------------ helpers */

    private static int rotation(TileDevice tile) {
        net.minecraft.block.state.IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (!(state.getBlock() instanceof BlockDevice)) {
            return 180;
        }
        switch (state.getValue(BlockDevice.FACING)) {
            case NORTH:
                return 0;
            case EAST:
                return 90;
            case WEST:
                return 270;
            default:
                return 180;
        }
    }

    private void renderQuad(ResourceLocation texture, float size, float height, float degrees) {
        bindTexture(texture);
        GlStateManager.pushMatrix();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableLighting();
        GlStateManager.translate(0.0F, height, 0.0F);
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
}
