package com.reborn.thaumictinkerer.tiles;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.WorldServer;

import com.mojang.authlib.GameProfile;
import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockDevice;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Animation Tablet / Dynamism Tablet (活化工具台), ported from the 1.7.10
 * {@code TileAnimationTablet}.
 *
 * <p>The tablet swings the item in its slot at the block in front of it. Left-click mode
 * mines or attacks, right-click mode uses the item as if a player had clicked there. The
 * screen sets which of the two, and whether it runs all the time or only when a redstone
 * pulse arrives.</p>
 */
public class TileTablet extends TileEntity implements ITickable, IInventory {

    public static final int SLOT = 0;
    private static final int SWING_SPEED = 3;
    public static final int MAX_DEGREE = 45;
    private static final GameProfile PROFILE =
            new GameProfile(UUID.nameUUIDFromBytes("ttr-tablet".getBytes()), "[TTR Tablet]");

    private ItemStack held = ItemStack.EMPTY;
    /** True: swing the item as a left click; false: as a right click. */
    public boolean leftClick = true;
    /** True: only act when a redstone pulse arrives (otherwise it runs nonstop). */
    public boolean redstoneMode;
    public int swingProgress;
    private int swingMod;
    public double ticksExisted;

    private boolean breaking;
    private float breakDamage;
    private int lastBreakStage = -1;
    private final List<Entity> detected = new ArrayList<>();
    private FakePlayer fakePlayer;

    /* ------------------------------------------------------------------ ticking */

    @Override
    public void update() {
        if (world == null) {
            return;
        }
        if (world.isRemote) {
            animateSwing();
            return;
        }
        ticksExisted++;
        if (held.isEmpty()) {
            swingMod = 0;
            swingProgress = 0;
            if (breaking) {
                stopBreaking();
            }
            return;
        }
        if (swingProgress >= MAX_DEGREE) {
            swingHit();
        }
        animateSwing();

        boolean detect = detect();
        if (!detect) {
            stopBreaking();
        }
        if (detect && breaking) {
            try {
                continueBreaking();
            } catch (Throwable problem) {
                ThaumicTinkererReborn.LOG.warn("[TTR] animation tablet failed to break a block", problem);
                stopBreaking();
            }
        }
        if ((!redstoneMode || breaking) && detect && swingProgress == 0) {
            initiateSwing();
        }
    }

    private void animateSwing() {
        if (held.isEmpty()) {
            return;
        }
        swingMod = swingProgress <= 0 ? 0 : swingProgress >= MAX_DEGREE ? -SWING_SPEED : swingMod;
        swingProgress += swingMod;
        if (swingProgress < 0) {
            swingProgress = 0;
        }
    }

    public void initiateSwing() {
        swingMod = SWING_SPEED;
        swingProgress = 1;
        IBlockState state = world.getBlockState(pos);
        if (!world.isRemote && state.getBlock() instanceof BlockDevice) {
            world.addBlockEvent(pos, state.getBlock(), 0, leftClick ? 1 : 0);
        }
    }

    /** Called on the client from the block event so the arm animates. */
    public void onSwingEvent(int param) {
        leftClick = param != 0;
        if (swingProgress == 0) {
            swingMod = SWING_SPEED;
            swingProgress = 1;
        }
    }

    /** Neighbour changed: fire a swing when redstone mode is on and power arrives. */
    public void onNeighborChanged(boolean powered) {
        if (world == null || world.isRemote || !redstoneMode || !powered) {
            return;
        }
        if (swingProgress == 0 && detect()) {
            initiateSwing();
        }
    }

    /* ------------------------------------------------------------------ targets */

    /** The six blocks touching the tablet, one per face. */
    public static final EnumFacing[] FACES = EnumFacing.VALUES;

    /** Left-click mining target among the neighbours, set while breaking. */
    private BlockPos breakPos;

    public List<BlockPos> neighbourBlocks() {
        List<BlockPos> blocks = new ArrayList<>();
        for (EnumFacing face : FACES) {
            BlockPos target = pos.offset(face);
            if (!world.isAirBlock(target)) {
                blocks.add(target);
            }
        }
        return blocks;
    }

    public boolean detect() {
        detected.clear();
        for (EnumFacing face : FACES) {
            BlockPos target = pos.offset(face);
            detected.addAll(world.getEntitiesWithinAABB(Entity.class,
                    new AxisAlignedBB(target).grow(0.05D)));
        }
        detected.removeIf(entity -> entity instanceof EntityPlayer);
        return !world.isAirBlock(pos.offset(FACES[0])) || !world.isAirBlock(pos.offset(FACES[1]))
                || !world.isAirBlock(pos.offset(FACES[2])) || !world.isAirBlock(pos.offset(FACES[3]))
                || !world.isAirBlock(pos.offset(FACES[4])) || !world.isAirBlock(pos.offset(FACES[5]))
                || !detected.isEmpty();
    }

