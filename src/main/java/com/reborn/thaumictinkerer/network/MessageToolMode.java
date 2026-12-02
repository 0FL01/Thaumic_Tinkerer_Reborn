package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.items.tools.ToolMode;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Sent by the "switch tool mode" key. The server owns the mode NBT, so the request
 * is empty and the server does the work.
 */
public class MessageToolMode implements IMessage {

    public MessageToolMode() {
    }

    @Override
    public void fromBytes(ByteBuf buf) {
    }

    @Override
    public void toBytes(ByteBuf buf) {
    }

    public static class Handler implements IMessageHandler<MessageToolMode, IMessage> {

        @Override
        public IMessage onMessage(MessageToolMode message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServer().addScheduledTask(() -> {
                if (!ToolMode.cycle(player, EnumHand.MAIN_HAND)) {
                    ToolMode.cycle(player, EnumHand.OFF_HAND);
                }
            });
            return null;
        }
    }
}
