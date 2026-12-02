package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;
import thaumcraft.api.IVisDiscountGear;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.wands.WandCap;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.ArrayList;
import java.util.List;

/**
 * Vis bookkeeping for the kami armour powers.
 *
 * <p>Costs are paid from every vis store the player carries: both hands, the main
 * inventory and (when Baubles is installed) the bauble slots. Anything that keeps
 * vis in the vanilla Thaumcraft way — an NBT integer named after the aspect, in
 * centivis — is accepted, so wands and third-party vis trinkets both work.</p>
 *
 * <p>The cost is reduced by the sum of the armour vis discounts plus the discount
 * of the held wand's cap, capped at 100% (i.e. free).</p>
 */
public final class KamiVis {

    public static final int CENTI_PER_VIS = 100;

    private KamiVis() {
    }

    /* ------------------------------------------------------------------ sources */

    public static List<ItemStack> sources(EntityPlayer player) {
        List<ItemStack> list = new ArrayList<>();
        add(list, player.getHeldItemMainhand());
        add(list, player.getHeldItemOffhand());
        for (ItemStack stack : player.inventory.mainInventory) {
            add(list, stack);
        }
        for (ItemStack stack : player.inventory.offHandInventory) {
            add(list, stack);
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            add(list, stack);
        }
        if (Loader.isModLoaded("baubles")) {
            try {
                BaubleVisLookup.collect(player, list);
            } catch (Throwable t) {
                ThaumicTinkererReborn.LOG.debug("[TTR] bauble vis lookup unavailable: {}", t.toString());
            }
        }
        return list;
    }

    private static void add(List<ItemStack> list, ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.hasTagCompound()) {
            list.add(stack);
        }
    }

    /* -------------------------------------------------------------- read / write */

    public static int getCenti(ItemStack stack, Aspect aspect) {
        if (stack == null || stack.isEmpty() || aspect == null || !stack.hasTagCompound()) {
            return 0;
        }
        if (stack.getItem() instanceof ItemWandCasting) {
            return ItemWandCasting.getVis(stack, aspect);
        }
        NBTTagCompound tag = stack.getTagCompound();
        return tag.hasKey(aspect.getTag(), 3) ? Math.max(0, tag.getInteger(aspect.getTag())) : 0;
    }

    private static void setCenti(ItemStack stack, Aspect aspect, int amount) {
        if (stack.getItem() instanceof ItemWandCasting) {
            ItemWandCasting.addRealVis(stack, aspect, amount - ItemWandCasting.getVis(stack, aspect));
            return;
        }
        stack.getTagCompound().setInteger(aspect.getTag(), Math.max(0, amount));
    }

    public static int available(EntityPlayer player, Aspect aspect) {
        int total = 0;
        for (ItemStack stack : sources(player)) {
            total += getCenti(stack, aspect);
        }
        return total;
    }

    /* ---------------------------------------------------------------- discount */

    /** 0.0 = full price, 1.0 = free. Armour discounts plus the held wand's cap. */
    public static double discount(EntityPlayer player, Aspect aspect) {
        int percent = 0;
        for (ItemStack stack : player.inventory.armorInventory) {
            if (!stack.isEmpty() && stack.getItem() instanceof IVisDiscountGear) {
                percent += ((IVisDiscountGear) stack.getItem()).getVisDiscount(stack, player, aspect);
            }
        }
        for (ItemStack held : new ItemStack[]{player.getHeldItemMainhand(),
                player.getHeldItemOffhand()}) {
            if (!held.isEmpty() && held.getItem() instanceof ItemWandCasting) {
                WandCap cap = ItemWandCasting.getCap(held);
                if (cap != null) {
                    percent += Math.round((1.0F - cap.getBaseCostModifier()) * 100.0F);
                }
            }
        }
        return Math.min(100, Math.max(0, percent)) / 100.0D;
    }

    /* ----------------------------------------------------------------- payment */

    /**
     * Pays {@code vis} (converted to centivis, after discount) split evenly over the
     * given aspects. All-or-nothing: nothing is drained unless the full amount is
     * available.
     */
    public static boolean pay(EntityPlayer player, int vis, Aspect... aspects) {
        if (aspects == null || aspects.length == 0) {
            return true;
        }
        double multiplier = 1.0D - discount(player, aspects[0]);
        int totalCenti = (int) Math.ceil(vis * CENTI_PER_VIS * multiplier);
        if (totalCenti <= 0) {
            return true;
        }
        int share = totalCenti / aspects.length;
        int remainder = totalCenti - share * aspects.length;
        int[] need = new int[aspects.length];
        for (int i = 0; i < aspects.length; i++) {
            need[i] = share + (i == 0 ? remainder : 0);
        }
        return payCenti(player, aspects, need);
    }

    /**
     * Pays {@code visEach} for <em>every</em> given aspect (after discount), e.g.
     * 100 water plus 100 fire. All-or-nothing, same as {@link #pay}.
     */
    public static boolean payEach(EntityPlayer player, int visEach, Aspect... aspects) {
        if (aspects == null || aspects.length == 0) {
            return true;
        }
        double multiplier = 1.0D - discount(player, aspects[0]);
        int perCenti = (int) Math.ceil(visEach * CENTI_PER_VIS * multiplier);
        if (perCenti <= 0) {
            return true;
        }
        int[] need = new int[aspects.length];
        for (int i = 0; i < aspects.length; i++) {
            need[i] = perCenti;
        }
        return payCenti(player, aspects, need);
    }

    private static boolean payCenti(EntityPlayer player, Aspect[] aspects, int[] need) {
        List<ItemStack> stores = sources(player);
        for (int i = 0; i < aspects.length; i++) {
            int have = 0;
            for (ItemStack stack : stores) {
                have += getCenti(stack, aspects[i]);
            }
            if (have < need[i]) {
                return false;
            }
        }
        for (int i = 0; i < aspects.length; i++) {
            int left = need[i];
            for (ItemStack stack : stores) {
                if (left <= 0) {
                    break;
                }
                int have = getCenti(stack, aspects[i]);
                if (have <= 0) {
                    continue;
                }
                int take = Math.min(have, left);
                setCenti(stack, aspects[i], have - take);
                left -= take;
            }
        }
        return true;
    }
}
