package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import com.reborn.thaumictinkerer.tiles.TileTransvector;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/**
 * Vector Transvector Binder (矢量变换绑定器).
 *
 * <p>Binding a Transvector Dislocator (矢量转位仪) works in three steps:</p>
 * <ol>
 * <li>right-click the dislocator to bind the device itself;</li>
 * <li>sneak-right-click the FIRST block — it becomes swap position A;</li>
 * <li>sneak-LEFT-click the SECOND block — it becomes swap position B.</li>
 * </ol>
 * A redstone pulse then swaps A and B (whole tile NBT travels with container
 * blocks, like a cardboard-box move). The legacy two-click flow that binds a
 * Transvector Interface still works exactly as before.
 */
public class ItemConnector extends Item {

    private static final String TAG_X = "posx";
    private static final String TAG_Y = "posy";
    private static final String TAG_Z = "posz";

    public ItemConnector() {
        setMaxStackSize(1);
        setFull3D();
    }

    /** Whether the stack currently carries a bound dislocator. */
    public static boolean hasDevice(ItemStack stack) {
        return getY(stack) >= 0;
    }

    /** The dislocator position carried by the stack, or null. */
    public static BlockPos getDevice(ItemStack stack) {
        return getY(stack) < 0 ? null : new BlockPos(getX(stack), getY(stack), getZ(stack));
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos,
                                      EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        ItemStack stack = player.getHeldItem(hand);
        TileEntity tile = world.getTileEntity(pos);

        if (getY(stack) >= 0) {
            BlockPos stored = getDevice(stack);
            TileEntity storedTile = world.getTileEntity(stored);
            if (isDislocator(storedTile)) {
                // The dislocator flow: sneak-right-click binds swap position A.
                TileDevice dislocator = (TileDevice) storedTile;
                if (!player.isSneaking()) {
                    player.sendMessage(new TextComponentTranslation(
                            "ttmisc.connector.deviceHint"));
                    return EnumActionResult.SUCCESS;
                }
                if (pos.equals(dislocator.getDislocA())) {
                    return EnumActionResult.SUCCESS;
                }
                if (!dislocator.setDislocA(pos)) {
                    player.sendMessage(new TextComponentTranslation("ttmisc.connector.toofar"));
                    return EnumActionResult.SUCCESS;
                }
                playSound(world, pos);
                player.sendMessage(new TextComponentTranslation(
                        "ttmisc.connector.bindA", pos.getX(), pos.getY(), pos.getZ()));
                return EnumActionResult.SUCCESS;
            }
            if (storedTile instanceof TileTransvector) {
                // Legacy transvector interface flow, second click.
                TileTransvector trans = (TileTransvector) storedTile;
                int max = trans.getMaxDistance();
                if (Math.abs(stored.getX() - pos.getX()) > max
                        || Math.abs(stored.getY() - pos.getY()) > max
                        || Math.abs(stored.getZ() - pos.getZ()) > max) {
                    player.sendMessage(new TextComponentTranslation("ttmisc.connector.toofar"));
                    return EnumActionResult.SUCCESS;
                }
                trans.x = pos.getX();
                trans.y = pos.getY();
                trans.z = pos.getZ();
                clear(stack);
                trans.markDirty();
                world.notifyBlockUpdate(trans.getPos(), world.getBlockState(trans.getPos()),
                        world.getBlockState(trans.getPos()), 3);
                playSound(world, pos);
                player.sendMessage(new TextComponentTranslation("ttmisc.connector.complete"));
                return EnumActionResult.SUCCESS;
            }
            // Whatever was stored is gone: start over.
            clear(stack);
            player.sendMessage(new TextComponentTranslation("ttmisc.connector.notpresent"));
            return EnumActionResult.SUCCESS;
        }

        // Nothing stored yet: first click binds either a dislocator (device
        // flow) or a transvector interface (legacy flow).
        if (isDislocator(tile)) {
            setPos(stack, pos);
            playSound(world, pos);
            player.sendMessage(new TextComponentTranslation("ttmisc.connector.device"));
            return EnumActionResult.SUCCESS;
        }
        if (tile instanceof TileTransvector) {
            setPos(stack, pos);
            playSound(world, pos);
            player.sendMessage(new TextComponentTranslation("ttmisc.connector.set"));
            return EnumActionResult.SUCCESS;
        }
        player.sendMessage(new TextComponentTranslation("ttmisc.connector.notinterf"));
        return EnumActionResult.SUCCESS;
    }

    /** Legacy helper kept for the transvector interface flow. */
    private static boolean isDislocator(TileEntity tile) {
        return tile instanceof TileDevice
                && ((TileDevice) tile).getKind() == BlockDevice.Kind.DISLOCATOR;
    }

    /**
     * Step 3 (sneak-left-click, handled by {@code ConnectorEventHandler}): binds
     * swap position B on the carried dislocator. Returns false when the click
     * was not ours so the event handler lets vanilla proceed.
     */
    public static boolean bindSecond(EntityPlayer player, World world, ItemStack stack,
                                     BlockPos pos) {
        BlockPos devicePos = getDevice(stack);
        if (devicePos == null) {
            return false;
        }
        TileEntity device = world.getTileEntity(devicePos);
        // Not a dislocator (legacy interface flow or a stale binding): not ours.
        if (!(device instanceof TileDevice)
                || ((TileDevice) device).getKind() != BlockDevice.Kind.DISLOCATOR) {
            return false;
        }
        TileDevice dislocator = (TileDevice) device;
        if (pos.equals(dislocator.getDislocA())) {
            return true; // already the first position; swallow the click silently
        }
        if (pos.equals(dislocator.getDislocB())) {
            return true; // already the second position; swallow the click silently
        }
        if (!dislocator.setDislocB(pos)) {
            player.sendMessage(new TextComponentTranslation("ttmisc.connector.toofar"));
            return true;
        }
        playSound(world, pos);
        player.sendMessage(new TextComponentTranslation(
                "ttmisc.connector.bindB", pos.getX(), pos.getY(), pos.getZ()));
        return true;
    }

    private static void playSound(World world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                SoundCategory.PLAYERS, 0.8F, 1.0F);
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    public static void setPos(ItemStack stack, BlockPos pos) {
        NBTTagCompound tag = tag(stack);
        tag.setInteger(TAG_X, pos.getX());
        tag.setInteger(TAG_Y, pos.getY());
        tag.setInteger(TAG_Z, pos.getZ());
    }

    public static void clear(ItemStack stack) {
        if (stack.hasTagCompound()) {
            stack.getTagCompound().setInteger(TAG_Y, -1);
        }
    }

    public static int getX(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_X) : 0;
    }

    public static int getY(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_Y) : -1;
    }

    public static int getZ(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_Z) : 0;
    }
}
