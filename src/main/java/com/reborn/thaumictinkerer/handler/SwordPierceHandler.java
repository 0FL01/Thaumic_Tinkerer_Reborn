package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.items.tools.ItemIchorSword;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The awakened sword's single-target mode ignores the target's armour points.
 *
 * <p>This is done on the incoming damage source rather than by dealing a second
 * hit, so the rest of the pipeline (resistance, absorption, enchantments) still
 * applies -- it is armour penetration, not true damage.</p>
 */
public class SwordPierceHandler {

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHurt(LivingHurtEvent event) {
        if (event.getAmount() <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        Entity attacker = source.getTrueSource();
        if (!(attacker instanceof EntityPlayer) || source.getImmediateSource() != attacker) {
            return;
        }
        EntityPlayer player = (EntityPlayer) attacker;
        ItemStack stack = player.getHeldItemMainhand();
        if (!(stack.getItem() instanceof ItemIchorSword)) {
            return;
        }
        ItemIchorSword sword = (ItemIchorSword) stack.getItem();
        if (sword.isAwakened() && ItemIchorSword.getMode(stack) == 0) {
            source.setDamageBypassesArmor();
        }
    }
}
