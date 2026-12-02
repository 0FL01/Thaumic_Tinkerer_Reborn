package com.reborn.thaumictinkerer.items.tools;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemAxe;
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
import java.util.function.Predicate;

/**
 * Ichorium axe and its awakened variant.
 *
 * <p>Awakened modes, in order: block / range (every wood block connected to the
 * one that was hit) / cube (every wood block in the 5x5x5 box around it). Both
 * multi-block modes put the wood straight into the player's inventory instead of
 * scattering it on the ground.</p>
 */
public class ItemIchorAxe extends ItemAxe implements IModeTool {

    private static final String TAG_MODE = "mode";
    private static final int CHAIN_LIMIT = 1024;
    private static final int CUBE_RADIUS = 2;
    private final boolean awakened;

    public ItemIchorAxe(String name, boolean awakened) {
        super(IchorMaterial.ICHORIUM, 9.0F, -2.6F);
        this.awakened = awakened;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setMaxStackSize(1);
        setHarvestLevel("axe", 4);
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
        IBlockState originState = world.getBlockState(pos);
        if (originState.getMaterial() != Material.WOOD) {
            return false;
        }
        Block originBlock = originState.getBlock();
        int originMeta = originBlock.getMetaFromState(originState);
        // "Same block" as a vein miner understands it: identical block and identical variant.
        Predicate<IBlockState> sameBlock = state -> state.getBlock() == originBlock
                && state.getBlock().getMetaFromState(state) == originMeta;
        // The block that was hit is collected too, so the whole felling ends up in the inventory.
        if (!ToolShapes.tryMine(world, pos, player, stack, null, sameBlock, true)) {
            return false;
        }
        if (getMode(stack) == 1) {
            // Chain of touching blocks of exactly the same kind, like a vein miner.
            ToolShapes.chain(world, pos, CHAIN_LIMIT, player, stack, sameBlock, true);
        } else {
            ToolShapes.cube(world, pos, CUBE_RADIUS, player, stack, null, ToolShapes::isWood, true);
        }
        return true;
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
        return "ttmisc.mode.axe." + Math.floorMod(mode, 3);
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
