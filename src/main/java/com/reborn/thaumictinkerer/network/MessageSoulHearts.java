package com.reborn.thaumictinkerer.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server -> client: how many soul hearts the player is carrying. */
public class MessageSoulHearts implements IMessage {

    private int hearts;

    public MessageSoulHearts() {
    }

    public MessageSoulHearts(int hearts) {
        this.hearts = hearts;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        hearts = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(Math.min(127, Math.max(0, hearts)));
    }

    public static class Handler implements IMessageHandler<MessageSoulHearts, IMessage> {

        @Override
        public IMessage onMessage(MessageSoulHearts message, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(
                    () -> com.reborn.thaumictinkerer.client.ClientSoulHearts.set(message.hearts));
            return null;
        }
    }
}
