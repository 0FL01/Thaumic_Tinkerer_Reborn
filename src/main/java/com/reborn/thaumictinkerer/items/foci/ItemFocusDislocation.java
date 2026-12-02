package com.reborn.thaumictinkerer.items.foci;

import com.reborn.thaumictinkerer.blocks.BlockGuard;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.tiles.TileGuard;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

/**
 * Wand Focus: Dislocation. First cast wraps the targeted block in the yellow
 * guard film: the real block (state + tile NBT) is frozen inside a BlockGuard
 * tile and loses all of its behaviour. A second cast on any other position
 * releases the block above that position, byte-identical to when it was
 * swallowed. Unbreakable blocks can be moved too; only bedrock is excluded.
 * ORDER 5 + ENTROPY 5 vis per cast.
 */
public class ItemFocusDislocation extends FocusBase {

    private static final String TAG_GUARD_POS = "guardPos";
    private static final AspectList COST = new AspectList()
            .add(Aspect.ENTROPY, 5).add(Aspect.ORDER, 5);

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0xFFB200;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "DISLOCATION";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        if (world.isRemote || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || !(wandStack.getItem() instanceof ItemWandCasting)) {
            return wandStack;
        }
        ItemWandCasting wand = (ItemWandCasting) wandStack.getItem();
        ItemStack focus = wand.getFocusItem(wandStack);
        if (focus.isEmpty()) {
            return wandStack;
        }

        NBTTagCompound tag = focus.hasTagCompound()
                ? focus.getTagCompound() : new NBTTagCompound();
        String pending = tag.getString(TAG_GUARD_POS);
        if (!pending.isEmpty()) {
            // Second cast: release the guarded block above the clicked spot.
            release(wand, wandStack, focus, tag, pending, world, player, hit.getBlockPos());
        } else {
            // First cast: swallow the targeted block into the film.
            guard(wand, wandStack, focus, tag, world, player, hit.getBlockPos());
        }
        return wandStack;
    }

    // ------------------------------------------------------------------ //

    private static void guard(ItemWandCasting wand, ItemStack wandStack, ItemStack focus,
                              NBTTagCompound tag, World world, EntityPlayer player,
                              BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block == Blocks.AIR || block == Blocks.BEDROCK || block instanceof BlockGuard
                || block instanceof BlockDoor || block instanceof BlockBed
                || block instanceof BlockDoublePlant
                || ThaumcraftApi.portableHoleBlackList.contains(block)
                || !consume(wandStack, player, COST, true)) {
            return;
        }

        TileEntity tile = world.getTileEntity(pos);
        TileGuard guard = new TileGuard();
        NBTTagCompound stateTag = new NBTTagCompound();
        NBTUtil.writeBlockState(stateTag, state);
        guard.stateTag = stateTag;
        if (tile != null) {
            guard.tileTag = tile.writeToNBT(new NBTTagCompound());
        }
        guard.owner = player.getUniqueID().toString();
        world.removeTileEntity(pos);
        world.setBlockState(pos, ModBlocks.guard.getDefaultState(), 3);
        world.setTileEntity(pos, guard);

        tag.setString(TAG_GUARD_POS, pos.getX() + "," + pos.getY() + "," + pos.getZ());
        focus.setTagCompound(tag);
        wand.setFocus(wandStack, focus);

        burst(world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                EnumParticleTypes.PORTAL);
        world.playSound(null, pos, SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                SoundCategory.PLAYERS, 0.7F, 0.7F);
    }

    private static void release(ItemWandCasting wand, ItemStack wandStack, ItemStack focus,
                                NBTTagCompound tag, String pending, World world,
                                EntityPlayer player, BlockPos clicked) {
        BlockPos guardPos = parse(pending);
        if (guardPos == null || !(world.getBlockState(guardPos).getBlock() instanceof BlockGuard)
                || !(world.getTileEntity(guardPos) instanceof TileGuard)) {
            // The film was lost (creative mining, chunk reset); forget it.
            tag.removeTag(TAG_GUARD_POS);
            focus.setTagCompound(tag);
            wand.setFocus(wandStack, focus);
            return;
        }
        // Clicking the film itself releases the block where it stands.
        BlockPos dest = world.getBlockState(clicked).getBlock() instanceof BlockGuard
                ? guardPos : clicked.up();
        IBlockState destState = world.getBlockState(dest);
        if (!destState.getBlock().isReplaceable(world, dest)) {
            return;
        }
        if (!consume(wandStack, player, COST, true)) {
            return;
        }

        TileGuard guard = (TileGuard) world.getTileEntity(guardPos);
        if (guard.stateTag == null || !guard.stateTag.hasKey("Name", 8)) {
            // Broken snapshot (legacy save or desync): dissolve the film instead of crashing.
            world.removeTileEntity(guardPos);
            world.setBlockToAir(guardPos);
            tag.removeTag(TAG_GUARD_POS);
            focus.setTagCompound(tag);
            wand.setFocus(wandStack, focus);
            world.playSound(null, guardPos, SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                    SoundCategory.PLAYERS, 0.7F, 0.5F);
            return;
        }
        IBlockState state = NBTUtil.readBlockState(guard.stateTag);
        if (state.getBlock() == Blocks.AIR) {
            state = Blocks.STONE.getDefaultState();
        }
        world.setBlockState(dest, state, 3);
        NBTTagCompound tileTag = guard.tileTag;
        if (tileTag != null && !tileTag.isEmpty()) {
            NBTTagCompound placed = tileTag.copy();
            placed.setInteger("x", dest.getX());
            placed.setInteger("y", dest.getY());
            placed.setInteger("z", dest.getZ());
            TileEntity tile = TileEntity.create(world, placed);
            if (tile != null) {
                world.setTileEntity(dest, tile);
            }
        }
        world.removeTileEntity(guardPos);
        world.setBlockToAir(guardPos);

        tag.removeTag(TAG_GUARD_POS);
        focus.setTagCompound(tag);
        wand.setFocus(wandStack, focus);

        burst(world, dest.getX() + 0.5D, dest.getY() + 0.5D, dest.getZ() + 0.5D,
                EnumParticleTypes.PORTAL);
        world.playSound(null, dest, SoundEvents.ENTITY_ENDERMEN_TELEPORT,
                SoundCategory.PLAYERS, 0.7F, 1.0F);
    }

    private static BlockPos parse(String stored) {
        String[] parts = stored.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
