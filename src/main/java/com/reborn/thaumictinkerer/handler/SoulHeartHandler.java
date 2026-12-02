package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.network.MessageSoulHearts;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Soul hearts from the Awakened Ichorium Sword's reaping mode.
 *
 * <p>One heart is one point of damage, up to 20; they soak incoming damage before
 * the health bar does, exactly like the 1.7.10 {@code SoulHeartHandler}.</p>
 */
public class SoulHeartHandler {

    public static final int MAX_HEARTS = 20;
    private static final String TAG = "ttrSoulHearts";

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHurt(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.getAmount() <= 0.0F) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        int hearts = getHearts(player);
        if (hearts <= 0) {
            return;
        }
        int damage = Math.max(1, (int) event.getAmount());
        int absorbed = Math.min(hearts, damage);
        setHearts(player, hearts - absorbed);
        float left = event.getAmount() - absorbed;
        if (left <= 0.0F) {
            event.setCanceled(true);
        } else {
            event.setAmount(left);
        }
        sync(player);
    }

    public static void addHeart(EntityPlayer player) {
        int current = getHearts(player);
        if (current < MAX_HEARTS) {
            setHearts(player, current + 1);
            sync(player);
        }
    }

    public static int getHearts(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        return data.hasKey(TAG) ? data.getInteger(TAG) : 0;
    }

    public static void setHearts(EntityPlayer player, int value) {
        player.getEntityData().setInteger(TAG, Math.max(0, Math.min(MAX_HEARTS, value)));
    }

    public static void sync(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            ModNetwork.INSTANCE.sendTo(new MessageSoulHearts(getHearts(player)),
                    (EntityPlayerMP) player);
        }
    }
}
