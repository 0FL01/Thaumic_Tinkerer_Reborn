package com.reborn.thaumictinkerer.tiles;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

/**
 * Levitational Locomotive Relay (悬浮平台中继). It pairs with the closest relay on the
 * same Y level along the X or Z axis (up to {@link #RANGE} blocks away), tells every
 * Levitational Locomotive in between about the pair, and draws the beam between them.
 */
public class TileRelay extends TileEntity implements ITickable {

    /** The handbook allows up to fourteen blocks between two relays. */
    public static final int RANGE = 14;

    public boolean hasPartner;
    public int partnerX;
    public int partnerZ;

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        if (world.getTotalWorldTime() % 40L == 0L) {
            checkForPartner();
        }
        if (!hasPartner) {
            return;
        }
        IBlockState partner = world.getBlockState(new BlockPos(partnerX, pos.getY(), partnerZ));
        if (partner.getBlock() != world.getBlockState(pos).getBlock()) {
            hasPartner = false;
            return;
        }
        if (world.getTotalWorldTime() % 40L == 0L) {
            linkMobilizers();
        }
        if (world.getTotalWorldTime() % 10L == 0L) {
            sparkle();
        }
    }

    /** Looks for a partner in the handbook range, preferring the nearest one. */
    public void checkForPartner() {
        if (hasPartner) {
            return;
        }
        int best = Integer.MAX_VALUE;
        int bestX = 0;
        int bestZ = 0;
        boolean found = false;
        for (int i = -RANGE; i <= RANGE; i++) {
            if (i == 0) {
                continue;
            }
            if (world.getTileEntity(new BlockPos(pos.getX(), pos.getY(), pos.getZ() + i))
                    instanceof TileRelay) {
                if (Math.abs(i) < best && pathClear(pos.getX(), pos.getZ() + i)) {
                    best = Math.abs(i);
                    bestX = pos.getX();
                    bestZ = pos.getZ() + i;
                    found = true;
                }
            }
            if (world.getTileEntity(new BlockPos(pos.getX() + i, pos.getY(), pos.getZ()))
                    instanceof TileRelay) {
                if (Math.abs(i) < best && pathClear(pos.getX() + i, pos.getZ())) {
                    best = Math.abs(i);
                    bestX = pos.getX() + i;
                    bestZ = pos.getZ();
                    found = true;
                }
            }
        }
        if (!found) {
            return;
        }
        partnerX = bestX;
        partnerZ = bestZ;
        hasPartner = true;
        notifyClients();
        TileEntity other = world.getTileEntity(new BlockPos(partnerX, pos.getY(), partnerZ));
        if (other instanceof TileRelay) {
            TileRelay relay = (TileRelay) other;
            relay.partnerX = pos.getX();
            relay.partnerZ = pos.getZ();
            relay.hasPartner = true;
            relay.notifyClients();
        }
        markDirty();
    }

    /** Two relays only pair up (and beam) when nothing stands between them.
     *  A levitational platform sitting on the beam does not count as an
     *  obstacle — it is supposed to ride the line between the two relays. */
    private boolean pathClear(int otherX, int otherZ) {
        int dx = Integer.signum(otherX - pos.getX());
        int dz = Integer.signum(otherZ - pos.getZ());
        int x = pos.getX() + dx;
        int z = pos.getZ() + dz;
        net.minecraft.block.Block locomotive = com.reborn.thaumictinkerer.registry.ModBlocks
                .DEVICES.get(com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.MOBILIZER);
        while (x != otherX || z != otherZ) {
            IBlockState state = world.getBlockState(new BlockPos(x, pos.getY(), z));
            if (state.getBlock() != locomotive && !world.isAirBlock(new BlockPos(x, pos.getY(), z))) {
                return false;
            }
            x += dx;
            z += dz;
        }
        return true;
    }

    /** Walks the line between the two relays and hands every locomotive its track. */
    private void linkMobilizers() {
        int x = pos.getX();
        int z = pos.getZ();
        int dx = Integer.signum(partnerX - pos.getX());
        int dz = Integer.signum(partnerZ - pos.getZ());
        while (x != partnerX || z != partnerZ) {
            x += dx;
            z += dz;
            TileEntity tile = world.getTileEntity(new BlockPos(x, pos.getY(), z));
            if (tile instanceof TileDevice
                    && ((TileDevice) tile).getKind() == com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.MOBILIZER) {
                TileDevice locomotive = (TileDevice) tile;
                if (!locomotive.isLinked()) {
                    // Head towards the partner relay; the locomotive flips at either end.
                    EnumFacing heading = dx > 0 ? EnumFacing.EAST
                            : dx < 0 ? EnumFacing.WEST
                            : dz > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
                    locomotive.linkTrack(pos.getX(), pos.getZ(), partnerX, partnerZ, heading);
                }
            }
        }
    }

    private void notifyClients() {
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }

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

    private void sparkle() {
        int steps = Math.max(Math.abs(partnerX - pos.getX()), Math.abs(partnerZ - pos.getZ()));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0.0D : (double) i / steps;
            double px = pos.getX() + 0.5D + (partnerX - pos.getX()) * t;
            double pz = pos.getZ() + 0.5D + (partnerZ - pos.getZ()) * t;
            if (world.rand.nextInt(3) == 0) {
                world.spawnParticle(EnumParticleTypes.END_ROD, px, pos.getY() + 1.05D, pz,
                        0.0D, 0.0D, 0.0D);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("HasPartner", hasPartner);
        tag.setInteger("PartnerX", partnerX);
        tag.setInteger("PartnerZ", partnerZ);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        hasPartner = tag.getBoolean("HasPartner");
        partnerX = tag.getInteger("PartnerX");
        partnerZ = tag.getInteger("PartnerZ");
    }
}
