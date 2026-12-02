package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.client.gui.GuiRecall;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Celestial Pearl (仙域珍珠). Right-clicking a Celestial Gate records the
 * gate's coordinate into the pearl -- up to {@value #MAX_GATES} gates per
 * pearl. Right-clicking the air opens the pearl's coordinate book, where one
 * entry can be selected and teleported to, deleted or reordered. Every
 * teleport uses up one charge; after {@value #MAX_USES} charges the pearl
 * crumbles away.
 */
public class ItemSkyPearl extends ItemBase {

    public static final int MAX_GATES = 10;
    public static final int MAX_USES = 3;

    public static final String TAG_GATES = "Gates";
    public static final String TAG_USES = "Uses";

    public ItemSkyPearl() {
        super("sky_pearl");
        setMaxStackSize(1);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    /** Right-click on a Celestial Gate: record its coordinate. */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos,
                                      EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (!(world.getBlockState(pos).getBlock() instanceof BlockDevice)
                || ((BlockDevice) world.getBlockState(pos).getBlock()).getKind()
                != BlockDevice.Kind.WARP_GATE) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            String result = recordGate(stack, pos, player.dimension);
            player.sendStatusMessage(new TextComponentTranslation(result,
                    countGates(stack), MAX_GATES), true);
            world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                    SoundCategory.PLAYERS, 0.4F, result.equals("ttmisc.skyPearl.bound") ? 1.0F : 0.6F);
        }
        return EnumActionResult.SUCCESS;
    }

    /** Right-click in the air: open the coordinate book of this pearl. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) {
            com.reborn.thaumictinkerer.proxy.ClientProxy.openPearlBook(hand);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    /**
     * Records one gate. Returns the lang key of the result message:
     * bound, duplicate or full.
     */
    public static String recordGate(ItemStack stack, BlockPos pos, int dim) {
        List<NBTTagCompound> gates = gates(stack);
        for (NBTTagCompound gate : gates) {
            if (gate.getInteger("Dim") == dim && gate.getInteger("X") == pos.getX()
                    && gate.getInteger("Y") == pos.getY() && gate.getInteger("Z") == pos.getZ()) {
                return "ttmisc.skyPearl.duplicate";
            }
        }
        if (gates.size() >= MAX_GATES) {
            return "ttmisc.skyPearl.full";
        }
        NBTTagCompound gate = new NBTTagCompound();
        gate.setInteger("Dim", dim);
        gate.setInteger("X", pos.getX());
        gate.setInteger("Y", pos.getY());
        gate.setInteger("Z", pos.getZ());
        gates.add(gate);
        writeGates(stack, gates);
        return "ttmisc.skyPearl.bound";
    }

    public static List<NBTTagCompound> gates(ItemStack stack) {
        List<NBTTagCompound> out = new ArrayList<>();
        if (!stack.isEmpty() && stack.hasTagCompound()) {
            NBTTagList list = stack.getTagCompound().getTagList(TAG_GATES, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                out.add(list.getCompoundTagAt(i));
            }
        }
        return out;
    }

    public static void writeGates(ItemStack stack, List<NBTTagCompound> gates) {
        NBTTagCompound tag = tag(stack);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound gate : gates) {
            list.appendTag(gate);
        }
        tag.setTag(TAG_GATES, list);
        if (!tag.hasKey(TAG_USES)) {
            tag.setInteger(TAG_USES, MAX_USES);
        }
    }

    public static int usesLeft(ItemStack stack) {
        if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey(TAG_USES)) {
            return MAX_USES;
        }
        return stack.getTagCompound().getInteger(TAG_USES);
    }

    public static int countGates(ItemStack stack) {
        return gates(stack).size();
    }

    /** Spends one charge; the pearl crumbles away at zero. */
    public static void consumeUse(EntityPlayer player, ItemStack stack) {
        int left = usesLeft(stack) - 1;
        stack.getTagCompound().setInteger(TAG_USES, Math.max(0, left));
        if (left <= 0) {
            stack.shrink(1);
            player.sendStatusMessage(new TextComponentTranslation(
                    "ttmisc.skyPearl.usedUp"), true);
        }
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
        tooltip.add(TextFormatting.GRAY + net.minecraft.client.resources.I18n.format(
                "ttmisc.skyPearl.uses", usesLeft(stack), MAX_USES));
        tooltip.add(TextFormatting.DARK_GRAY + net.minecraft.client.resources.I18n.format(
                "ttmisc.skyPearl.gates", countGates(stack), MAX_GATES));
    }

    /** Unused legacy helpers from the single-gate era; kept off the hot paths. */
    public static boolean isAttuned(ItemStack stack) {
        return countGates(stack) > 0;
    }
}
