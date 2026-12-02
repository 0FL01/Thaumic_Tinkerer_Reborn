package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.blocks.BlockGas;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Bottled gas (光明气瓶 / 暗影气瓶), ported from 1.7.10 {@code ItemGas}.
 *
 * <p>Releasing drops a level 4 gas block one block above the player's feet; the block
 * then spreads outwards (level 4 to 0, six directions) and the level 0 outer shell stays
 * forever. The bottle is consumed even when there is no room for the gas, as in the
 * original.</p>
 */
public class ItemGas extends ItemBase {

    private final boolean light;

    public ItemGas(String name, boolean light) {
        super(name);
        this.light = light;
        setMaxStackSize(16);
    }

    @Override
    public net.minecraft.util.ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                                       EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        int x = MathHelper.floor(player.posX);
        int y = (int) player.posY + 1;
        int z = MathHelper.floor(player.posZ);
        BlockPos pos = new BlockPos(x, y, z);

        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_ITEM_PICKUP,
                SoundCategory.PLAYERS, 0.5F, 0.4F / (world.rand.nextFloat() * 0.4F + 0.8F));

        if (world.isBlockLoaded(pos) && (world.isAirBlock(pos)
                || world.getBlockState(pos).getBlock().isReplaceable(world, pos))) {
            if (!world.isRemote) {
                world.setBlockState(pos, gas().getDefaultState().withProperty(BlockGas.LEVEL, BlockGas.MAX_LEVEL), 2);
                world.scheduleUpdate(pos, gas(), 10);
            } else {
                player.swingArm(hand);
                // Release burst: light gas sparkles, shadow gas puffs of smoke.
                for (int i = 0; i < 12; i++) {
                    double dx = (world.rand.nextDouble() - 0.5D) * 0.8D;
                    double dy = world.rand.nextDouble() * 0.6D;
                    double dz = (world.rand.nextDouble() - 0.5D) * 0.8D;
                    world.spawnParticle(light ? net.minecraft.util.EnumParticleTypes.END_ROD
                                    : net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL,
                            player.posX + dx, player.posY + 1.2D + dy, player.posZ + dz,
                            0.0D, light ? 0.02D : 0.03D, 0.0D);
                }
            }
        }
        return new net.minecraft.util.ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private net.minecraft.block.Block gas() {
        return light ? ModBlocks.gaseousLight : ModBlocks.gaseousShadow;
    }
}
