package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

import javax.annotation.Nullable;
import java.util.List;

/** Soul aspect dropped by the Cursed Spirit's Blade. The aspect is stored in NBT. */
public class ItemMobAspect extends ItemBase {

    public static final int NORMAL = 0;
    public static final int CONDENSED = 1;
    public static final int INFUSED = 2;
    private static final String[] NAMES = {"mob_aspect", "condensed_mob_aspect", "infused_mob_aspect"};
    private static final String TAG = "aspect";
    private static final String TAG_USES = "uses";
    /** A dense aspect powers nine summonings, a normal one exactly one. */
    public static final int DENSE_USES = 9;

    public ItemMobAspect() {
        super("mob_aspect");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int meta = Math.max(0, Math.min(2, stack.getMetadata()));
        return "item." + ThaumicTinkererReborn.MODID + "." + NAMES[meta];
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            items.add(new ItemStack(this, 1, i));
        }
    }

    public static ItemStack fromAspect(Aspect aspect, int meta) {
        ItemStack stack = new ItemStack(ModItems.mobAspect, 1, meta);
        setAspect(stack, aspect);
        return stack;
    }

    public static void setAspect(ItemStack stack, Aspect aspect) {
        if (aspect == null) {
            return;
        }
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setString(TAG, aspect.getTag());
    }

    /** Remaining summonings: -1 for infused (endless), 9 for a fresh dense aspect. */
    public static int usesLeft(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getMetadata() >= INFUSED) {
            return -1;
        }
        if (stack.getMetadata() == CONDENSED) {
            return stack.hasTagCompound() && stack.getTagCompound().hasKey(TAG_USES)
                    ? stack.getTagCompound().getInteger(TAG_USES) : DENSE_USES;
        }
        return 1;
    }

    /** Spends one summoning; returns false when the stack is used up. */
    public static boolean consumeUse(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getMetadata() >= INFUSED) {
            return true;
        }
        if (stack.getMetadata() == NORMAL) {
            return false;
        }
        int left = usesLeft(stack) - 1;
        if (left <= 0) {
            return false;
        }
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger(TAG_USES, left);
        return true;
    }

    @Nullable
    /** Tint colour for the model layer, derived from the stored aspect. */
    public static int colorOf(ItemStack stack) {
        Aspect aspect = getAspect(stack);
        return aspect == null ? 0xFFFFFF : aspect.getColor();
    }

    public static Aspect getAspect(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound()) {
            return null;
        }
        return Aspect.getAspect(stack.getTagCompound().getString(TAG));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Aspect aspect = getAspect(stack);
        if (aspect != null) {
            tooltip.add(TextFormatting.GOLD + aspect.getName());
        } else {
            tooltip.add(TextFormatting.DARK_GRAY + "Empty");
        }
        int uses = usesLeft(stack);
        if (uses > 0) {
            tooltip.add(TextFormatting.GRAY + net.minecraft.client.resources.I18n.format(
                    "ttmisc.soul.uses", uses));
        } else if (uses < 0) {
            tooltip.add(TextFormatting.AQUA + net.minecraft.client.resources.I18n.format(
                    "ttmisc.soul.endless"));
        }
    }
}
