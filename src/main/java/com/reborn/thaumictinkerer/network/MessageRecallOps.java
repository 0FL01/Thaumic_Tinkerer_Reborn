package com.reborn.thaumictinkerer.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.ArrayList;
import java.util.List;

/**
 * Destination bookkeeping operations, client -> server. Two storages share the
 * same operations: the Celestial Recall focus (vis-priced jumps) and the
 * Celestial Pearl (charge-priced jumps). Teleporting first verifies that a
 * Celestial Gate still stands at the recorded coordinate; a vanished gate
 * refuses the jump with a message instead of stranding the player.
 */
public class MessageRecallOps implements IMessage {

    public static final byte OP_TELEPORT = 0;
    public static final byte OP_DELETE = 1;
    public static final byte OP_TOP = 2;
    public static final byte OP_UP = 3;
    public static final byte OP_DOWN = 4;
    public static final byte OP_BOTTOM = 5;
    public static final byte OP_RENOTE = 6;

    private byte op;
    private byte index;
    private boolean pearl;
    private String note = "";

    public MessageRecallOps() {
    }

    public MessageRecallOps(byte op, int index) {
        this(op, index, false, "");
    }

    public MessageRecallOps(byte op, int index, boolean pearl) {
        this(op, index, pearl, "");
    }

    public MessageRecallOps(byte op, int index, boolean pearl, String note) {
        this.op = op;
        this.index = (byte) index;
        this.pearl = pearl;
        this.note = note == null ? "" : note;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        op = buf.readByte();
        index = buf.readByte();
        pearl = buf.readBoolean();
        note = net.minecraftforge.fml.common.network.ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(op);
        buf.writeByte(index);
        buf.writeBoolean(pearl);
        net.minecraftforge.fml.common.network.ByteBufUtils.writeUTF8String(buf, note);
    }

