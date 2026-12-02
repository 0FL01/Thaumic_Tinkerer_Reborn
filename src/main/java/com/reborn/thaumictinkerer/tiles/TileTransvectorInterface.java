package com.reborn.thaumictinkerer.tiles;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;

/**
 * Forwards the linked tile's inventory, aspect container and essentia pipes to
 * this block. No external mod APIs (BC/CoFH/CC/OC) are kept: 1.12.2 uses
 * capabilities, which are forwarded generically at the bottom of this class.
 */
public class TileTransvectorInterface extends TileTransvector
        implements IInventory, IAspectContainer, IEssentiaTransport {

    @Override
    public int getMaxDistance() {
        return 4;
    }

    @Override
    public void markDirty() {
        super.markDirty();
        TileEntity tile = getTile();
        if (tile != null) {
            tile.markDirty();
        }
    }

    // ---- IInventory -------------------------------------------------------

    @Override
    public int getSizeInventory() {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).getSizeInventory() : 0;
    }

    @Override
    public boolean isEmpty() {
        return getSizeInventory() == 0;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).getStackInSlot(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).decrStackSize(index, count) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).removeStackFromSlot(index) : ItemStack.EMPTY;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        TileEntity tile = getTile();
        if (tile instanceof IInventory) {
            ((IInventory) tile).setInventorySlotContents(index, stack);
        }
    }

    @Override
    public int getInventoryStackLimit() {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).getInventoryStackLimit() : 0;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        TileEntity tile = getTile();
        return tile instanceof IInventory && ((IInventory) tile).isUsableByPlayer(player);
    }

    @Override
    public void openInventory(EntityPlayer player) {
        TileEntity tile = getTile();
        if (tile instanceof IInventory) {
            ((IInventory) tile).openInventory(player);
        }
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        TileEntity tile = getTile();
        if (tile instanceof IInventory) {
            ((IInventory) tile).closeInventory(player);
        }
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        TileEntity tile = getTile();
        return tile instanceof IInventory && ((IInventory) tile).isItemValidForSlot(index, stack);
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
        TileEntity tile = getTile();
        if (tile instanceof IInventory) {
            ((IInventory) tile).clear();
        }
    }

    @Override
    public String getName() {
        TileEntity tile = getTile();
        return tile instanceof IInventory ? ((IInventory) tile).getName() : "tt4.container.interface";
    }

    @Override
    public boolean hasCustomName() {
        TileEntity tile = getTile();
        return tile instanceof IInventory && ((IInventory) tile).hasCustomName();
    }

    // ---- IAspectContainer -------------------------------------------------

    @Override
    public AspectList getAspects() {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer ? ((IAspectContainer) tile).getAspects() : null;
    }

    @Override
    public void setAspects(AspectList aspects) {
        TileEntity tile = getTile();
        if (tile instanceof IAspectContainer) {
            ((IAspectContainer) tile).setAspects(aspects);
        }
    }

    @Override
    public boolean doesContainerAccept(Aspect aspect) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer && ((IAspectContainer) tile).doesContainerAccept(aspect);
    }

    @Override
    public int addToContainer(Aspect aspect, int amount) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer ? ((IAspectContainer) tile).addToContainer(aspect, amount) : amount;
    }

    @Override
    public boolean takeFromContainer(Aspect aspect, int amount) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer && ((IAspectContainer) tile).takeFromContainer(aspect, amount);
    }

    @Override
    @Deprecated
    public boolean takeFromContainer(AspectList aspects) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer && ((IAspectContainer) tile).takeFromContainer(aspects);
    }

    @Override
    public boolean doesContainerContainAmount(Aspect aspect, int amount) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer && ((IAspectContainer) tile).doesContainerContainAmount(aspect, amount);
    }

    @Override
    @Deprecated
    public boolean doesContainerContain(AspectList aspects) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer && ((IAspectContainer) tile).doesContainerContain(aspects);
    }

    @Override
    public int containerContains(Aspect aspect) {
        TileEntity tile = getTile();
        return tile instanceof IAspectContainer ? ((IAspectContainer) tile).containerContains(aspect) : 0;
    }

    // ---- IEssentiaTransport -----------------------------------------------

    @Override
    public boolean isConnectable(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport && ((IEssentiaTransport) tile).isConnectable(facing);
    }

    @Override
    public boolean canInputFrom(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport && ((IEssentiaTransport) tile).canInputFrom(facing);
    }

    @Override
    public boolean canOutputTo(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport && ((IEssentiaTransport) tile).canOutputTo(facing);
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {
        TileEntity tile = getTile();
        if (tile instanceof IEssentiaTransport) {
            ((IEssentiaTransport) tile).setSuction(aspect, amount);
        }
    }

    @Override
    public Aspect getSuctionType(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport ? ((IEssentiaTransport) tile).getSuctionType(facing) : null;
    }

    @Override
    public int getSuctionAmount(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport ? ((IEssentiaTransport) tile).getSuctionAmount(facing) : 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport
                ? ((IEssentiaTransport) tile).takeEssentia(aspect, amount, facing) : 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport
                ? ((IEssentiaTransport) tile).addEssentia(aspect, amount, facing) : amount;
    }

    @Override
    public Aspect getEssentiaType(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport ? ((IEssentiaTransport) tile).getEssentiaType(facing) : null;
    }

    @Override
    public int getEssentiaAmount(EnumFacing facing) {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport ? ((IEssentiaTransport) tile).getEssentiaAmount(facing) : 0;
    }

    @Override
    public int getMinimumSuction() {
        TileEntity tile = getTile();
        return tile instanceof IEssentiaTransport ? ((IEssentiaTransport) tile).getMinimumSuction() : 0;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    // ---- Capabilities (items / fluids) ------------------------------------

    @Override
    public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
        TileEntity tile = getTile();
        return tile != null && tile.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
        TileEntity tile = getTile();
        return tile == null ? null : tile.getCapability(capability, facing);
    }
}
