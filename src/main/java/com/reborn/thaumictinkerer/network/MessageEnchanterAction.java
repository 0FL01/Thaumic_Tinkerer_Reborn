package com.reborn.thaumictinkerer.network;

import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import io.netty.buffer.ByteBuf;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client to server: one click in the enchanter screen. */
public class MessageEnchanterAction implements IMessage {

    public static final int ADD = 0;
    public static final int REMOVE = 1;
    public static final int LEVEL = 2;
    public static final int START = 3;
    public static final int SYNC = 4;
    public static final int CANCEL = 5;

    private BlockPos pos = BlockPos.ORIGIN;
    private int action;
    private int a;
    private int b;

    public MessageEnchanterAction() {
    }

    public MessageEnchanterAction(BlockPos pos, int action, int a, int b) {
        this.pos = pos;
        this.action = action;
        this.a = a;
        this.b = b;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        action = buf.readByte();
        a = buf.readInt();
        b = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeByte(action);
        buf.writeInt(a);
        buf.writeInt(b);
    }

    public static class Handler implements IMessageHandler<MessageEnchanterAction, IMessage> {

        @Override
        public IMessage onMessage(MessageEnchanterAction message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServer().addScheduledTask(() -> {
                TileEntity tile = player.world.getTileEntity(message.pos);
                if (!(tile instanceof TileEnchanter)
                        || !((TileEnchanter) tile).isUsableByPlayer(player)) {
                    return;
                }
                TileEnchanter enchanter = (TileEnchanter) tile;
                switch (message.action) {
                    case CANCEL:
                        enchanter.cancel();
                        break;
                    case START:
                        enchanter.start();
                        break;
                    case REMOVE:
                        enchanter.removeChosen(message.a);
                        break;
                    case LEVEL:
                        enchanter.bumpLevel(message.a, message.b);
                        break;
                    case ADD:
                        Enchantment enchantment = Enchantment.getEnchantmentByID(message.a);
                        if (enchantment != null) {
                            enchanter.addChosen(enchantment);
                        }
                        break;
                    default:
                        break;
                }
                MessageEnchanterState.send(enchanter, player);
            });
            return null;
        }
    }
}