    public static class Handler implements IMessageHandler<MessageRecallOps, IMessage> {
        @Override
        public IMessage onMessage(MessageRecallOps message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() ->
                    handle(player, message.op, message.index & 0xFF, message.pearl, message.note));
            return null;
        }
    }

    private static void handle(EntityPlayerMP player, byte op, int index, boolean pearlMode,
                               String note) {
        Storage storage = pearlMode ? findPearl(player) : findFocus(player);
        if (storage == null || index >= storage.slots.tagCount()) {
            return;
        }
        if (op == OP_TELEPORT) {
            teleport(player, storage, storage.slots.getCompoundTagAt(index));
            return;
        }
        if (op == OP_RENOTE) {
            NBTTagCompound slot = storage.slots.getCompoundTagAt(index);
            if (note.isEmpty()) {
                slot.removeTag("Note");
            } else {
                slot.setString("Note", note);
            }
            storage.save();
            return;
        }
        if (op == OP_DELETE) {
            storage.slots.removeTag(index);
        } else if (op >= OP_TOP && op <= OP_BOTTOM && index > 0) {
            // NBTTagList has no insert; rebuild from the reordered copy.
            List<NBTTagCompound> ordered = new ArrayList<>();
            for (int i = 0; i < storage.slots.tagCount(); i++) {
                if (i != index) {
                    ordered.add(storage.slots.getCompoundTagAt(i).copy());
                }
            }
            NBTTagCompound moving = storage.slots.getCompoundTagAt(index);
            int dest;
            switch (op) {
                case OP_TOP:
                    dest = 0;
                    break;
                case OP_UP:
                    dest = index - 1;
                    break;
                case OP_DOWN:
                    dest = Math.min(index + 1, ordered.size());
                    break;
                default:
                    dest = ordered.size();
                    break;
            }
            ordered.add(dest, moving.copy());
            storage.slots = new NBTTagList();
            for (NBTTagCompound entry : ordered) {
                storage.slots.appendTag(entry);
            }
        } else {
            return;
        }
        storage.save();
    }

    /* -------------------------------------------------------------- teleport */

    /** Six primal aspects, 50 vis each, per focus jump. */
    private static final int VIS_PER_ELEMENT = 50;

    private static void teleport(EntityPlayerMP player, Storage storage, NBTTagCompound slot) {
        if (slot.isEmpty() || !slot.hasKey("Dim")) {
            return;
        }
        int dim = slot.getInteger("Dim");
        double x = slot.getDouble("X");
        double y = slot.getDouble("Y");
        double z = slot.getDouble("Z");

        // The gate has to still stand where it was recorded.
        WorldServer targetWorld = player.getServer().getWorld(dim);
        BlockPos base = new BlockPos(MathHelper.floor(x), MathHelper.floor(y),
                MathHelper.floor(z));
        if (!isGate(targetWorld, base) && !isGate(targetWorld, base.down())) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ttmisc.recall.gateLost"), true);
            return;
        }

        // Pay first: vis for the focus, one of three charges for a pearl.
        if (!storage.pay(player)) {
            return;
        }

        EntityPlayer target = player;
        if (player.dimension != dim) {
            Entity changed = player.changeDimension(dim);
            if (changed instanceof EntityPlayerMP) {
                target = (EntityPlayerMP) changed;
            } else {
                return;
            }
        }
        EntityPlayerMP mp = (EntityPlayerMP) target;
        mp.setPositionAndUpdate(x, y, z);
        mp.world.playSound(null, x, y, z, SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                SoundCategory.PLAYERS, 1.0F, 1.0F);
        mp.sendStatusMessage(new TextComponentTranslation("ttmisc.recall.success"), true);
    }

    private static boolean isGate(WorldServer world, BlockPos pos) {
        if (world == null) {
            return false;
        }
        return world.getBlockState(pos).getBlock() instanceof
                com.reborn.thaumictinkerer.blocks.BlockDevice
                && ((com.reborn.thaumictinkerer.blocks.BlockDevice)
                world.getBlockState(pos).getBlock()).getKind()
                == com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.WARP_GATE;
    }

    /* -------------------------------------------------------------- storages */

    /** One destination list plus the way to pay for and persist it. */
    private abstract static class Storage {
        NBTTagList slots;

        Storage(NBTTagList slots) {
            this.slots = slots;
        }

        abstract boolean pay(EntityPlayerMP player);

        abstract void save();
    }

    private static Storage findFocus(EntityPlayerMP player) {
        ItemStack wand = findRecallWand(player);
        if (wand.isEmpty()) {
            return null;
        }
        ItemWandCasting cast = (ItemWandCasting) wand.getItem();
        ItemStack focus = cast.getFocusItem(wand);
        if (focus.isEmpty()
                || !(focus.getItem() instanceof com.reborn.thaumictinkerer.items.foci.ItemFocusRecall)) {
            return null;
        }
        NBTTagCompound focusTag = focus.hasTagCompound()
                ? focus.getTagCompound() : new NBTTagCompound();
        NBTTagList list = focusTag.getTagList("RecallSlots", 10);
        return new Storage(list) {
            @Override
            boolean pay(EntityPlayerMP payer) {
                AspectList cost = new AspectList();
                for (Aspect primal : Aspect.getPrimalAspects()) {
                    cost.add(primal, VIS_PER_ELEMENT);
                }
                return cast.consumeAllVis(wand, payer, cost, true, false);
            }

            @Override
            void save() {
                NBTTagCompound tag = focus.hasTagCompound()
                        ? focus.getTagCompound() : new NBTTagCompound();
                tag.setTag("RecallSlots", slots);
                focus.setTagCompound(tag);
                cast.setFocus(wand, focus);
                player.inventory.markDirty();
            }
        };
    }

    private static Storage findPearl(EntityPlayerMP player) {
        ItemStack pearl = findPearlStack(player);
        if (pearl.isEmpty()) {
            return null;
        }
        List<NBTTagCompound> current =
                com.reborn.thaumictinkerer.items.ItemSkyPearl.gates(pearl);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound gate : current) {
            list.appendTag(gate);
        }
        return new Storage(list) {
            @Override
            boolean pay(EntityPlayerMP payer) {
                // A pearl burns one of its three charges; it crumbles at zero.
                com.reborn.thaumictinkerer.items.ItemSkyPearl.consumeUse(payer, pearl);
                return true;
            }

            @Override
            void save() {
                List<NBTTagCompound> gates = new ArrayList<>();
                for (int i = 0; i < slots.tagCount(); i++) {
                    gates.add(slots.getCompoundTagAt(i));
                }
                com.reborn.thaumictinkerer.items.ItemSkyPearl.writeGates(pearl, gates);
                player.inventory.markDirty();
            }
        };
    }

    private static ItemStack findPearlStack(EntityPlayerMP player) {
        ItemStack main = player.getHeldItemMainhand();
        if (!main.isEmpty() && main.getItem() instanceof com.reborn.thaumictinkerer.items.ItemSkyPearl) {
            return main;
        }
        ItemStack off = player.getHeldItem(EnumHand.OFF_HAND);
        if (!off.isEmpty() && off.getItem() instanceof com.reborn.thaumictinkerer.items.ItemSkyPearl) {
            return off;
        }
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (!stack.isEmpty()
                    && stack.getItem() instanceof com.reborn.thaumictinkerer.items.ItemSkyPearl) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * The digit hotkey also switches hotbar slots, so the wand may no longer
     * be in hand by the time the packet arrives; any inventory wand with the
     * recall focus active is accepted.
     */
    private static ItemStack findRecallWand(EntityPlayerMP player) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof ItemWandCasting)) {
                continue;
            }
            ItemStack focus = ((ItemWandCasting) stack.getItem()).getFocusItem(stack);
            if (!focus.isEmpty()
                    && focus.getItem() instanceof com.reborn.thaumictinkerer.items.foci.ItemFocusRecall) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
