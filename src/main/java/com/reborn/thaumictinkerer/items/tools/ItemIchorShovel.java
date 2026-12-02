package com.reborn.thaumictinkerer.items.tools;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ichorium shovel and its awakened variant: block / square (5x5 face) / column.
 *
 * <p>The column follows the player's line of sight, eight blocks in both
 * directions from the block that was hit. Any diggable block in that run is
 * removed, so dirt with grass on top digs the whole vein instead of stopping at
 * the first block that does not match.</p>
 */
public class ItemIchorShovel extends ItemSpade implements IModeTool {

    public static final Material[] SHOVEL_MATERIALS = {
            Material.GRASS, Material.GROUND, Material.SAND, Material.SNOW,
            Material.CRAFTED_SNOW, Material.CLAY
    };

    private static final String TAG_MODE = "mode";
    private static final int COLUMN_RADIUS = 8;
    private static final int AREA_RADIUS = 2;
    private final boolean awakened;

    public ItemIchorShovel(String name, boolean awakened) {
        super(IchorMaterial.ICHORIUM);
        this.awakened = awakened;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setMaxStackSize(1);
        setHarvestLevel("shovel", 4);
        if (awakened) {
            setMaxDamage(0);
        }
    }

    public boolean isAwakened() {
        return awakened;
    }

    @Override
    public int modeOf(ItemStack stack) {
        return getMode(stack);
    }

    public static int getMode(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_MODE) % 3 : 0;
    }

    public static void setMode(ItemStack stack, int mode) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger(TAG_MODE, mode % 3);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (awakened && player.isSneaking()) {
            if (!world.isRemote) {
                cycleMode(stack, player);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return super.onItemRightClick(world, player, hand);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player) {
        World world = player.world;
        if (!awakened || world.isRemote || getMode(stack) == 0) {
            return false;
        }
        if (!isDiggable(world.getBlockState(pos).getMaterial())) {
            return false;
        }
        ToolShapes.ViewDir view = ToolShapes.view(player, pos);
        if (getMode(stack) == 1) {
            ToolShapes.plane(world, pos, view.axis, AREA_RADIUS, player, stack,
                    SHOVEL_MATERIALS, null, false);
        } else {
            ToolShapes.column(world, pos, view.axis, COLUMN_RADIUS, player, stack,
                    SHOVEL_MATERIALS, null, false);
        }
        return false;
    }

    private static boolean isDiggable(Material material) {
        return ToolShapes.matches(material, SHOVEL_MATERIALS);
    }

    /** Cycles the mode and reports it; shared by sneak-right-click and the tool key. */
    public void cycleMode(ItemStack stack, EntityPlayer player) {
        if (!awakened) {
            return;
        }
        setMode(stack, (getMode(stack) + 1) % 3);
        if (!player.world.isRemote) {
            player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                    modeKey(getMode(stack))), true);
        }
    }

    /** Translation key for a mode name, shared by the tooltip and the action bar. */
    public static String modeKey(int mode) {
        return "ttmisc.mode.shovel." + Math.floorMod(mode, 3);
    }

    @SideOnly(Side.CLIENT)
    public static String modeText(int mode) {
        return net.minecraft.client.resources.I18n.format("ttmisc.tool.mode",
                net.minecraft.client.resources.I18n.format(modeKey(mode)));
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.isItemEqual(new ItemStack(ModItems.resource, 1, 4))
                || super.getIsRepairable(toRepair, repair);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        if (awakened) {
            tooltip.add(TextFormatting.LIGHT_PURPLE + modeText(getMode(stack)));
        }
    }
}
