package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.tiles.TileGuard;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * The yellow membrane of the Dislocation focus. A guarded block is swapped for
 * this block, whose tile stores the original state and tile NBT untouched.
 * While guarded the block has none of its original behaviour -- exactly the
 * Mekanism cardboard-box semantics the spec asks for. The block itself is
 * unbreakable: the only way out is casting Dislocation on it again.
 */
public class BlockGuard extends BlockContainer {

    public BlockGuard() {
        super(Material.GLASS);
        setRegistryName(ThaumicTinkererReborn.MODID, "guard");
        setTranslationKey(ThaumicTinkererReborn.MODID + ".guard");
        setBlockUnbreakable();
        setResistance(6000000.0F);
        setLightOpacity(0);
    }

    @Override
    public TileGuard createNewTileEntity(World world, int meta) {
        return new TileGuard();
    }

    /** Cosmetic film only: right-clicks pass through to the held wand focus. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    net.minecraft.entity.player.EntityPlayer player,
                                    net.minecraft.util.EnumHand hand,
                                    net.minecraft.util.EnumFacing facing, float hitX, float hitY, float hitZ) {
        return false;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    /**
     * Creative players break the film unconditionally. Everyone else can only
     * break their own film; a film cast by another player is untouchable, so
     * the swallowed block cannot be stolen or destroyed.
     */
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   net.minecraft.entity.player.EntityPlayer player,
                                   boolean willHarvest) {
        if (player != null && !player.capabilities.isCreativeMode) {
            TileEntity tile = world.getTileEntity(pos);
            String owner = tile instanceof TileGuard ? ((TileGuard) tile).owner : "";
            if (!owner.equals(player.getUniqueID().toString())) {
                if (!world.isRemote) {
                    player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                            "\u00a7c\u8fd9\u4e2a\u65b9\u5757\u88ab\u4ed6\u4eba\u7684\u6cd5\u6756\u5b88\u62a4\u7740"), true);
                }
                return false;
            }
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    /** No directional shading: the film reads as one continuous membrane. */
    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world,
                                        BlockPos pos, net.minecraft.util.EnumFacing side) {
        return true;
    }
}
