package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.items.baubles.ItemBaubleReborn;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The cat amulet's effect lives here.
 *
 * <p>1.7.10 rewrote the AI task list of nearby mobs (player-targeting replaced by a
 * harmless class, ocelot-avoidance pointed at the player). Those fields are private
 * finals in 1.12 and would need name-based reflection, which breaks under SRG names,
 * so the same outcome is produced with events: mobs cannot take the wearer as their
 * target, and creepers are kept in the "about to blow" state without ever exploding
 * while being nudged away.</p>
 */
public class BaubleEventHandler {

    /** How often the creeper is steered away, in ticks. */
    private static final int SHOO_INTERVAL = 20;
    private static final double SHOO_DISTANCE = 6.0D;

    /** Ocelots that already carry the follow task, so it is only installed once. */
    private static final Set<EntityOcelot> INSTALLED =
            Collections.newSetFromMap(new WeakHashMap<>());

    /* --------------------------------------------------------------- targeting */

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onSetAttackTarget(LivingSetAttackTargetEvent event) {
        EntityLivingBase target = event.getTarget();
        EntityLivingBase attacker = event.getEntityLiving();
        if (!(target instanceof EntityPlayer) || attacker == null || attacker == target) {
            return;
        }
        if (!(attacker instanceof EntityMob)) {
            return;
        }
        if (!wearsCatAmulet((EntityPlayer) target)) {
            return;
        }
        if (event.isCancelable()) {
            event.setCanceled(true);
        }
        ((EntityMob) attacker).setAttackTarget(null);
    }

    /* ------------------------------------------------------------------ creepers */

