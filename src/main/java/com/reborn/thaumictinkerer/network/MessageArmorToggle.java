package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.handler.KamiArmor;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client -> server request to flip the on/off state of one awakened piece
 * ({@code slot} 0..3 = head, chest, legs, feet) or of every worn piece at once
 * ({@code slot -1}: all on when none is on, all off otherwise).
 * The server owns the item metadata and answers with a status line.
 */
public class MessageArmorToggle implements IMessage {

    public static final int ALL = -1;

    private int slot;

    public MessageArmorToggle() {
    }

    public MessageArmorToggle(int slot) {
        this.slot = slot;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        slot = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(slot);
    }

    public static class Handler implements IMessageHandler<MessageArmorToggle, IMessage> {

        @Override
        public IMessage onMessage(MessageArmorToggle message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message.slot));
            return null;
        }

        private static void apply(EntityPlayerMP player, int slot) {
            if (slot == ALL) {
                Boolean on = KamiArmor.toggleAll(player);
                if (on == null) {
                    return;
                }
                player.sendStatusMessage(new TextComponentTranslation(
                        on ? "ttmisc.armor.all.on" : "ttmisc.armor.all.off"), true);
                return;
            }
            EntityEquipmentSlot equipmentSlot = KamiArmor.slotFor(slot);
            if (equipmentSlot == null || KamiArmor.piece(player, equipmentSlot).isEmpty()) {
                return;
            }
            boolean on = KamiArmor.toggle(player, equipmentSlot);
            player.sendStatusMessage(new TextComponentTranslation(
                    on ? "ttmisc.armor.piece.on" : "ttmisc.armor.piece.off"), true);
        }
    }
}
