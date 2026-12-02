package com.reborn.thaumictinkerer.items.foci;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.List;

/**
 * Wand Focus: Experience Drain. Channeling converts the caster's own XP into
 * wand vis: every second it drains ten full experience levels and fills six
 * vis in every primal aspect by 10. The focus itself never consumes vis.
 *
 * <p>Channeling uses the FOREVA wand mechanism: the focus calls
 * {@code setActiveHand} on right click and the vanilla use state drives
 * {@code onUsingFocusTick} on both sides while the button is held.</p>
 */
public class ItemFocusXPDrain extends FocusBase {

    /** Experience levels drained per second of channeling. */
    private static final int LEVELS_PER_PERIOD = 10;
    /** Vis granted in every primal aspect per drained period. */
    private static final int VIS_PER_ELEMENT = 10;
    private static final List<Aspect> PRIMALS = Aspect.getPrimalAspects();

    @Override
    protected AspectList cost() {
        return new AspectList();   // the focus is free; it eats XP instead
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x80FF20;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "XPDRAIN";
    }

    @Override
    public boolean isVisCostPerTick(ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        player.setActiveHand(ItemWandCasting.getHandHoldingWand(player, wandStack));
        return wandStack;
    }

    /** One tick of channeling. Server drains XP and fills the wand; client shows particles. */
    @Override
    public void onUsingFocusTick(ItemStack wandStack, EntityPlayer player, int count) {
        channelTick(wandStack, player);
    }

    private static void channelTick(ItemStack wandStack, EntityPlayer player) {
        World world = player.world;
        if (!world.isRemote) {
            // Drain ten full levels once per second; nothing happens in between.
            if (world.getTotalWorldTime() % 20L != 0L) {
                return;
            }
            if (!removeLevels(player, LEVELS_PER_PERIOD)) {
                return;
            }
            if (wandStack.getItem() instanceof ItemWandCasting) {
                ItemWandCasting wand = (ItemWandCasting) wandStack.getItem();
                for (Aspect primal : PRIMALS) {
                    wand.addVis(wandStack, primal, VIS_PER_ELEMENT, true);
                }
            }
            return;   // server side is done; particles are client-only
        }
        world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE,
                player.posX + (world.rand.nextDouble() - 0.5D),
                player.posY + world.rand.nextDouble() * 1.6D,
                player.posZ + (world.rand.nextDouble() - 0.5D),
                0.0D, 0.1D, 0.0D);
    }

    /**
     * Drains {@code levels} whole experience levels at once (progress inside
     * the remaining level is untouched). 1.12.2's {@link EntityPlayer#addExperience}
     * mangles the bar for negative amounts, so XP is removed through the
     * total-points model instead. Returns false when the player is too poor.
     */
    private static boolean removeLevels(EntityPlayer player, int levels) {
        int newLevel = Math.max(0, player.experienceLevel - levels);
        int keep = pointsForLevel(newLevel);
        if (player.experienceTotal <= keep) {
            return false;
        }
        player.experienceLevel = newLevel;
        player.experience = 0.0F;
        player.experienceTotal = keep;
        return true;
    }

    /** XP required to advance from {@code level} to the next one (1.12 formula). */
    private static int xpBarCap(int level) {
        if (level < 16) {
            return 2 * level + 7;
        }
        if (level < 31) {
            return 5 * level - 38;
        }
        return 9 * level - 158;
    }

    /** Total points embodied by all fully-earned levels below {@code level}. */
    private static int pointsForLevel(int level) {
        int points = 0;
        for (int i = 0; i < level; i++) {
            points += xpBarCap(i);
        }
        return points;
    }
}
