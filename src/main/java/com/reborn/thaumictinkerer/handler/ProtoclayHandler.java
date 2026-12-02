package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.tools.ItemIchorAxe;
import com.reborn.thaumictinkerer.items.tools.ItemIchorPick;
import com.reborn.thaumictinkerer.items.tools.ItemIchorShovel;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Protoclay (息壤), ported from 1.7.10 {@code ItemProtoclay}.
 *
 * <p>While the player carries the clay, swinging an awakened tool at a block of the
 * wrong material silently swaps in the right awakened tool from anywhere in the main
 * inventory. The original decides by <em>material</em> (rock/iron/glass for the pick,
 * grass/ground/sand/snow/clay for the shovel, wood/leaves/plants for the axe) and only
 * ever swaps between awakened ichorium tools.</p>
 */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ProtoclayHandler {

    private static final Material[] PICK = {
            Material.ROCK, Material.IRON, Material.ICE, Material.GLASS,
            Material.PISTON, Material.ANVIL};
    private static final Material[] SHOVEL = {
            Material.GRASS, Material.GROUND, Material.SAND, Material.SNOW,
            Material.CRAFTED_SNOW, Material.CLAY};
    private static final Material[] AXE = {
            Material.CORAL, Material.LEAVES, Material.PLANTS, Material.WOOD};

    private static final double REACH = 4.5D;

    private ProtoclayHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) {
            return;
        }
        EntityPlayer player = event.player;
        if (player.isCreative() || !player.isSwingInProgress) {
            return;
        }
        ItemStack held = player.getHeldItemMainhand();
        String heldKind = awakenedToolKind(held);
        if (heldKind == null || !carriesProtoclay(player)) {
            return;
        }
        Material material = aimedMaterial(player);
        if (material == null) {
            return;
        }
        String needed = kindFor(material);
        if (needed == null || needed.equals(heldKind)) {
            return;
        }
        int slot = findAwakenedTool(player, needed);
        if (slot < 0) {
            return;
        }
        int current = player.inventory.currentItem;
        ItemStack replacement = player.inventory.getStackInSlot(slot);
        player.inventory.setInventorySlotContents(slot, held);
        player.inventory.setInventorySlotContents(current, replacement);
        player.inventory.markDirty();
    }

    private static Material aimedMaterial(EntityPlayer player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d end = eye.add(look.x * REACH, look.y * REACH, look.z * REACH);
        RayTraceResult hit = player.world.rayTraceBlocks(eye, end, false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return null;
        }
        IBlockState state = player.world.getBlockState(hit.getBlockPos());
        return state.getMaterial();
    }

    private static String kindFor(Material material) {
        if (contains(PICK, material)) {
            return "pickaxe";
        }
        if (contains(SHOVEL, material)) {
            return "shovel";
        }
        if (contains(AXE, material)) {
            return "axe";
        }
        return null;
    }

    private static boolean contains(Material[] list, Material material) {
        for (Material entry : list) {
            if (entry == material) {
                return true;
            }
        }
        return false;
    }

    private static boolean carriesProtoclay(EntityPlayer player) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (!stack.isEmpty() && stack.getItem() == ModItems.protoclay) {
                return true;
            }
        }
        return false;
    }

    /** "pickaxe" / "axe" / "shovel", or null when the stack is not an awakened tool. */
    private static String awakenedToolKind(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof ItemIchorPick && ((ItemIchorPick) stack.getItem()).isAwakened()) {
            return "pickaxe";
        }
        if (stack.getItem() instanceof ItemIchorAxe && ((ItemIchorAxe) stack.getItem()).isAwakened()) {
            return "axe";
        }
        if (stack.getItem() instanceof ItemIchorShovel
                && ((ItemIchorShovel) stack.getItem()).isAwakened()) {
            return "shovel";
        }
        return null;
    }

    /** Anywhere in the 36 main slots, exactly like the original. */
    private static int findAwakenedTool(EntityPlayer player, String kind) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (kind.equals(awakenedToolKind(stack))) {
                return slot;
            }
        }
        return -1;
    }
}
