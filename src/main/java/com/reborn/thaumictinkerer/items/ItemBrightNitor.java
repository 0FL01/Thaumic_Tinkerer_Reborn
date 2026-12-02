package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.registry.ModBlocks;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Bright Nitor (超能闪耀之光), following the official 1.12.2 port
 * ({@code ItemEnergeticNitor}): while the item sits in a player's inventory it
 * places an invisible nitor-gas block one block above their feet every tick.
 * The block (light 15, no collision, no particles) dies two seconds after no
 * carrier stands next to it, can be replaced by placing a block into it and is
 * overwritten by a gas-phial cloud. It has no right-click use.
 */
public class ItemBrightNitor extends ItemBase {

    public ItemBrightNitor() {
        super("bright_nitor");
        setMaxStackSize(1);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int itemSlot, boolean isSelected) {
        if (world.isRemote || !(entity instanceof EntityPlayer)) {
            return;
        }
        int x = MathHelper.floor(entity.posX);
        int y = (int) entity.posY + 1;
        int z = MathHelper.floor(entity.posZ);
        if (y < 0 || y > 255) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(pos)) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock().isAir(state, world, pos) || state.getBlock() == ModBlocks.nitorGas) {
            world.setBlockState(pos, ModBlocks.nitorGas.getDefaultState(), 2);
        }
    }
}
