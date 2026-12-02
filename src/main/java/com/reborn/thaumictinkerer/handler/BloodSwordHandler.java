package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.items.ItemMobAspect;
import com.reborn.thaumictinkerer.items.tools.ItemBloodSword;
import com.reborn.thaumictinkerer.soul.MobSoulTable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import thaumcraft.api.aspects.Aspect;

import java.util.ArrayList;
import java.util.List;

/**
 * Cursed Spirit's Blade behaviour that lives outside the item: the soul harvest drop
 * table and the "blocking turns everything into 3 magic damage" rule.
 */
public class BloodSwordHandler {

    /** Guards the recursion caused by applying the replacement damage. */
    private static boolean converting;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDrops(LivingDropsEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getTrueSource() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) source.getTrueSource();
        ItemStack held = player.getHeldItemMainhand();
        if (!(held.getItem() instanceof ItemBloodSword) || !ItemBloodSword.isActivated(held)) {
            return;
        }
        Entity killed = event.getEntity();
        if (killed instanceof net.minecraft.entity.boss.EntityWither || killed instanceof net.minecraft.entity.boss.EntityDragon) {
            return;
        }
        List<Aspect> aspects = MobSoulTable.aspectsFor(killed);
        if (aspects.isEmpty()) {
            return;
        }
        event.getDrops().clear();
        for (Aspect aspect : aspects) {
            EntityItem drop = new EntityItem(killed.world, killed.posX, killed.posY, killed.posZ,
                    ItemMobAspect.fromAspect(aspect, ItemMobAspect.NORMAL));
            drop.setPickupDelay(10);
            event.getDrops().add(drop);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttack(LivingAttackEvent event) {
        if (converting || event.getEntity().world.isRemote) {
            return;
        }
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        ItemStack active = player.getActiveItemStack();
        if (active.isEmpty() || !(active.getItem() instanceof ItemBloodSword)) {
            return;
        }
        if (!player.isActiveItemStackBlocking()) {
            return;
        }
        event.setCanceled(true);
        converting = true;
        try {
            player.attackEntityFrom(DamageSource.MAGIC, 3.0F);
        } finally {
            converting = false;
        }
    }

}
