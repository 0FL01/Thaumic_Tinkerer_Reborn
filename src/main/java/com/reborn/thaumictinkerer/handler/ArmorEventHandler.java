package com.reborn.thaumictinkerer.handler;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.damagesource.DamageSourceIndirectThaumcraftEntity;
import thaumcraft.api.damagesource.DamageSourceThaumcraft;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Awakened armour effects that live outside a single item tick: damage handling,
 * flight bookkeeping, and the vis-powered kami powers of the full set.
 *
 * <p>"Kami armour" is only a name: each piece carries its own power, active as soon
 * as that piece is worn and switched on. Most powers are paid for in vis every
 * second; if the payment fails they simply do not apply for that second. The robe's
 * death ward is the exception: it is charged once per cancelled killing blow.</p>
 */
public class ArmorEventHandler {

    /* Kami power costs, in vis per payment. */
    private static final int COST_NIGHT_VISION = 5;
    /** Robes: water 100 + fire 100, charged once per cancelled killing blow. */
    private static final int COST_GUARD = 100;
    /** Leggings: air 10 + entropy 10 per second. */
    private static final int COST_MAGIC_WARD = 10;
    private static final int COST_GROWTH = 10;

    /** Length of the survivor buffs granted by the robes. */
    private static final int GUARD_SECONDS = 12;

    /** Per-crop growth chance per second, tuned to roughly a hundred times vanilla. */
    private static final float GROWTH_CHANCE = 0.4F;

    private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();
    private static final Map<UUID, State> STATE = new HashMap<>();

    private static final class State {
        boolean magicWard;
        boolean growth;
    }

    private static State state(EntityPlayer player) {
        return STATE.computeIfAbsent(player.getUniqueID(), id -> new State());
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATE.remove(event.player.getUniqueID());
        FLIGHT_GRANTED.remove(event.player.getUniqueID());
    }

    /* ------------------------------------------------------------------ ticking */

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        boolean robes = !KamiArmor.worn(player, EntityEquipmentSlot.CHEST).isEmpty();
        UUID id = player.getUniqueID();

        // Flight is a base robe power: granted while worn, revoked when taken off.
        if (robes && !player.capabilities.allowFlying) {
            player.capabilities.allowFlying = true;
            pushAbilities(player);
            FLIGHT_GRANTED.add(id);
        } else if (!robes && FLIGHT_GRANTED.remove(id) && !player.capabilities.isCreativeMode) {
            player.capabilities.allowFlying = false;
            player.capabilities.isFlying = false;
            pushAbilities(player);
        }

        if (player.world.isRemote) {
            if (!KamiArmor.worn(player, EntityEquipmentSlot.FEET).isEmpty()) {
                player.stepHeight = player.isSneaking() ? 0.5F : 1.0F;
            } else if (player.stepHeight > 0.6F) {
                player.stepHeight = 0.6F;
            }
            return;
        }

