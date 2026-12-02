package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.blocks.BlockGas;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Gas remover: right click clears every gas block (light or shadow) inside the
 * chunk the player is standing in. The nitor wisp above a carrier's head is
 * left alone -- it is not bottle smoke and it rebuilds itself anyway.
 */
public class ItemGasRemover extends ItemBase {

    public ItemGasRemover() {
        super("gas_remover");
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            int baseX = player.chunkCoordX << 4;
            int baseZ = player.chunkCoordZ << 4;
            int cleared = 0;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = 0; y < 256; y++) {
                        BlockPos pos = new BlockPos(baseX + x, y, baseZ + z);
                        if (!world.isBlockLoaded(pos)) {
                            continue;
                        }
                        if (world.getBlockState(pos).getBlock() instanceof BlockGas) {
                            world.setBlockToAir(pos);
                            cleared++;
                        }
                    }
                }
            }
            if (cleared > 0) {
                world.playSound(null, player.posX, player.posY, player.posZ,
                        net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.PLAYERS, 0.3F, 1.0F);
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
