package com.reborn.thaumictinkerer.tiles;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/**
 * Magical residue left in infused soil by harvested crops.
 *
 * <p>Residue is tracked per primal aspect (0 air, 1 fire, 2 earth, 3 water) and is
 * capped at {@link #MAX_PER_ASPECT} points, which is the same ceiling the manual
 * gives for how much a single crop can be swayed by one aspect. Terra crops leave
 * twice as much behind, so the dominant aspect of a field slowly follows what is
 * planted in it.</p>
 */
public class TileInfusedSoil extends TileEntity {

    /** Same 20 point ceiling the manual states for crop tendency. */
    public static final int MAX_PER_ASPECT = 20;

    private final int[] residue = new int[4];
    /** Aspect of the last crop planted here, or -1; the 16.87% inheritance source. */
    private int lastAspect = -1;

    public int getLastAspect() {
        return lastAspect;
    }

    public void setLastAspect(int aspect) {
        lastAspect = aspect < 0 ? -1 : (aspect & 3);
        markDirty();
    }

    public int get(int aspect) {
        return residue[wrap(aspect)];
    }

    public void add(int aspect, int amount) {
        int index = wrap(aspect);
        residue[index] = Math.min(MAX_PER_ASPECT, residue[index] + Math.max(0, amount));
        markDirty();
    }

    /** Removes up to {@code amount} points and returns how many were actually taken. */
    public int drain(int aspect, int amount) {
        int index = wrap(aspect);
        int taken = Math.min(residue[index], Math.max(0, amount));
        residue[index] -= taken;
        if (taken > 0) {
            markDirty();
        }
        return taken;
    }

    /** Aspect with the most residue, or -1 when the soil is clean. */
    public int dominant() {
        int best = -1;
        int bestValue = 0;
        for (int i = 0; i < residue.length; i++) {
            if (residue[i] > bestValue) {
                bestValue = residue[i];
                best = i;
            }
        }
        return best;
    }

    public int total() {
        int total = 0;
        for (int value : residue) {
            total += value;
        }
        return total;
    }

    public void clear() {
        for (int i = 0; i < residue.length; i++) {
            residue[i] = 0;
        }
        markDirty();
    }

    private static int wrap(int aspect) {
        return aspect < 0 ? 0 : aspect & 3;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        lastAspect = nbt.hasKey("lastAspect") ? nbt.getInteger("lastAspect") : -1;
        for (int i = 0; i < residue.length; i++) {
            residue[i] = Math.max(0, Math.min(MAX_PER_ASPECT, nbt.getInteger("residue" + i)));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        for (int i = 0; i < residue.length; i++) {
            nbt.setInteger("residue" + i, residue[i]);
        }
        nbt.setInteger("lastAspect", lastAspect);
        return nbt;
    }
}