        if (player.ticksExisted % 20 == 0) {
            tickPowers(player);
        }
    }

    /** Once per second: auto-eat, then the per-piece vis powers. */
    private void tickPowers(EntityPlayer player) {
        ItemStack cowl = KamiArmor.worn(player, EntityEquipmentSlot.HEAD);
        State state = state(player);

        if (!cowl.isEmpty()) {
            autoEat(player);
        }

        // Cowl: twelve seconds of night vision every second while the light level is
        // 12 or lower.
        if (!cowl.isEmpty()
                && player.world.getLightFromNeighbors(player.getPosition()) <= 12
                && KamiVis.pay(player, COST_NIGHT_VISION, Aspect.ORDER)) {
            player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 240, 0, true, false));
        }

        // Leggings: magic ward, kept alive second by second (air 10 + entropy 10).
        state.magicWard = false;
        if (!KamiArmor.worn(player, EntityEquipmentSlot.LEGS).isEmpty()
                && KamiVis.payEach(player, COST_MAGIC_WARD, Aspect.AIR, Aspect.ENTROPY)) {
            state.magicWard = true;
            stripHarmfulEffects(player);
        }

        // Boots: 3x3 crop growth, roughly ten times the vanilla random-tick rate.
        state.growth = false;
        if (!KamiArmor.worn(player, EntityEquipmentSlot.FEET).isEmpty()
                && KamiVis.pay(player, COST_GROWTH, Aspect.EARTH)) {
            state.growth = true;
            boostCrops(player);
        }
    }

    private static void pushAbilities(EntityPlayer player) {
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            ((net.minecraft.entity.player.EntityPlayerMP) player).sendPlayerAbilities();
        }
    }

    /* ------------------------------------------------------------------ eating */

    /** Eats from the inventory whenever the player is not full. */
    private void autoEat(EntityPlayer player) {
        if (player.getFoodStats().getFoodLevel() >= 20) {
            return;
        }
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof ItemFood)) {
                continue;
            }
            ItemFood food = (ItemFood) stack.getItem();
            player.getFoodStats().addStats(food.getHealAmount(stack), food.getSaturationModifier(stack));
            player.world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 0.5F, 0.8F);
            stack.shrink(1);
            player.inventory.markDirty();
            return;
        }
    }

    /* ----------------------------------------------------------------- crop boost */

    private void boostCrops(EntityPlayer player) {
        BlockPos base = player.getPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos pos = base.add(dx, dy, dz);
                    IBlockState blockState = player.world.getBlockState(pos);
                    Block block = blockState.getBlock();
                    if (!(block instanceof IGrowable) || !whitelisted(block)) {
                        continue;
                    }
                    IGrowable growable = (IGrowable) block;
                    if (!growable.canGrow(player.world, pos, blockState, false)) {
                        continue;
                    }
                    if (player.world.rand.nextFloat() < GROWTH_CHANCE) {
                        growable.grow(player.world, player.world.rand, pos, blockState);
                    }
                }
            }
        }
    }

    /** Cache of the configurable whitelist, rebuilt whenever the config array changes. */
    private static java.util.Set<String> whitelist;
    private static String[] whitelistSource;

    /** Only blocks listed in the config are force-grown; the list is user editable. */
    private static boolean whitelisted(Block block) {
        String[] list = com.reborn.thaumictinkerer.Config.growthWhitelist;
        if (list != whitelistSource) {
            whitelistSource = list;
            whitelist = new java.util.HashSet<>();
            if (list != null) {
                for (String entry : list) {
                    if (entry != null && !entry.trim().isEmpty()) {
                        whitelist.add(entry.trim().toLowerCase(java.util.Locale.ROOT));
                    }
                }
            }
        }
        net.minecraft.util.ResourceLocation name = block.getRegistryName();
        return name != null && whitelist.contains(name.toString().toLowerCase(java.util.Locale.ROOT));
    }

    /* ------------------------------------------------------------------ potions */

    private void stripHarmfulEffects(EntityPlayer player) {
        java.util.List<PotionEffect> harmful = new java.util.ArrayList<>();
        for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getPotion().isBadEffect()) {
                harmful.add(effect);
            }
        }
        for (PotionEffect effect : harmful) {
            player.removePotionEffect(effect.getPotion());
        }
    }

    /* ------------------------------------------------------------------- damage */

    /** Robes: launched arrows, fireballs, thrown potions and the like simply miss. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onHurtProjectile(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (KamiArmor.worn(player, EntityEquipmentSlot.CHEST).isEmpty()) {
            return;
        }
        if (isProjectile(event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** Leggings, kami mode: magic damage (including Thaumcraft wand hits) is ignored. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onHurtMagic(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (KamiArmor.worn(player, EntityEquipmentSlot.LEGS).isEmpty() || !state(player).magicWard) {
            return;
        }
        if (isMagic(event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** Cowl: starvation cannot hurt a wearer, food or not. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onStarve(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (KamiArmor.worn(player, EntityEquipmentSlot.HEAD).isEmpty()) {
            return;
        }
        if (event.getSource() == DamageSource.STARVE) {
            event.setCanceled(true);
        }
    }

    /** Leggings of the Burning Mantle turn fire damage into healing. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHurtFire(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.isCanceled()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (KamiArmor.worn(player, EntityEquipmentSlot.LEGS).isEmpty()) {
            return;
        }
        if (event.getSource().isFireDamage()) {
            float amount = event.getAmount();
            event.setCanceled(true);
            player.heal(amount);
            player.extinguish();
        }
    }

    /**
     * Robes: a killing blow is cancelled, at the price of water 100 + fire 100. Health
     * is forced to 2 and the three survivor buffs are granted for 12 s. The charge is
     * paid once per cancelled blow — no upkeep, and nothing at all when the blow is
     * not lethal or cannot be paid for.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHurtLethal(LivingHurtEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || event.isCanceled()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (KamiArmor.worn(player, EntityEquipmentSlot.CHEST).isEmpty()) {
            return;
        }
        if (player.getHealth() - event.getAmount() > 0.0F) {
            return;
        }
        if (!KamiVis.payEach(player, COST_GUARD, Aspect.WATER, Aspect.FIRE)) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(2.0F);
        int duration = GUARD_SECONDS * 20;
        player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, duration, 4, true, false));
        player.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, duration, 4, true, false));
        player.addPotionEffect(new PotionEffect(MobEffects.HEALTH_BOOST, duration, 4, true, false));
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 0.8F, 1.2F);
    }

    /* -------------------------------------------------------------------- boots */

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (!KamiArmor.worn(player, EntityEquipmentSlot.FEET).isEmpty()) {
            event.setDistance(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (player.world.isRemote && !KamiArmor.worn(player, EntityEquipmentSlot.FEET).isEmpty()) {
            player.motionY += 0.3D;
        }
    }

    /* ------------------------------------------------------------------ helpers */

    private static boolean isProjectile(DamageSource source) {
        if (source.isProjectile()) {
            return true;
        }
        Entity direct = source.getImmediateSource();
        return direct instanceof IProjectile || direct instanceof EntityArrow
                || direct instanceof EntityFireball || direct instanceof EntityThrowable
                || direct instanceof EntityExpBottle;
    }

    private static boolean isMagic(DamageSource source) {
        if (source.isMagicDamage()) {
            return true;
        }
        String type = source.getDamageType();
        if ("magic".equals(type) || "indirectMagic".equals(type)) {
            return true;
        }
        if (source instanceof DamageSourceThaumcraft
                || source instanceof DamageSourceIndirectThaumcraftEntity) {
            return true;
        }
        return source.getClass().getName().startsWith("thaumcraft.");
    }
}
