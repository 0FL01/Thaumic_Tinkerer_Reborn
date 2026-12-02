package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * Wand Focus: Mending. One-shot cast, effect picked by the crosshair:
 * air heals the caster 5 hearts, another player heals 4 hearts to them and
 * 2 hearts to the caster, any other living creature gains Regeneration V
 * for 2 seconds. EARTH 3 + WATER 3 vis per cast.
 */
public class ItemFocusHeal extends FocusBase {

    private static final AspectList COST = new AspectList().add(Aspect.EARTH, 3).add(Aspect.WATER, 3);

    private static final float SELF_HEAL = 10.0F;      // 5 hearts
    private static final float TARGET_HEAL = 8.0F;     // 4 hearts
    private static final float CASTER_SHARE = 4.0F;    // 2 hearts
    private static final int REGEN_V_DURATION = 40;    // 2 seconds at amplifier 4

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0xFD00D6;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "HEAL";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       net.minecraft.util.math.RayTraceResult hit) {
        if (!consume(wandStack, player, COST, true)) {
            return wandStack;
        }
        if (!world.isRemote) {
            Entity target = raycastEntity(player, 16.0D);
            if (target instanceof EntityPlayer) {
                // Heal a fellow player; the caster receives a share.
                EntityPlayer other = (EntityPlayer) target;
                other.heal(TARGET_HEAL);
                player.heal(CASTER_SHARE);
            } else if (target instanceof EntityLivingBase) {
                // Non-player creature: Regeneration V for 2 s.
                ((EntityLivingBase) target).addPotionEffect(
                        new PotionEffect(MobEffects.REGENERATION, REGEN_V_DURATION, 4));
            } else {
                // Aimed at air: mend the caster themselves.
                player.heal(SELF_HEAL);
            }
            Entity fxTarget = target != null ? target : player;
            for (int i = 0; i < 12; i++) {
                world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY,
                        fxTarget.posX + (world.rand.nextDouble() - 0.5D) * fxTarget.width * 1.6D,
                        fxTarget.posY + world.rand.nextDouble() * fxTarget.height,
                        fxTarget.posZ + (world.rand.nextDouble() - 0.5D) * fxTarget.width * 1.6D,
                        0.0D, 0.05D, 0.0D);
            }
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_NOTE_CHIME, SoundCategory.PLAYERS, 1.0F, 1.6F);
        }
        return wandStack;
    }
}
