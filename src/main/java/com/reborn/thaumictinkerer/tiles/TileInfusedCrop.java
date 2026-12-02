package com.reborn.thaumictinkerer.tiles;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/**
 * Per-crop aspect tendency.
 *
 * <p>A crop that grows next to a different aspect slowly picks that aspect up
 * (max five points per neighbour) and can also siphon points off it, exactly like
 * the manual describes. At twenty points the crop fuses and turns into that
 * aspect's crop, which is how new seed types are bred.</p>
 */
public class TileInfusedCrop extends TileEntity {

    /** A crop can be swayed by at most twenty points of one aspect. */
    public static final int MAX_TENDENCY = 20;

    private final int[] tendency = new int[4];

    public int get(int aspect) {
        return tendency[wrap(aspect)];
    }

    public void add(int aspect, int amount) {
        int index = wrap(aspect);
        tendency[index] = Math.min(MAX_TENDENCY, tendency[index] + Math.max(0, amount));
        markDirty();
    }

    /** Takes up to {@code amount} points; the donor needs at least that many to give any. */
    public int take(int aspect, int amount) {
        int index = wrap(aspect);
        if (tendency[index] <= 0) {
            return 0;
        }
        int taken = Math.min(tendency[index], Math.max(0, amount));
        tendency[index] -= taken;
        if (taken > 0) {
            markDirty();
        }
        return taken;
    }

    /** Aspect whose tendency has reached the cap, or -1 while the crop is still itself. */
    public int fused() {
        for (int i = 0; i < tendency.length; i++) {
            if (tendency[i] >= MAX_TENDENCY) {
                return i;
            }
        }
        return -1;
    }

    /** Aspect pulling hardest on this crop, or -1 when nothing has rubbed off on it yet. */
    public int strongest() {
        int best = -1;
        int bestValue = 0;
        for (int i = 0; i < tendency.length; i++) {
            if (tendency[i] > bestValue) {
                bestValue = tendency[i];
                best = i;
            }
        }
        return best;
    }

    public void clear() {
        for (int i = 0; i < tendency.length; i++) {
            tendency[i] = 0;
        }
        markDirty();
    }

    private static int wrap(int aspect) {
        return aspect < 0 ? 0 : aspect & 3;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        for (int i = 0; i < tendency.length; i++) {
            tendency[i] = Math.max(0, Math.min(MAX_TENDENCY, nbt.getInteger("tendency" + i)));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        for (int i = 0; i < tendency.length; i++) {
            nbt.setInteger("tendency" + i, tendency[i]);
        }
        return nbt;
    }
}
