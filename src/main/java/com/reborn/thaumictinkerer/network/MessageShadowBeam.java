package com.reborn.thaumictinkerer.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Shadow beam segment list, server -> client. Each segment is six doubles
 * (x1,y1,z1,x2,y2,z2). The client draws them for 8 seconds, then they fade.
 */
public class MessageShadowBeam implements IMessage {

    private double[] data;

    public MessageShadowBeam() {
    }

    public MessageShadowBeam(double[] data) {
        this.data = data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int count = buf.readInt();
        data = new double[count * 6];
        for (int i = 0; i < count * 6; i++) {
            data[i] = buf.readDouble();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(data.length / 6);
        for (double v : data) {
            buf.writeDouble(v);
        }
    }

    public static class Handler implements IMessageHandler<MessageShadowBeam, IMessage> {
        @Override
        public IMessage onMessage(MessageShadowBeam message, MessageContext ctx) {
            com.reborn.thaumictinkerer.client.ClientBeamRenderer.add(message.data);
            return null;
        }
    }
}
