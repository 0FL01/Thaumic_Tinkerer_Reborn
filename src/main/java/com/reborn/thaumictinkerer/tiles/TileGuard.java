package com.reborn.thaumictinkerer.tiles;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * Holds the swallowed block while it is under a Dislocation film. The stored
 * compound is a verbatim copy of the original tile NBT, so nothing can change
 * between guarding and releasing.
 */
public class TileGuard extends TileEntity {

    public static final String TAG_STATE = "TTRState";
    public static final String TAG_TILE = "TTRTile";
    public static final String TAG_OWNER = "TTROwner";

    /** Full blockstate snapshot (NBTUtil format: Name + Properties). */
    public NBTTagCompound stateTag;
    /** Verbatim NBT of the original tile entity, or empty for plain blocks. */
    public NBTTagCompound tileTag = new NBTTagCompound();
    /** UUID string of the player who cast the film (others may not break it). */
    public String owner = "";

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag = super.writeToNBT(tag);
        if (stateTag != null) {
            tag.setTag(TAG_STATE, stateTag);
        }
        tag.setTag(TAG_TILE, tileTag);
        tag.setString(TAG_OWNER, owner);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        stateTag = tag.hasKey(TAG_STATE) ? tag.getCompoundTag(TAG_STATE) : null;
        tileTag = tag.getCompoundTag(TAG_TILE);
        owner = tag.getString(TAG_OWNER);
    }

    /* Client sync: without this, the client-side tile created by setBlockState is an
     * empty shell whose stateTag is null, and reading the film on the client crashes. */

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }
}
