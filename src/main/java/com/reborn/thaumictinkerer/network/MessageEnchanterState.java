package com.reborn.thaumictinkerer.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client: everything the enchanter screen has to draw - the selection, the
 * bill, how much of it has been paid, whether the ritual is running and whether the six
 * pillars are in place.
 */
public class MessageEnchanterState implements IMessage {

    private BlockPos pos = BlockPos.ORIGIN;
    private boolean working;
    private boolean pillarsOk;
    private int[] ids = new int[0];
    private int[] levels = new int[0];
    private final int[] current = new int[6];
    private final int[] total = new int[6];

    public MessageEnchanterState() {
    }

    public MessageEnchanterState(BlockPos pos) {
        this.pos = pos;
    }

    public MessageEnchanterState with(boolean working, boolean pillarsOk, int[] ids, int[] levels,
                                      int[] current, int[] total) {
        this.working = working;
        this.pillarsOk = pillarsOk;
        this.ids = ids == null ? new int[0] : ids;
        this.levels = levels == null ? new int[0] : levels;
        for (int i = 0; i < 6; i++) {
            this.current[i] = i < (current == null ? 0 : current.length) ? current[i] : 0;
            this.total[i] = i < (total == null ? 0 : total.length) ? total[i] : 0;
        }
        return this;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        byte flags = buf.readByte();
        working = (flags & 1) != 0;
        pillarsOk = (flags & 2) != 0;
        int count = buf.readByte();
        ids = new int[count];
        levels = new int[count];
        for (int i = 0; i < count; i++) {
            ids[i] = buf.readInt();
            levels[i] = buf.readByte();
        }
        for (int i = 0; i < 6; i++) {
            current[i] = buf.readInt();
        }
        for (int i = 0; i < 6; i++) {
            total[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeByte((working ? 1 : 0) | (pillarsOk ? 2 : 0));
        buf.writeByte(ids.length);
        for (int i = 0; i < ids.length; i++) {
            buf.writeInt(ids[i]);
            buf.writeByte(levels[i]);
        }
        for (int i = 0; i < 6; i++) {
            buf.writeInt(current[i]);
        }
        for (int i = 0; i < 6; i++) {
            buf.writeInt(total[i]);
        }
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isWorking() {
        return working;
    }

    public boolean isPillarsOk() {
        return pillarsOk;
    }

    public int[] getIds() {
        return ids;
    }

    public int[] getLevels() {
        return levels;
    }

    public int[] getCurrent() {
        return current;
    }

    public int[] getTotal() {
        return total;
    }

    public static MessageEnchanterState of(com.reborn.thaumictinkerer.tiles.TileEnchanter tile) {
        java.util.List<Integer> chosen = tile.getChosen();
        java.util.List<Integer> levels = tile.getLevels();
        int[] ids = new int[chosen.size()];
        int[] lvls = new int[levels.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = chosen.get(i);
            lvls[i] = levels.get(i);
        }
        int[] current = new int[6];
        int[] total = new int[6];
        for (int i = 0; i < 6; i++) {
            current[i] = tile.getCurrentAspects().getAmount(
                    com.reborn.thaumictinkerer.enchant.EnchantCosts.PRIMALS[i]);
            total[i] = tile.getTotalAspects().getAmount(
                    com.reborn.thaumictinkerer.enchant.EnchantCosts.PRIMALS[i]);
        }
        return new MessageEnchanterState(tile.getPos()).with(tile.isWorking(), tile.isPillarsOk(),
                ids, lvls, current, total);
    }

    public static void send(com.reborn.thaumictinkerer.tiles.TileEnchanter tile,
                            net.minecraft.entity.player.EntityPlayerMP player) {
        if (player != null) {
            ModNetwork.INSTANCE.sendTo(of(tile), player);
        }
    }

    public static class Handler implements IMessageHandler<MessageEnchanterState, IMessage> {

        @Override
        public IMessage onMessage(MessageEnchanterState message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(
                        () -> com.reborn.thaumictinkerer.client.gui.GuiOsmoticEnchanter
                                .accept(message));
            }
            return null;
        }
    }
}
