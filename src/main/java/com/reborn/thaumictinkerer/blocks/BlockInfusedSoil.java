package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.tiles.TileInfusedSoil;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;

import javax.annotation.Nullable;

/**
 * Tilled soil that never turns back to dirt and never gets trampled.
 *
 * <p>It also remembers which aspects have been harvested off it: every ripe crop
 * leaves residue behind, and residue is what sways the next crop planted here.</p>
 */
public class BlockInfusedSoil extends Block {

    /** Lang keys of the four primal aspects, in seed metadata order. */
    private static final String[] ASPECT_KEYS = {
            "ttmisc.aspect.aer", "ttmisc.aspect.ignis", "ttmisc.aspect.terra", "ttmisc.aspect.aqua"
    };

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.9375D, 1.0D);

    public BlockInfusedSoil() {
        super(Material.GROUND);
        setRegistryName(ThaumicTinkererReborn.MODID, "infused_soil");
        setTranslationKey(ThaumicTinkererReborn.MODID + ".infused_soil");
        setHardness(0.6F);
        setResistance(3.0F);
        setSoundType(SoundType.GROUND);
        setHarvestLevel("shovel", 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
                                   IPlantable plantable) {
        EnumPlantType type = plantable.getPlantType(world, pos.up());
        return type == EnumPlantType.Crop || type == EnumPlantType.Plains;
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        // No trampling: infused soil keeps its shape.
        entity.fall(fallDistance, 1.0F);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    /* -------------------------------------------------------- aspect residue */

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileInfusedSoil();
    }

    /** Sneak + right click reports the residue stored in this block. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) {
            return false;
        }
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileInfusedSoil) {
                player.sendStatusMessage(residueMessage((TileInfusedSoil) tile), false);
            }
        }
        return true;
    }

    private static ITextComponent residueMessage(TileInfusedSoil soil) {
        ITextComponent message = new TextComponentTranslation("ttmisc.soil.residue");
        boolean any = false;
        for (int aspect = 0; aspect < ASPECT_KEYS.length; aspect++) {
            int amount = soil.get(aspect);
            if (amount <= 0) {
                continue;
            }
            any = true;
            message.appendSibling(new TextComponentString(" "));
            message.appendSibling(new TextComponentTranslation(ASPECT_KEYS[aspect]));
            message.appendSibling(new TextComponentString(" " + amount));
        }
        return any ? message : new TextComponentTranslation("ttmisc.soil.clean");
    }
}
