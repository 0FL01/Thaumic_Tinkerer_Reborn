package com.reborn.thaumictinkerer.items.tools;

import com.reborn.thaumictinkerer.Config;
import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.dim.WorldProviderBedrock;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemPickaxe;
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
 * Ichorium pickaxe and its awakened variant (bedrock mining + three modes).
 *
 * <p>Awakened modes, in order: block / area (5x5 plane) / line (ten blocks along
 * the player's line of sight). The plane and the line follow the view, so a block
 * above the player is dug upwards instead of forcing a downward column.</p>
 */
public class ItemIchorPick extends ItemPickaxe implements IModeTool {

    public static final Material[] PICK_MATERIALS = {
            Material.ROCK, Material.IRON, Material.ICE, Material.GLASS,
            Material.PISTON, Material.ANVIL
    };

    private static final String TAG_MODE = "mode";
    private static final int LINE_LENGTH = 10;
    private static final int AREA_RADIUS = 2;
    private final boolean awakened;

    public ItemIchorPick(String name, boolean awakened) {
        super(IchorMaterial.ICHORIUM);
        this.awakened = awakened;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setMaxStackSize(1);
        setHarvestLevel("pickaxe", 4);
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
    public float getDestroySpeed(ItemStack stack, IBlockState state) {
        if (state.getBlock() == Blocks.BEDROCK) {
            // Original: Float.MAX_VALUE makes bedrock break instantly.
            return awakened ? Float.MAX_VALUE : super.getDestroySpeed(stack, state);
        }
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean canHarvestBlock(IBlockState state) {
        return state.getBlock() == Blocks.BEDROCK || super.canHarvestBlock(state);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && awakened) {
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
        if (world.isRemote) {
            return false;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != Blocks.BEDROCK) {
            if (awakened && getMode(stack) > 0) {
                mineArea(world, pos, player, stack);
            }
            return false;
        }
        if (!awakened) {
            return false;
        }

        // The targeted bedrock itself never drops: the block world turns the
        // top layer (y >= 254) into a return portal, everything else is simply
        // removed. In other dimensions, bottom-of-world bedrock opens the
        // portal instead. Line/area modes then strip the connected blocks and
        // those DO drop (bedrock items included).
        if (world.provider instanceof WorldProviderBedrock && Config.enableBedrockDimension) {
            if (pos.getY() >= 254) {
                world.setBlockState(pos, ModBlocks.bedrockPortal.getDefaultState(), 3);
            } else {
                world.setBlockToAir(pos);
            }
        } else if (Config.bedrockPortalOnBedrock && Config.enableBedrockDimension
                && pos.getY() <= 6) {
            world.setBlockState(pos, ModBlocks.bedrockPortal.getDefaultState(), 3);
        } else {
            world.setBlockToAir(pos);
        }
        if (getMode(stack) > 0) {
            mineArea(world, pos, player, stack);
        }
        return true;
    }

    private static void mineArea(World world, BlockPos origin, EntityPlayer player, ItemStack stack) {
        ToolShapes.ViewDir view = ToolShapes.view(player, origin);
        if (getMode(stack) == 1) {
            // 5x5 wall in front of the player: only blocks this pickaxe would mine anyway.
            ToolShapes.plane(world, origin, view.axis, AREA_RADIUS, player, stack,
                    PICK_MATERIALS, null, false, true);
        } else {
            // A 1x1 tunnel: everything the pickaxe can harvest, whatever the material.
            ToolShapes.line(world, origin, view.axis, view.sign, LINE_LENGTH, player, stack,
                    null, null, false, true);
        }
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
        return "ttmisc.mode.pick." + Math.floorMod(mode, 3);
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