    @SubscribeEvent
    public void onCreeperTick(LivingEvent.LivingUpdateEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityCreeper) || entity.world.isRemote || entity.isDead) {
            return;
        }
        EntityCreeper creeper = (EntityCreeper) entity;
        EntityPlayer wearer = nearestWearer(creeper, ItemBaubleReborn.CAT_RANGE);
        if (wearer == null) {
            return;
        }
        // Stays swollen just short of the fuse, so it never explodes.
        creeper.setCreeperState(2);
        creeper.setAttackTarget(null);
        if (creeper.ticksExisted % SHOO_INTERVAL == 0) {
            shoo(creeper, wearer);
        }
    }

    /** Sends the creeper walking away from the wearer (the original fled-AI effect). */
    private static void shoo(EntityCreeper creeper, EntityPlayer wearer) {
        double dx = creeper.posX - wearer.posX;
        double dz = creeper.posZ - wearer.posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4D) {
            dx = 1.0D;
            dz = 0.0D;
            length = 1.0D;
        }
        double x = creeper.posX + dx / length * SHOO_DISTANCE;
        double z = creeper.posZ + dz / length * SHOO_DISTANCE;
        creeper.getNavigator().tryMoveToXYZ(x, creeper.posY, z, 1.0D);
    }

    /* ------------------------------------------------------------------ ocelots */

    @SubscribeEvent
    public void onOcelotTick(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityOcelot) || event.getEntity().world.isRemote) {
            return;
        }
        EntityOcelot ocelot = (EntityOcelot) event.getEntity();
        if (ocelot.isDead || ocelot.isTamed()) {
            return;
        }
        if (!INSTALLED.add(ocelot)) {
            return;
        }
        // Priority 2 keeps the movement mutex away from the vanilla "flee from players"
        // task at priority 3, so a nearby wearer can pull the ocelot in.
        ocelot.tasks.addTask(2, new AIFollowCatAmulet(ocelot));
    }

    /* ------------------------------------------------------- worn amulet upkeep */

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) {
            return;
        }
        EntityPlayer player = event.player;
        if (player.ticksExisted % 20 != 0 || !wearsCatAmulet(player)) {
            return;
        }
        // Drop targets that were acquired before the amulet was put on.
        World world = player.world;
        for (EntityMob mob : world.getEntitiesWithinAABB(EntityMob.class,
                player.getEntityBoundingBox().grow(ItemBaubleReborn.CAT_RANGE))) {
            if (mob.getAttackTarget() == player) {
                mob.setAttackTarget(null);
            }
        }
    }

    /* ------------------------------------------------------------------ helpers */

    /** Any living player within {@code range} that carries the cat amulet. */
    private static EntityPlayer nearestWearer(Entity entity, double range) {
        EntityPlayer best = null;
        double bestDistance = Double.MAX_VALUE;
        for (EntityPlayer player : entity.world.playerEntities) {
            if (!wearsCatAmulet(player)) {
                continue;
            }
            double distance = player.getDistanceSq(entity);
            if (distance <= range * range && distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static boolean wearsCatAmulet(EntityPlayer player) {
        if (!Loader.isModLoaded("baubles")) {
            return false;
        }
        try {
            IInventory inv = baubles.api.BaublesApi.getBaubles(player);
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (!stack.isEmpty() && stack.getItem() instanceof ItemBaubleReborn
                        && ((ItemBaubleReborn) stack.getItem()).getKind()
                        == ItemBaubleReborn.Kind.CAT) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // Baubles present but the API shape differs; treat as not worn.
        }
        return false;
    }

    /**
     * XP Talisman: wearing it and right-clicking with a glass bottle (air or
     * block use) burns ten whole levels and turns the bottle into an
     * experience bottle. Insufficient levels: nothing happens.
     */
    @SubscribeEvent
    public void onGlassBottleUse(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        tryConvert(event);
    }

    @SubscribeEvent
    public void onGlassBottleUseBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        tryConvert(event);
    }

    private void tryConvert(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        if (event.getWorld().isRemote || !(event.getEntityPlayer() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (player.isSneaking()) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || held.getItem() != net.minecraft.init.Items.GLASS_BOTTLE) {
            return;
        }
        ItemStack amulet = ItemBaubleReborn.findWorn(player, ItemBaubleReborn.Kind.XP);
        if (amulet.isEmpty()) {
            return;
        }
        if (event.isCanceled()) {
            return;
        }
        ItemBaubleReborn.convertBottle(player, amulet, held);
        if (held.getCount() <= 0) {
            event.getEntityPlayer().setHeldItem(event.getHand(), ItemStack.EMPTY);
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.util.EnumActionResult.SUCCESS);
    }

    /**
     * XP Talisman carriers out-pull ordinary players: any experience orb within
     * the amulet's sixteen-block reach is retargeted onto the carrier (vanilla
     * orbs simply chase whoever is nearest). Reflection, because the field is
     * private and SRG-named at runtime.
     */
    @SubscribeEvent
    public void onXpCarrierTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END
                || event.player.world.isRemote
                || !(event.player instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = event.player;
        if (player.ticksExisted % 2 != 0) {
            return;
        }
        if (ItemBaubleReborn.findWorn(player, ItemBaubleReborn.Kind.XP).isEmpty()) {
            return;
        }
        net.minecraft.util.math.AxisAlignedBB box =
                player.getEntityBoundingBox().grow(ItemBaubleReborn.XP_RANGE);
        for (net.minecraft.entity.item.EntityXPOrb orb :
                player.world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityXPOrb.class, box)) {
            if (!orb.isDead) {
                retargetOrb(orb, player);
            }
        }
    }

    private static final java.lang.reflect.Field ORB_TARGET = findOrbTargetField();

    private static java.lang.reflect.Field findOrbTargetField() {
        for (String name : new String[] {"field_80001_f", "closestPlayer"}) {
            try {
                java.lang.reflect.Field field =
                        net.minecraft.entity.item.EntityXPOrb.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (Throwable ignored) {
                // try the next name
            }
        }
        return null;
    }

    private static void retargetOrb(net.minecraft.entity.item.EntityXPOrb orb, EntityPlayer player) {
        if (ORB_TARGET == null) {
            return;
        }
        try {
            ORB_TARGET.set(orb, player);
        } catch (Throwable ignored) {
        }
    }
}
