package com.reborn.thaumictinkerer.items;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Records a mob type (source mod + entity id, e.g. {@code minecraft:cow}), including
 * whether it was a baby, so the Arcane Mob Magnet can tell a chick from a chicken.
 * NBT: {@code pattern} (namespaced id) plus {@code baby} (boolean, absent = adult).
 */
public class ItemSoulMould extends ItemBase {

    private static final String TAG_PATTERN = "pattern";
    private static final String TAG_BABY = "baby";

    public ItemSoulMould() {
        super("soul_mould");
        setMaxStackSize(1);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player,
                                            EntityLivingBase target, EnumHand hand) {
        ResourceLocation id = EntityList.getKey(target);
        if (id != null && !player.world.isRemote) {
            NBTTagCompound tag = tag(stack);
            tag.setString(TAG_PATTERN, id.toString());
            // Baby and adult are separate patterns: the magnet filters on both fields.
            tag.setBoolean(TAG_BABY, target.isChild());
            player.sendStatusMessage(new TextComponentTranslation(
                    "ttmisc.soulMould.bound", describe(id.toString())), true);
        }
        return true;
    }

    @Override
    public net.minecraft.util.ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                                       EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && stack.hasTagCompound()) {
            stack.getTagCompound().removeTag(TAG_PATTERN);
            stack.getTagCompound().removeTag(TAG_BABY);
        }
        return new net.minecraft.util.ActionResult<>(net.minecraft.util.EnumActionResult.SUCCESS, stack);
    }

    public static String getPattern(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString(TAG_PATTERN) : "";
    }

    /** True when the mould was taken from a baby (chick, lamb, calf...). */
    public static boolean isBaby(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean(TAG_BABY);
    }

    public static boolean isEmpty(ItemStack stack) {
        return getPattern(stack).isEmpty();
    }

    /** Localized creature name, e.g. 原版的牛. */
    public static String describe(String pattern) {
        return I18n.translateToLocalFormatted("ttmisc.soulMould.from", modName(pattern),
                entityName(pattern));
    }

    /** The creature's localized name; falls back to the raw id. */
    public static String entityName(String pattern) {
        String name = I18n.translateToLocal("entity." + pattern + ".name");
        if (name.startsWith("entity.")) {
            // 1.12.2 lang keys still use the legacy un-namespaced id.
            name = I18n.translateToLocal("entity."
                    + (pattern.contains(":") ? pattern.substring(pattern.indexOf(':') + 1) : pattern)
                    + ".name");
        }
        if (name.startsWith("entity.")) {
            name = pattern;
        }
        return name;
    }

    /** The owning mod's display name (原版 for minecraft:). */
    public static String modName(String pattern) {
        String modid = pattern.contains(":") ? pattern.substring(0, pattern.indexOf(':')) : "minecraft";
        if (modid.equals("minecraft")) {
            return I18n.translateToLocal("ttmisc.soulMould.vanilla");
        }
        net.minecraftforge.fml.common.ModContainer container =
                Loader.instance().getIndexedModList().get(modid);
        return container != null ? container.getName() : modid;
    }

    /**
     * Pattern match used by the Arcane Mob Magnet: same namespaced entity id and the
     * same growth stage. Legacy moulds holding a bare id ("cow") still match.
     */
    public static boolean matches(ItemStack stack, EntityLivingBase entity) {
        String pattern = getPattern(stack);
        if (pattern.isEmpty() || entity == null) {
            return false;
        }
        ResourceLocation id = EntityList.getKey(entity);
        if (id == null) {
            return false;
        }
        String namespaced = id.toString();
        boolean same = pattern.equals(namespaced)
                || (!pattern.contains(":") && pattern.equals(id.getPath()))
                || pattern.equals(EntityList.getEntityString(entity));
        return same && isBaby(stack) == entity.isChild();
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        String pattern = getPattern(stack);
        if (pattern.isEmpty()) {
            tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("ttmisc.soulMould.nonAssigned"));
            return;
        }
        tooltip.add(TextFormatting.AQUA + describe(pattern));
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocal(
                isBaby(stack) ? "ttmisc.soulMould.baby" : "ttmisc.soulMould.adult"));
    }
}
