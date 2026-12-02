package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.tiles.TileDevice;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Client to server: magnet tuning screen. Ops: 0 = apply config (ranges,
 * suction, age filter, black/white list, mob filter sets); 1 = show the working
 * box; 2 = toggle run state.
 */
public class MessageMagnetConfig implements IMessage {

    public static final int OP_CONFIG = 0;
    public static final int OP_SHOW_AREA = 1;
    public static final int OP_TOGGLE = 2;
    /** Mob magnet: toggles the 吸取全部 switch. */
    public static final int OP_MOB_ALL = 3;

    private BlockPos pos = BlockPos.ORIGIN;
    private int op;
    private int rangeX, rangeY, rangeZ, suction, ageFilter;
    private boolean blacklist;
    private boolean noItemFilter;
    private Set<String> mobAttract = new LinkedHashSet<>();
    private Set<String> mobRepel = new LinkedHashSet<>();

    public MessageMagnetConfig() {
    }

    public MessageMagnetConfig(BlockPos pos) {
        this.pos = pos;
        this.op = OP_CONFIG;
    }

    public MessageMagnetConfig(BlockPos pos, int op) {
        this.pos = pos;
        this.op = op;
    }

    public MessageMagnetConfig(BlockPos pos, int rx, int ry, int rz, int suck, int age,
                               boolean black, boolean noFilter,
                               Set<String> attract, Set<String> repel) {
        this.pos = pos;
        this.op = OP_CONFIG;
        this.rangeX = rx;
        this.rangeY = ry;
        this.rangeZ = rz;
        this.suction = suck;
        this.ageFilter = age;
        this.blacklist = black;
        this.noItemFilter = noFilter;
        this.mobAttract = new LinkedHashSet<>(attract);
        this.mobRepel = new LinkedHashSet<>(repel);
    }

    public static MessageMagnetConfig config(BlockPos pos, TileDevice tile) {
        MessageMagnetConfig m = new MessageMagnetConfig(pos, OP_CONFIG);
        m.rangeX = tile.getRangeX();
        m.rangeY = tile.getRangeY();
        m.rangeZ = tile.getRangeZ();
        m.suction = tile.getSuction();
        m.ageFilter = tile.getAgeFilter();
        m.blacklist = tile.isBlacklist();
        m.mobAttract = new LinkedHashSet<>(tile.getMobAttract());
        m.mobRepel = new LinkedHashSet<>(tile.getMobRepel());
        return m;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        op = buf.readByte();
        if (op == OP_CONFIG) {
            rangeX = buf.readByte();
            rangeY = buf.readByte();
            rangeZ = buf.readByte();
            suction = buf.readByte();
            ageFilter = buf.readByte();
            byte flags = buf.readByte();
            blacklist = (flags & 1) != 0;
            noItemFilter = (flags & 2) != 0;
            mobAttract = readStrings(buf);
            mobRepel = readStrings(buf);
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeByte(op);
        if (op == OP_CONFIG) {
            buf.writeByte(rangeX);
            buf.writeByte(rangeY);
            buf.writeByte(rangeZ);
            buf.writeByte(suction);
            buf.writeByte(ageFilter);
            buf.writeByte((blacklist ? 1 : 0) | (noItemFilter ? 2 : 0));
            writeStrings(buf, mobAttract);
            writeStrings(buf, mobRepel);
        }
    }

    private static Set<String> readStrings(ByteBuf buf) {
        Set<String> out = new LinkedHashSet<>();
        int n = buf.readShort();
        for (int i = 0; i < n; i++) {
            int len = buf.readByte();
            byte[] data = new byte[len];
            buf.readBytes(data);
            out.add(new String(data, StandardCharsets.UTF_8));
        }
        return out;
    }

    private static void writeStrings(ByteBuf buf, Set<String> strings) {
        buf.writeShort(Math.min(strings.size(), 255));
        int written = 0;
        for (String s : strings) {
            if (written++ >= 255) {
                break;
            }
            byte[] data = s.getBytes(StandardCharsets.UTF_8);
            buf.writeByte(Math.min(data.length, 60));
            buf.writeBytes(data, 0, Math.min(data.length, 60));
        }
    }

    public static class Handler implements IMessageHandler<MessageMagnetConfig, IMessage> {

        @Override
        public IMessage onMessage(MessageMagnetConfig message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServer().addScheduledTask(() -> {
                TileEntity tile = player.world.getTileEntity(message.pos);
                if (!(tile instanceof TileDevice)
                        || player.getDistanceSq(message.pos) > 64.0D) {
                    return;
                }
                TileDevice magnet = (TileDevice) tile;
                switch (message.op) {
                    case OP_CONFIG:
                        magnet.setMagnetConfig(message.rangeX, message.rangeY, message.rangeZ,
                                message.suction, message.ageFilter, message.blacklist,
                                message.noItemFilter);
                        magnet.setMobFilter(message.mobAttract, message.mobRepel);
                        break;
                    case OP_TOGGLE:
                        magnet.toggleActive();
                        break;
                    case OP_MOB_ALL:
                        magnet.setMobFilterAll(!magnet.isMobFilterAll());
                        break;
                    default:
                        break;
                }
            });
            return null;
        }
    }
}
