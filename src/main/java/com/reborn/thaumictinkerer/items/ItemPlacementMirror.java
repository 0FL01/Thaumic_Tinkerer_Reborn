package com.reborn.thaumictinkerer.items;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumActionResult;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Placement Mirror (世界塑造者的观察镜).
 *
 * <p>Sneak + right click a block stores it; a normal right click then paints that
 * block into every empty spot of a square on the face you are aiming at. The
 * square size 3 / 5 / 7 / 9 / 11 is cycled with the shared "switch tool mode"
 * key (V by default), the same key the awakened ichor tools use.
 * Blocks are taken from the inventory, one per placement.
 */
public class ItemPlacementMirror extends ItemBase {

    private static final String TAG_BLOCK_NAME = "blockName";
    private static final String TAG_BLOCK_META = "blockMeta";
    private static final String TAG_SIZE = "size";

    public ItemPlacementMirror(String name) {
        super(name);
        setMaxStackSize(1);
    }

    /* --------------------------------------------------------------- storing */

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        IBlockState state = world.getBlockState(pos);

        if (player.isSneaking()) {
            if (state.getBlock() == Blocks.AIR) {
                return EnumActionResult.PASS;
            }
            setStoredBlock(stack, state);
            if (!world.isRemote) {
                player.sendStatusMessage(new TextComponentString(
                        TextFormatting.AQUA + state.getBlock().getLocalizedName()
                                + " " + TextFormatting.GRAY + getSize(stack) + " x " + getSize(stack)), true);
            }
            return EnumActionResult.SUCCESS;
        }

        if (!world.isRemote) {
            placeAllBlocks(stack, player, pos, facing);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
    }

    /** Cycles the square size; driven by the shared "switch tool mode" key. */
    public void cycleMode(ItemStack stack, EntityPlayer player) {
        int next = getSize(stack) >= 11 ? 3 : getSize(stack) + 2;
        setSize(stack, next);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.3F, 0.1F);
        if (!player.world.isRemote) {
            player.sendStatusMessage(new TextComponentString(
                    TextFormatting.GRAY + ">" + TextFormatting.AQUA + " "
                            + next + " x " + next), true);
        }
    }

    /* -------------------------------------------------------------- placing */

    private void placeAllBlocks(ItemStack stack, EntityPlayer player, BlockPos clicked, EnumFacing facing) {
        IBlockState stored = getStoredState(stack);
        if (stored == null) {
            return;
        }
        List<BlockPos> targets = collectTargets(stack, player, clicked, facing);
        if (!hasEnough(player, stored, targets.size())) {
            if (!player.world.isRemote) {
                player.sendStatusMessage(new TextComponentString(
                        TextFormatting.RED + "Not enough blocks"), true);
            }
            return;
        }

        int placed = 0;
        for (BlockPos target : targets) {
            if (!stored.getBlock().canPlaceBlockAt(player.world, target)) {
                continue;
            }
            player.world.setBlockState(target, stored, 3);
            consumeOne(player, stored);
            placed++;
        }
        if (placed > 0) {
            player.world.playSound(null, clicked, SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                    SoundCategory.PLAYERS, 0.4F, 1.4F);
        }
    }

    /**
     * A wall of positions perpendicular to the player's view direction,
     * centred on the crosshair point: the dominant axis of the look vector is
     * the wall normal, the other two world axes span the wall. Looking down or
     * up therefore lays a horizontal ceiling/floor, looking north a north wall.
     */
    private List<BlockPos> collectTargets(ItemStack stack, EntityPlayer player, BlockPos clicked,
                                          EnumFacing facing) {
        List<BlockPos> coords = new ArrayList<>();
        int range = (getSize(stack) ^ 1) / 2;
        BlockPos center = clicked.offset(facing);

        net.minecraft.util.math.Vec3d look = player.getLookVec();
        double ax = Math.abs(look.x);
        double ay = Math.abs(look.y);
        double az = Math.abs(look.z);

        for (int a = -range; a <= range; a++) {
            for (int b = -range; b <= range; b++) {
                BlockPos target;
                if (ax >= ay && ax >= az) {
                    // looking along X: wall spans Y x Z
                    target = center.add(0, a, b);
                } else if (ay >= az) {
                    // looking along Y: horizontal wall spans X x Z
                    target = center.add(a, 0, b);
                } else {
                    // looking along Z: wall spans X x Y
                    target = center.add(a, b, 0);
                }
                if (target.equals(clicked)) {
                    continue;
                }
                IBlockState existing = player.world.getBlockState(target);
                if (existing.getBlock().isReplaceable(player.world, target)) {
                    coords.add(target);
                }
            }
        }
        return coords;
    }

    private boolean hasEnough(EntityPlayer player, IBlockState state, int needed) {
        if (player.capabilities.isCreativeMode) {
            return true;
        }
        return countInInventory(player, state) >= needed;
    }

    private int countInInventory(EntityPlayer player, IBlockState state) {
        int total = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (matches(stack, state)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private void consumeOne(EntityPlayer player, IBlockState state) {
        if (player.capabilities.isCreativeMode) {
            return;
        }
        for (ItemStack stack : player.inventory.mainInventory) {
            if (matches(stack, state)) {
                stack.shrink(1);
                return;
            }
        }
    }

    private static boolean matches(ItemStack stack, IBlockState state) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() == net.minecraft.item.Item.getItemFromBlock(state.getBlock())
                && stack.getMetadata() == state.getBlock().getMetaFromState(state);
    }

    /* ------------------------------------------------------------------ NBT */

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    public static void setStoredBlock(ItemStack stack, IBlockState state) {
        NBTTagCompound tag = tag(stack);
        Block block = state.getBlock();
        tag.setString(TAG_BLOCK_NAME, block.getRegistryName() == null ? "" : block.getRegistryName().toString());
        tag.setInteger(TAG_BLOCK_META, block.getMetaFromState(state));
    }

    public static IBlockState getStoredState(ItemStack stack) {
        String name = tag(stack).getString(TAG_BLOCK_NAME);
        if (name.isEmpty()) {
            return null;
        }
        Block block = Block.getBlockFromName(name);
        if (block == null || block == Blocks.AIR) {
            return null;
        }
        int meta = tag(stack).getInteger(TAG_BLOCK_META);
        try {
            return block.getStateFromMeta(meta);
        } catch (RuntimeException ex) {
            return block.getDefaultState();
        }
    }

    public static void setSize(ItemStack stack, int size) {
        tag(stack).setInteger(TAG_SIZE, size | 1);
    }

    public static int getSize(ItemStack stack) {
        int size = tag(stack).getInteger(TAG_SIZE);
        return (size <= 0 ? 3 : size) | 1;
    }

    /* --------------------------------------------------------------- display */

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip,
                               net.minecraft.client.util.ITooltipFlag flag) {
        IBlockState state = getStoredState(stack);
        int size = getSize(stack);
        tooltip.add(TextFormatting.GRAY + "" + size + " x " + size);
        if (state != null) {
            tooltip.add(TextFormatting.AQUA + state.getBlock().getLocalizedName());
        } else {
            tooltip.add(TextFormatting.DARK_GRAY
                    + net.minecraft.client.resources.I18n.format("ttmisc.mirror.unbound"));
        }
    }
}
