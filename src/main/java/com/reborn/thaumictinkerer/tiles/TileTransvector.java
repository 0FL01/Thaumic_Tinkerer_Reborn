package com.reborn.thaumictinkerer.tiles;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

/** Shared link state for TT transvector blocks. */
public abstract class TileTransvector extends TileEntity {

    private static final String TAG_X = "xt";
    private static final String TAG_Y = "yt";
    private static final String TAG_Z = "zt";
    private static final String TAG_CHEATY = "cheatyMode";

    public int x = 0;
    public int y = -1;
    public int z = 0;
    private boolean cheaty;

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        x = tag.getInteger(TAG_X);
        y = tag.getInteger(TAG_Y);
        z = tag.getInteger(TAG_Z);
        cheaty = tag.getBoolean(TAG_CHEATY);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger(TAG_X, x);
        tag.setInteger(TAG_Y, y);
        tag.setInteger(TAG_Z, z);
        tag.setBoolean(TAG_CHEATY, cheaty);
        return tag;
    }

    /** Returns the linked tile, or null when unlinked/out of range/unloaded. */
    public final TileEntity getTile() {
        if (y < 0 || world == null) {
            return null;
        }
        BlockPos target = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(target)) {
            return null;
        }
        TileEntity tile = world.getTileEntity(target);
        int max = getMaxDistance();
        if ((tile == null && tileRequiredAtLink())
                || (Math.abs(x - pos.getX()) > max
                    || Math.abs(y - pos.getY()) > max
                    || Math.abs(z - pos.getZ()) > max) && !cheaty) {
            y = -1;
            return null;
        }
        return tile;
    }

    public abstract int getMaxDistance();

    protected boolean tileRequiredAtLink() {
        return !cheaty;
    }

    public void setCheaty(boolean value) {
        this.cheaty = value;
    }
}
