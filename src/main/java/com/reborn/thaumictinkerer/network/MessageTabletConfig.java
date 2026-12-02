package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.tiles.TileTablet;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: the two switches on the Animation Tablet screen. */
public class MessageTabletConfig implements IMessage {

    private BlockPos pos = BlockPos.ORIGIN;
    private boolean leftClick;
    private boolean redstoneMode;

    public MessageTabletConfig() {
    }

    public MessageTabletConfig(BlockPos pos, boolean leftClick, boolean redstoneMode) {
        this.pos = pos;
        this.leftClick = leftClick;
        this.redstoneMode = redstoneMode;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        byte flags = buf.readByte();
        leftClick = (flags & 1) != 0;
        redstoneMode = (flags & 2) != 0;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeByte((leftClick ? 1 : 0) | (redstoneMode ? 2 : 0));
    }

    public static class Handler implements IMessageHandler<MessageTabletConfig, IMessage> {

        @Override
        public IMessage onMessage(MessageTabletConfig message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServer().addScheduledTask(() -> {
                TileEntity tile = player.world.getTileEntity(message.pos);
                if (!(tile instanceof TileTablet)
                        || !((TileTablet) tile).isUsableByPlayer(player)) {
                    return;
                }
                TileTablet tablet = (TileTablet) tile;
                tablet.leftClick = message.leftClick;
                tablet.redstoneMode = message.redstoneMode;
                tablet.markDirty();
                net.minecraft.block.state.IBlockState state = player.world.getBlockState(message.pos);
                player.world.notifyBlockUpdate(message.pos, state, state, 3);
            });
            return null;
        }
    }
}
