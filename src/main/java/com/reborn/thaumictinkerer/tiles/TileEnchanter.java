package com.reborn.thaumictinkerer.tiles;

import com.reborn.thaumictinkerer.enchant.EnchantCosts;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.ArrayList;
import java.util.List;

/**
 * Osmotic Enchanter (渗透附魔台), ported from the 1.7.10 {@code TileEnchanter}.
 *
 * <p>Six obsidian totem pillars (two to twelve tall, each topped with a nitor) must ring
 * the table. Put the item in the first slot and a wand in the second, pick the
 * enchantments in the GUI, then start: the table pulls one point of vis per tick out of
 * the wand, one primal aspect at a time, and applies everything at once when the bill is
 * paid. The price per enchantment is {@code base * level * (1 + 0.2 * level)}.</p>
 */
public class TileEnchanter extends TileEntity implements ITickable, IInventory {

    public static final int SLOT_ITEM = 0;
    public static final int SLOT_WAND = 1;
    public static final int SIZE = 2;
    /** The original has no hard cap; 16 keeps two GUI pages of selections. */
    public static final int MAX_CHOSEN = 16;
    private static final int PILLARS = 6;
    private static final int MIN_PILLAR = 2;
    private static final int MAX_PILLAR = 12;

    private final ItemStack[] slots = {ItemStack.EMPTY, ItemStack.EMPTY};
    private final List<Integer> chosen = new ArrayList<>();
    private final List<Integer> levels = new ArrayList<>();
    private AspectList totalAspects = new AspectList();
    private AspectList currentAspects = new AspectList();
    private boolean working;
    private final List<BlockPos> pillars = new ArrayList<>();
    private boolean pillarsOk;
    private boolean dirty;