    private EntityPlayer actor() {
        if (fakePlayer == null && world instanceof WorldServer) {
            fakePlayer = FakePlayerFactory.get((WorldServer) world, PROFILE);
        }
        if (fakePlayer != null) {
            fakePlayer.setHeldItem(EnumHand.MAIN_HAND, held);
            fakePlayer.setPosition(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        }
        return fakePlayer;
    }

    /* ------------------------------------------------------------------ actions */

    private void swingHit() {
        try {
            swingHitUnsafe();
        } catch (Throwable problem) {
            // A misbehaving item must not take the server down; stop swinging and report.
            ThaumicTinkererReborn.LOG.warn("[TTR] animation tablet failed to use {}", held, problem);
            swingMod = 0;
            swingProgress = 0;
        }
    }

    private void swingHitUnsafe() {
        EntityPlayer player = actor();
        if (player == null) {
            return;
        }
        if (leftClick) {
            if (!detected.isEmpty()) {
                Entity entity = detected.get(world.rand.nextInt(detected.size()));
                player.attackTargetEntityWithCurrentItem(entity);
                swingSound(0.6F);
            } else if (!breaking) {
                // Pick the first minable block among the six neighbours.
                for (BlockPos target : neighbourBlocks()) {
                    IBlockState state = world.getBlockState(target);
                    if (state.getBlockHardness(world, target) >= 0.0F) {
                        breaking = true;
                        breakDamage = 0.0F;
                        lastBreakStage = -1;
                        breakPos = target;
                        break;
                    }
                }
            }
        } else {
            rightClick(player);
        }
        if (held.isEmpty()) {
            swingSound(0.4F);
        }
        markDirty();
    }

    /** Uses the held item on every neighbouring block until one reacts. */
    private void rightClick(EntityPlayer player) {
        boolean done = false;
        if (!detected.isEmpty()) {
            Entity entity = detected.get(world.rand.nextInt(detected.size()));
            if (entity instanceof EntityLivingBase) {
                done = held.interactWithEntity(player, (EntityLivingBase) entity,
                        EnumHand.MAIN_HAND);
            }
        }
        if (!done) {
            for (BlockPos target : neighbourBlocks()) {
                EnumFacing side = facingOf(target);
                done = held.onItemUse(player, world, target, EnumHand.MAIN_HAND, side,
                        0.5F, 0.5F, 0.5F) != EnumActionResult.PASS;
                if (done) {
                    break;
                }
            }
        }
        if (!done) {
            held.getItem().onItemRightClick(world, player, EnumHand.MAIN_HAND);
        }
        if (!held.isEmpty()) {
            held = player.getHeldItem(EnumHand.MAIN_HAND);
        }
    }

    /** The face of the TARGET block that touches the tablet. */
    private EnumFacing facingOf(BlockPos target) {
        return EnumFacing.getFacingFromVector(
                target.getX() - pos.getX(), target.getY() - pos.getY(), target.getZ() - pos.getZ())
                .getOpposite();
    }

    /* ------------------------------------------------------------------ breaking */

    private void continueBreaking() {
        BlockPos target = breakPos;
        IBlockState state = world.getBlockState(target);
        if (world.isAirBlock(target) || state.getBlockHardness(world, target) < 0.0F) {
            stopBreaking();
            return;
        }
        EntityPlayer player = actor();
        if (player == null) {
            stopBreaking();
            return;
        }
        float speed = held.getDestroySpeed(state);
        boolean canHarvest = held.canHarvestBlock(state);
        float relative = speed / state.getBlockHardness(world, target)
                / (canHarvest ? 30.0F : 100.0F);
        breakDamage += relative;
        int stage = (int) (breakDamage * 10.0F);
        if (stage != lastBreakStage) {
            world.sendBlockBreakProgress(player.getEntityId(), target, stage);
            lastBreakStage = stage;
        }
        if (breakDamage >= 1.0F) {
            harvest(target, state, player);
            stopBreaking();
        }
    }

    private void harvest(BlockPos target, IBlockState state, EntityPlayer player) {
        net.minecraft.tileentity.TileEntity tile = world.getTileEntity(target);
        if (state.getBlock().removedByPlayer(state, world, target, player, true)) {
            state.getBlock().onPlayerDestroy(world, target, state);
            state.getBlock().harvestBlock(world, player, target, state, tile, held);
            held.onBlockDestroyed(world, state, target, player);
            if (held.isEmpty()) {
                setInventorySlotContents(SLOT, ItemStack.EMPTY);
            }
        }
        swingSound(0.5F);
    }

    private void stopBreaking() {
        if (!breaking) {
            return;
        }
        breaking = false;
        breakDamage = 0.0F;
        if (lastBreakStage >= 0) {
            EntityPlayer player = actor();
            if (player != null) {
                world.sendBlockBreakProgress(player.getEntityId(), breakPos, -1);
            }
            lastBreakStage = -1;
        }
        breakPos = null;
    }

    private void swingSound(float volume) {
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, volume, 1.0F);
    }

    /* ------------------------------------------------------------------ inventory */

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return held.isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index == 0 ? held : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index != 0 || held.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = held.splitStack(count);
        if (held.isEmpty()) {
            held = ItemStack.EMPTY;
        }
        sync();
        return stack;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = held;
        held = ItemStack.EMPTY;
        sync();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index != 0) {
            return;
        }
        held = stack == null ? ItemStack.EMPTY : stack;
        if (!held.isEmpty() && held.getCount() > 64) {
            held.setCount(64);
        }
        sync();
    }

    /** Pushes the current switches to clients (called when the screen opens). */
    public void syncConfig() {
        sync();
    }

    private void sync() {
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world != null && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return !stack.isEmpty();
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        held = ItemStack.EMPTY;
        sync();
    }

    @Override
    public String getName() {
        return "container.thaumictinkererreborn.animation_tablet";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation(getName());
    }

    /* ------------------------------------------------------------------ NBT */

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (!held.isEmpty()) {
            NBTTagCompound item = new NBTTagCompound();
            held.writeToNBT(item);
            tag.setTag("Held", item);
        }
        tag.setBoolean("LeftClick", leftClick);
        tag.setBoolean("RedstoneMode", redstoneMode);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        held = tag.hasKey("Held") ? new ItemStack(tag.getCompoundTag("Held")) : ItemStack.EMPTY;
        leftClick = !tag.hasKey("LeftClick") || tag.getBoolean("LeftClick");
        redstoneMode = tag.getBoolean("RedstoneMode");
    }

    /** Keeps the client copy of the tablet in step so the renderer can draw it. */
    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
                             net.minecraft.network.play.server.SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }
}
