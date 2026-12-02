package com.reborn.thaumictinkerer.enchantment;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/** Runtime behaviour for the fourteen Thaumic Tinkerer enchantments. */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ModEnchantmentHandler {

    private static final String TAG_LAST_TARGET = "TTEnchantLastTarget";
    private static final String TAG_SUCCESSIVE = "TTEnchantSuccessiveStrike";
    private static final String TAG_TUNNEL_DIR = "TTEnchantTunnelDir";
    private static final String TAG_GROUP_COUNT = "TTEnchantGroupCount";

    /** Efficiency XII bonus: level * level + 1. */
    private static final float EFFICIENCY_XII = 145.0F;

    private static final Random RAND = new Random();

    /** Per-player record of the swing currently being processed. */
    private static final Map<java.util.UUID, Swing> SWINGS = new HashMap<>();

    /** Fractional bow-charge accumulator, so Quick Draw adds exactly 10% speed per level. */
    private static final Map<EntityPlayer, Double> QUICK_DRAW_ACC = new WeakHashMap<>();

    private ModEnchantmentHandler() {
    }

    /** The primary target of a player's swing, plus the Dispersed Strikes multiplier. */
    private static final class Swing {
        final int targetId;
        final long tick;
        final float groupMultiplier;

        Swing(int targetId, long tick, float groupMultiplier) {
            this.targetId = targetId;
            this.tick = tick;
            this.groupMultiplier = groupMultiplier;
        }
    }

    /* ---------------------------------------------------------------- combat */

    /**
     * Called once per player swing, before any damage happens. Detects swings that
     * hit several targets (for Dispersed Strikes) and records the primary target so
     * sweep splash damage can be told apart from the main hit.
     */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote) {
            return;
        }
        ItemStack tool = player.getHeldItemMainhand();

        // Tunnel: remember the digging direction of the last block broken.
        if (!tool.isEmpty() && level(ModEnchantments.tunnel, tool) > 0) {
            tagOf(tool).setFloat(TAG_TUNNEL_DIR, player.rotationYaw);
        }

        float groupMultiplier = 0.0F;
        if (!tool.isEmpty() && level(ModEnchantments.dispersedStrikes, tool) > 0) {
            List<EntityLivingBase> nearby = player.world.getEntitiesWithinAABB(EntityLivingBase.class,
                    event.getTarget().getEntityBoundingBox().grow(1.0D, 0.25D, 1.0D));
            boolean group = false;
            for (EntityLivingBase other : nearby) {
                if (other != player && other != event.getTarget()) {
                    group = true;
                    break;
                }
            }
            if (group) {
                int count = player.getEntityData().getInteger(TAG_GROUP_COUNT) + 1;
                player.getEntityData().setInteger(TAG_GROUP_COUNT, count);
                // First group hit x3, then x4, then x5, capped.
                groupMultiplier = Math.min(5.0F, 2.0F + count);
            } else {
                player.getEntityData().setInteger(TAG_GROUP_COUNT, 0);
            }
        } else {
            player.getEntityData().setInteger(TAG_GROUP_COUNT, 0);
        }

        SWINGS.put(player.getUniqueID(), new Swing(event.getTarget().getEntityId(),
                player.world.getTotalWorldTime(), groupMultiplier));
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        Entity trueSource = event.getSource().getTrueSource();
        if (!(trueSource instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase attacker = (EntityLivingBase) trueSource;
        ItemStack held = attacker.getHeldItemMainhand();

        Swing swing = attacker instanceof EntityPlayer
                ? SWINGS.get(attacker.getUniqueID()) : null;
        boolean fresh = swing != null && swing.tick == attacker.world.getTotalWorldTime();

        // Sweep splash damage on bystanders carries no enchantment effects at all.
        if (fresh && event.getEntityLiving().getEntityId() != swing.targetId) {
            return;
        }

        float amount = event.getAmount();

        // Pounce: extra damage while airborne (no block right under the player).
        if (attacker instanceof EntityPlayer) {
            int pounce = level(ModEnchantments.pounce, attacker.getItemStackFromSlot(
                    net.minecraft.inventory.EntityEquipmentSlot.LEGS));
            if (pounce > 0 && attacker.world.isAirBlock(attacker.getPosition().down())) {
                amount *= 1.0F + 0.25F * pounce;
            }
        }

        // Final strike: level * 10% chance of tenfold damage.
        int finalStrike = level(ModEnchantments.finalStrike, held);
        if (finalStrike > 0 && RAND.nextInt(100) < finalStrike * 10) {
            amount *= 10.0F;
        }

        // Valiance: the lower the health, the higher the damage (x20 at half a heart).
        int valiance = level(ModEnchantments.valiance, held);
        if (valiance > 0) {
            float hp = attacker.getHealth();
            float mult = hp <= 1.0F ? 20.0F : (hp <= 2.0F ? 18.0F : Math.max(1.0F, 20.0F - hp));
            amount *= mult;
        }

        // Focused strikes: single-target hits start at x5 and decay by 1 per consecutive hit.
        int focused = level(ModEnchantments.focusedStrikes, held);
        if (focused > 0) {
            NBTTagCompound tag = tagOf(held);
            int targetId = event.getEntityLiving().getEntityId();
            int successive = tag.getInteger(TAG_LAST_TARGET) == targetId
                    ? tag.getInteger(TAG_SUCCESSIVE) + 1 : 0;
            tag.setInteger(TAG_SUCCESSIVE, successive);
            tag.setInteger(TAG_LAST_TARGET, targetId);
            amount *= Math.max(1.0F, 5.0F - successive);
        }

        // Dispersed strikes: group hits are boosted by the multiplier from the swing.
        if (fresh && swing.groupMultiplier > 1.0F) {
            amount *= swing.groupMultiplier;
        }

        // Vampirism: heal the attacker for ten health points per hit.
        int vampirism = level(ModEnchantments.vampirism, held);
        if (vampirism > 0) {
            attacker.heal(10.0F);
            attacker.world.playSound(null, attacker.getPosition(), SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                    SoundCategory.PLAYERS, 0.6F, 1.0F);
        }

        event.setAmount(amount);
    }

    /* ------------------------------------------------------------- movement */

    /** Slow fall: kicks in the moment the player starts falling; sneaking disables it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;

        int slowFall = armorLevel(ModEnchantments.slowFall, player);
        if (slowFall > 0 && !player.isSneaking() && player.motionY < -0.0784D) {
            player.motionY /= 1.0D + slowFall * 0.33D;
            player.fallDistance = Math.max(0.0F, player.fallDistance - slowFall / 3.0F);
            if (!player.world.isRemote) {
                double x = player.posX;
                double y = player.posY - 1.0D;
                double z = player.posZ;
                player.world.spawnParticle(EnumParticleTypes.CLOUD, x - 0.25D, y, z - 0.25D,
                        -player.motionX, -player.motionY, -player.motionZ);
                player.world.spawnParticle(EnumParticleTypes.CLOUD, x + 0.25D, y, z + 0.25D,
                        -player.motionX, -player.motionY, -player.motionZ);
                player.world.spawnParticle(EnumParticleTypes.CLOUD, x - 0.25D, y, z + 0.25D,
                        -player.motionX, -player.motionY, -player.motionZ);
                player.world.spawnParticle(EnumParticleTypes.CLOUD, x + 0.25D, y, z - 0.25D,
                        -player.motionX, -player.motionY, -player.motionZ);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityPlayer) || entity.isSneaking()) {
            return;
        }
        int boost = armorLevel(ModEnchantments.ascentBoost, (EntityPlayer) entity);
        if (boost >= 1) {
            // One extra block of jump height per level (vanilla jump: 0.42 -> 1.2522 blocks).
            entity.motionY = 0.42D * Math.sqrt((1 + boost) / 1.2522D);
            entity.velocityChanged = true;
        }
    }

    /**
     * Shockwave: on landing, everyone nearby takes the same fall damage the wearer
     * is about to take. If that damage is zero (creative flight, god armour, ...)
     * no shockwave is released.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFall(LivingFallEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        int shockwave = level(ModEnchantments.shockwave, player.getItemStackFromSlot(
                net.minecraft.inventory.EntityEquipmentSlot.FEET));
        if (shockwave <= 0 || event.getDistance() <= 3.0F) {
            return;
        }
        if (player.capabilities.disableDamage || player.isEntityInvulnerable(DamageSource.FALL)) {
            return;
        }
        float damage = event.getDistance() - 3.0F;
        int modifier = EnchantmentHelper.getEnchantmentModifierDamage(
                player.getArmorInventoryList(), DamageSource.FALL);
        if (modifier > 0) {
            damage *= Math.max(0.0F, 1.0F - modifier / 25.0F);
        }
        if (damage <= 0.0F) {
            return;
        }
        AxisAlignedBB box = new AxisAlignedBB(player.getPosition()).grow(10.0D);
        List<EntityLivingBase> targets = player.world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (EntityLivingBase target : targets) {
            if (target != player) {
                target.attackEntityFrom(DamageSource.FALL, damage);
            }
        }
        if (!player.world.isRemote) {
            player.world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE,
                    player.posX, player.posY, player.posZ, 0.0D, 0.0D, 0.0D);
        }
    }

    /* -------------------------------------------------------------- digging */

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        ItemStack tool = event.getPlayer().getHeldItemMainhand();
        if (tool.isEmpty()) {
            return;
        }
        if (level(ModEnchantments.tunnel, tool) > 0) {
            tagOf(tool).setFloat(TAG_TUNNEL_DIR, event.getPlayer().rotationYaw);
        }
        // Desintegrate: durability wears out twice as fast (one extra point per block).
        if (level(ModEnchantments.desintegrate, tool) > 0) {
            tool.damageItem(1, event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        EntityPlayer player = event.getEntityPlayer();
        ItemStack tool = player.getHeldItemMainhand();
        if (tool.isEmpty()) {
            return;
        }
        float speed = event.getNewSpeed();
        float hardness = event.getState().getBlockHardness(player.world, event.getPos());

        // Shatter: +10% dig speed per level on very hard blocks, slightly slower otherwise.
        int shatter = level(ModEnchantments.shatter, tool);
        if (shatter > 0) {
            speed *= hardness > 20.0F ? 1.0F + 0.1F * shatter : 0.8F;
        }

        // Tunnel: digging in a straight line is faster.
        int tunnel = level(ModEnchantments.tunnel, tool);
        if (tunnel > 0 && tool.hasTagCompound() && tool.getTagCompound().hasKey(TAG_TUNNEL_DIR)) {
            float last = tool.getTagCompound().getFloat(TAG_TUNNEL_DIR);
            float diff = Math.abs(last - player.rotationYaw);
            speed *= diff < 50.0F ? 1.0F + 0.2F * tunnel : 0.3F;
        }

        int flamingTouch = level(ModEnchantments.autoSmelt, tool);
        int desintegrate = level(ModEnchantments.desintegrate, tool);

        // Flaming Touch: efficiency-XII wood chopping, everything else is impossible.
        if (flamingTouch > 0) {
            if (event.getState().getMaterial() == Material.WOOD) {
                speed += EFFICIENCY_XII;
            } else {
                event.setCanceled(true);
                return;
            }
        }

        // Desintegrate: soft material (dirt, stone, netherrack, ...) breaks instantly;
        // everything else digs at a quarter speed. Unbreakable blocks stay unbreakable.
        if (desintegrate > 0) {
            if (hardness >= 0.0F && hardness <= 1.5F) {
                speed = Float.MAX_VALUE;
            } else if (hardness >= 0.0F) {
                speed *= 0.25F;
            }
        }

        event.setNewSpeed(speed);
    }

    /* ----------------------------------------------------------------- bow */

    /** Quick Draw: +10% bow charge speed per level, tracked with a fractional accumulator. */
    @SubscribeEvent
    public static void onUseStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntityLiving() instanceof EntityPlayer) {
            QUICK_DRAW_ACC.put((EntityPlayer) event.getEntityLiving(), 0.0D);
        }
    }

    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityPlayer)) {
            return;
        }
        ItemStack using = event.getItem();
        if (using.isEmpty() || !(using.getItem() instanceof ItemBow)) {
            return;
        }
        int quickDraw = level(ModEnchantments.quickDraw, using);
        if (quickDraw <= 0) {
            return;
        }
        double acc = (QUICK_DRAW_ACC.containsKey(entity)
                ? QUICK_DRAW_ACC.get(entity) : 0.0D) + 0.1D * quickDraw;
        int extra = (int) acc;
        QUICK_DRAW_ACC.put((EntityPlayer) entity, acc - extra);
        if (extra > 0) {
            int remaining = event.getDuration();
            if (remaining > 1) {
                event.setDuration(Math.max(1, remaining - extra));
            }
        }
    }

    /* ------------------------------------------------------------- helpers */

    private static int level(Enchantment enchantment, ItemStack stack) {
        if (enchantment == null || stack.isEmpty()) {
            return 0;
        }
        return EnchantmentHelper.getEnchantmentLevel(enchantment, stack);
    }

    private static int armorLevel(Enchantment enchantment, EntityPlayer player) {
        int total = 0;
        for (ItemStack stack : player.getArmorInventoryList()) {
            total += level(enchantment, stack);
        }
        return total;
    }

    private static NBTTagCompound tagOf(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }
}
