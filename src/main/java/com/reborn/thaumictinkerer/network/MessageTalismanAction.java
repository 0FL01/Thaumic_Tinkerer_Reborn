package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.items.baubles.ItemBaubleReborn;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Player-side actions of the XP Talisman (汇魔护身符): toggling absorption
 * (M key) and pouring its stored levels back into the player (empty hand +
 * shift + right-click air while wearing it).
 */
public class MessageTalismanAction implements IMessage {

    public static final byte OP_TOGGLE = 0;
    public static final byte OP_EXTRACT = 1;

    private byte op;

    public MessageTalismanAction() {
    }

    public MessageTalismanAction(byte op) {
        this.op = op;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        op = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(op);
    }

    public static class Handler implements IMessageHandler<MessageTalismanAction, IMessage> {
        @Override
        public IMessage onMessage(MessageTalismanAction message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() ->
                    handle(player, message.op));
            return null;
        }
    }

    private static void handle(EntityPlayerMP player, byte op) {
        ItemStack amulet = ItemBaubleReborn.findWorn(player, ItemBaubleReborn.Kind.XP);
        if (amulet.isEmpty()) {
            return;
        }
        if (op == OP_TOGGLE) {
            boolean on = !ItemBaubleReborn.enabled(amulet);
            ItemBaubleReborn.setEnabled(amulet, on);
            player.sendStatusMessage(new TextComponentTranslation(
                    on ? "ttmisc.talisman.on" : "ttmisc.talisman.off"), true);
        } else if (op == OP_EXTRACT) {
            ItemBaubleReborn.pourInto(player, amulet);
        }
    }
}
