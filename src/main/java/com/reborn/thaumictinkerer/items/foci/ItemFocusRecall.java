package com.reborn.thaumictinkerer.items.foci;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.network.MessageRecallOps;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.List;

/**
 * Wand Focus: Recall (仙域召唤). Two ways to record a Celestial Gate:
 * <ul>
 *   <li>right-click a gate with the focus equipped on a wand (or while simply
 *       holding the focus item) — the gate's coordinates are appended to that
 *       focus item's own book (up to ten, duplicates rejected);</li>
 *   <li>right-click air opens the book GUI, where a selected entry can be
 *       teleported to (six primal aspects, 50 vis each), deleted, reordered
 *       or annotated.</li>
 * </ul>
 * Every focus and pearl keeps its own NBT book — nothing is shared between
 * items. The focus is endless: recording and opening the book are free, only
 * the actual teleport costs vis (shown in the standard tooltip block).
 */
public class ItemFocusRecall extends FocusBase {

    private static final String TAG_SLOTS = "RecallSlots";
    public static final int MAX_SLOTS = 10;

    /** Six primal aspects, 50 vis each, per teleport — also drives the tooltip. */
    @Override
    protected AspectList cost() {
        AspectList cost = new AspectList();
        for (Aspect primal : Aspect.getPrimalAspects()) {
            cost.add(primal, 50);
        }
        return cost;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x40C0FF;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "RECALL";
    }

    /** Wand focus path: hit a gate to bind it, hit air to open the book. */
    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        boolean gate = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
                && isGate(world, hit.getBlockPos());
        if (world.isRemote) {
            if (!gate) {
                // Through the proxy: referencing the client GUI directly here
                // would make dedicated servers try to load GuiScreen at class
                // verification and crash at startup.
                com.reborn.thaumictinkerer.proxy.ClientProxy.openRecallBook();
            }
            return wandStack;
        }
        if (gate) {
            ItemStack focus = focus(wandStack);
            bindTo(focus, world, player, hit.getBlockPos());
            if (wandStack.getItem() instanceof ItemWandCasting) {
                ((ItemWandCasting) wandStack.getItem()).setFocus(wandStack, focus);
            }
        }
        return wandStack;
    }

    /** Bare focus path: holding the focus item itself behaves the same way. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        RayTraceResult hit = rayTraceBlocks(world, player);
        boolean gate = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
                && isGate(world, hit.getBlockPos());
        if (world.isRemote) {
            if (!gate) {
                com.reborn.thaumictinkerer.proxy.ClientProxy.openRecallBook();
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (gate) {
            bindTo(stack, world, player, hit.getBlockPos());
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static boolean isGate(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof BlockDevice
                && ((BlockDevice) world.getBlockState(pos).getBlock()).getKind()
                == BlockDevice.Kind.WARP_GATE;
    }

    private static RayTraceResult rayTraceBlocks(World world, EntityPlayer player) {
        net.minecraft.util.math.Vec3d eye = player.getPositionEyes(1.0F);
        net.minecraft.util.math.Vec3d end = eye.add(player.getLookVec().scale(6.0D));
        return world.rayTraceBlocks(eye, end, false, false, false);
    }

    /** Appends the gate's coordinates to the focus book (server side). */
    public static void bindTo(ItemStack focusStack, World world, EntityPlayer player, BlockPos pos) {
        if (focusStack.isEmpty()) {
            return;
        }
        NBTTagCompound tag = focusStack.hasTagCompound()
                ? focusStack.getTagCompound() : new NBTTagCompound();
        NBTTagList slots = tag.getTagList(TAG_SLOTS, 10);
        // Rebinding an identical gate position is a no-op.
        for (int i = 0; i < slots.tagCount(); i++) {
            NBTTagCompound s = slots.getCompoundTagAt(i);
            if (s.getInteger("Dim") == world.provider.getDimension()
                    && (int) s.getDouble("X") == pos.getX()
                    && (int) s.getDouble("Y") == pos.getY()
                    && (int) s.getDouble("Z") == pos.getZ()) {
                player.sendStatusMessage(new TextComponentTranslation(
                        "ttmisc.skyPearl.duplicate"), true);
                return;
            }
        }
        if (slots.tagCount() >= MAX_SLOTS) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ttmisc.skyPearl.full", MAX_SLOTS), true);
            return;
        }
        NBTTagCompound slot = new NBTTagCompound();
        slot.setInteger("Dim", world.provider.getDimension());
        slot.setDouble("X", pos.getX() + 0.5D);
        slot.setDouble("Y", pos.getY() + 1.0D);
        slot.setDouble("Z", pos.getZ() + 0.5D);
        slots.appendTag(slot);
        tag.setTag(TAG_SLOTS, slots);
        focusStack.setTagCompound(tag);
        player.sendStatusMessage(new TextComponentTranslation(
                "ttmisc.skyPearl.bound", slots.tagCount(), MAX_SLOTS), true);
    }

    /** Digit hotkeys (shift + use + 1..0) handled on the client input thread. */
    public static void teleportTo(EntityPlayer player, int index) {
        ItemStack wand = player.getHeldItemMainhand();
        if (wand.isEmpty() || !(wand.getItem() instanceof ItemWandCasting)) {
            return;
        }
        ItemStack focus = ((ItemWandCasting) wand.getItem()).getFocusItem(wand);
        if (focus.isEmpty() || !(focus.getItem() instanceof ItemFocusRecall)) {
            return;
        }
        if (index < 0 || index >= MAX_SLOTS) {
            return;
        }
        ModNetwork.INSTANCE.sendToServer(new MessageRecallOps(MessageRecallOps.OP_TELEPORT, index));
    }

    /** Reads the bound slots out of a held wand (client GUI + hotkey use). */
    public static List<NBTTagCompound> slotsOf(EntityPlayer player) {
        ItemStack wand = player.getHeldItemMainhand();
        List<NBTTagCompound> out = new java.util.ArrayList<>();
        if (!wand.isEmpty() && wand.getItem() instanceof ItemWandCasting) {
            ItemStack focus = ((ItemWandCasting) wand.getItem()).getFocusItem(wand);
            if (!focus.isEmpty() && focus.hasTagCompound()) {
                NBTTagList list = focus.getTagCompound().getTagList(TAG_SLOTS, 10);
                for (int i = 0; i < list.tagCount(); i++) {
                    out.add(list.getCompoundTagAt(i));
                }
            }
        }
        return out;
    }
}