    /* ------------------------------------------------------------------ ticking */

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        if (slots[SLOT_ITEM].isEmpty()) {
            if (working || !chosen.isEmpty()) {
                working = false;
                chosen.clear();
                levels.clear();
                totalAspects = new AspectList();
                currentAspects = new AspectList();
                dirty = true;
            }
            return;
        }
        if (!working) {
            return;
        }
        if (!verifyPillars()) {
            working = false;
            currentAspects = new AspectList();
            dirty = true;
            return;
        }
        if (complete()) {
            return;
        }
        pullVis();
        if (world.getTotalWorldTime() % 5L == 0L) {
            dirty = true;
        }
    }

    /** Pays the last point of the bill and writes the enchantments onto the item. */
    private boolean complete() {
        for (Aspect aspect : EnchantCosts.PRIMALS) {
            if (currentAspects.getAmount(aspect) < totalAspects.getAmount(aspect)) {
                return false;
            }
        }
        ItemStack item = slots[SLOT_ITEM];
        for (int i = 0; i < chosen.size() && i < levels.size(); i++) {
            Enchantment enchantment = Enchantment.getEnchantmentByID(chosen.get(i));
            if (enchantment != null) {
                item.addEnchantment(enchantment, levels.get(i));
            }
        }
        chosen.clear();
        levels.clear();
        totalAspects = new AspectList();
        currentAspects = new AspectList();
        working = false;
        dirty = true;
        markDirty();
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS,
                1.0F, 1.0F);
        for (int i = 0; i < 24; i++) {
            world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE,
                    pos.getX() + 0.5D + (world.rand.nextDouble() - 0.5D) * 1.2D,
                    pos.getY() + 1.15D,
                    pos.getZ() + 0.5D + (world.rand.nextDouble() - 0.5D) * 1.2D,
                    0.0D, 0.05D, 0.0D);
        }
        return true;
    }

    /** Draws one point of the cheapest still-missing aspect out of the wand. */
    private void pullVis() {
        ItemStack wand = slots[SLOT_WAND];
        if (wand.isEmpty() || !(wand.getItem() instanceof ItemWandCasting)) {
            return;
        }
        ItemWandCasting casting = (ItemWandCasting) wand.getItem();
        // Staffs cannot feed the table, exactly as in the original.
        if (casting.isStaff(wand)) {
            return;
        }
        List<Aspect> usable = new ArrayList<>(4);
        for (Aspect aspect : EnchantCosts.PRIMALS) {
            int missing = totalAspects.getAmount(aspect) - currentAspects.getAmount(aspect);
            if (missing > 0 && casting.getVis(wand, aspect) >= 100) {
                usable.add(aspect);
            }
        }
        if (usable.isEmpty()) {
            // The wand cannot pay any more: pause the ritual instead of
            // spinning forever, and tell whoever is around why.
            working = false;
            dirty = true;
            markDirty();
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BASEDRUM, SoundCategory.BLOCKS,
                    0.8F, 0.6F);
            EntityPlayer nearest = world.getClosestPlayer(
                    pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 16.0D, false);
            if (nearest != null) {
                nearest.sendStatusMessage(new TextComponentTranslation(
                        "ttmisc.enchanter.novis"), true);
            }
            return;
        }
        Aspect pick = usable.get(world.rand.nextInt(usable.size()));
        if (casting.consumeAllVisCrafting(wand, null, new AspectList().add(pick, 1), true)) {
            currentAspects.add(pick, 1);
            dirty = true;
            if (world.rand.nextInt(4) == 0) {
                world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE,
                        pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
                        (world.rand.nextDouble() - 0.5D) * 0.4D, 0.04D,
                        (world.rand.nextDouble() - 0.5D) * 0.4D);
            }
        }
    }

    /* ------------------------------------------------------------------ pillars */

    /**
     * A pillar is two to twelve obsidian totems with a nitor on top, and six of them have
     * to stand level with the table within four blocks, as in the 1.7.10 version.
     */
    public boolean verifyPillars() {
        if (pillars.size() != PILLARS) {
            pillarsOk = assignPillars();
            return pillarsOk;
        }
        for (BlockPos pillar : pillars) {
            if (findPillar(pillar.getX(), pos.getY(), pillar.getZ()) < 0) {
                pillars.clear();
                pillarsOk = assignPillars();
                return pillarsOk;
            }
        }
        pillarsOk = true;
        return true;
    }

    private boolean assignPillars() {
        pillars.clear();
        for (int x = pos.getX() - 4; x <= pos.getX() + 4; x++) {
            for (int z = pos.getZ() - 4; z <= pos.getZ() + 4; z++) {
                if (x == pos.getX() && z == pos.getZ()) {
                    continue;
                }
                int top = findPillar(x, pos.getY(), z);
                if (top >= 0) {
                    pillars.add(new BlockPos(x, top, z));
                    if (pillars.size() == PILLARS) {
                        pillarsOk = true;
                        return true;
                    }
                }
            }
        }
        pillars.clear();
        pillarsOk = false;
        return false;
    }

    /** Height of the nitor on top of a valid pillar, or -1. */
    private int findPillar(int x, int y, int z) {
        int totems = 0;
        for (int i = 0; i < MAX_PILLAR + 2; i++) {
            BlockPos at = new BlockPos(x, y + i, z);
            if (at.getY() >= world.getHeight()) {
                return -1;
            }
            net.minecraft.block.state.IBlockState state = world.getBlockState(at);
            if (isTotem(state)) {
                if (++totems > MAX_PILLAR) {
                    return -1;
                }
                continue;
            }
            if (isNitor(state) && totems >= MIN_PILLAR) {
                return at.getY();
            }
            return -1;
        }
        return -1;
    }

    private static boolean isTotem(net.minecraft.block.state.IBlockState state) {
        net.minecraft.block.Block block = state.getBlock();
        return block == thaumcraft.common.config.ConfigBlocks.blockCosmeticSolid
                && block.getMetaFromState(state) == 0;
    }

    private static boolean isNitor(net.minecraft.block.state.IBlockState state) {
        net.minecraft.block.Block block = state.getBlock();
        return block == thaumcraft.common.config.ConfigBlocks.blockAiry
                && block.getMetaFromState(state) == 1;
    }

    /* ------------------------------------------------------------------ selection */

    public List<Integer> getChosen() {
        return chosen;
    }

    public List<Integer> getLevels() {
        return levels;
    }

    public AspectList getTotalAspects() {
        return totalAspects;
    }

    public AspectList getCurrentAspects() {
        return currentAspects;
    }

    public boolean isWorking() {
        return working;
    }

    public boolean isPillarsOk() {
        verifyPillars();
        return pillarsOk;
    }

    /** Adds an enchantment at its minimum level; false when the table is full. */
    public boolean addChosen(Enchantment enchantment) {
        if (chosen.size() >= MAX_CHOSEN) {
            return false;
        }
        if (!EnchantCosts.canApply(slots[SLOT_ITEM], enchantment, chosen)) {
            return false;
        }
        chosen.add(Enchantment.getEnchantmentID(enchantment));
        levels.add(EnchantCosts.minLevel(enchantment));
        afterChange();
        return true;
    }

    public void removeChosen(int index) {
        if (index < 0 || index >= chosen.size()) {
            return;
        }
        chosen.remove(index);
        levels.remove(index);
        afterChange();
    }

    public void bumpLevel(int index, int delta) {
        if (index < 0 || index >= chosen.size()) {
            return;
        }
        Enchantment enchantment = Enchantment.getEnchantmentByID(chosen.get(index));
        if (enchantment == null) {
            return;
        }
        int level = levels.get(index) + delta;
        level = Math.max(EnchantCosts.minLevel(enchantment),
                Math.min(EnchantCosts.maxLevel(enchantment), level));
        levels.set(index, level);
        afterChange();
    }

    private void afterChange() {
        working = false;
        currentAspects = new AspectList();
        totalAspects = EnchantCosts.total(chosen, levels);
        dirty = true;
        markDirty();
    }

    /** Starts the ritual; returns false and leaves everything as it was on failure. */
    public boolean start() {
        if (slots[SLOT_ITEM].isEmpty() || chosen.isEmpty()) {
            return false;
        }
        if (!verifyPillars()) {
            return false;
        }
        totalAspects = EnchantCosts.total(chosen, levels);
        currentAspects = new AspectList();
        working = true;
        dirty = true;
        markDirty();
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS,
                0.6F, 1.4F);
        return true;
    }

    public void cancel() {
        working = false;
        currentAspects = new AspectList();
        dirty = true;
        markDirty();
    }

    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public void markDirtyForClient() {
        dirty = true;
    }

    /* ------------------------------------------------------------------ inventory */

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return slots[0].isEmpty() && slots[1].isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < SIZE ? slots[index] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index < 0 || index >= SIZE || slots[index].isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots[index].splitStack(count);
        if (slots[index].isEmpty()) {
            slots[index] = ItemStack.EMPTY;
        }
        afterChange();
        return stack;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index < 0 || index >= SIZE) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots[index];
        slots[index] = ItemStack.EMPTY;
        afterChange();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 0 || index >= SIZE) {
            return;
        }
        slots[index] = stack == null ? ItemStack.EMPTY : stack;
        if (stack != null && stack.getCount() > getInventoryStackLimit()) {
            stack.setCount(getInventoryStackLimit());
        }
        afterChange();
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world != null && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
        dirty = true;
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (index == SLOT_WAND) {
            return stack.getItem() instanceof ItemWandCasting;
        }
        return !(stack.getItem() instanceof ItemWandCasting);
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
        slots[0] = ItemStack.EMPTY;
        slots[1] = ItemStack.EMPTY;
        afterChange();
    }

    @Override
    public String getName() {
        return "container.thaumictinkererreborn.enchanter";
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
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setByte("Slot", (byte) i);
                slots[i].writeToNBT(entry);
                items.appendTag(entry);
            }
        }
        tag.setTag("Items", items);
        tag.setIntArray("chosen", toArray(chosen));
        tag.setIntArray("levels", toArray(levels));
        tag.setBoolean("working", working);
        NBTTagCompound total = new NBTTagCompound();
        totalAspects.writeToNBT(total);
        tag.setTag("total", total);
        NBTTagCompound current = new NBTTagCompound();
        currentAspects.writeToNBT(current);
        tag.setTag("current", current);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SIZE) {
                slots[slot] = new ItemStack(entry);
            }
        }
        chosen.clear();
        for (int id : tag.getIntArray("chosen")) {
            chosen.add(id);
        }
        levels.clear();
        for (int level : tag.getIntArray("levels")) {
            levels.add(level);
        }
        working = tag.getBoolean("working");
        totalAspects = new AspectList();
        totalAspects.readFromNBT(tag.getCompoundTag("total"));
        currentAspects = new AspectList();
        currentAspects.readFromNBT(tag.getCompoundTag("current"));
    }

    private static int[] toArray(List<Integer> list) {
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }
}
