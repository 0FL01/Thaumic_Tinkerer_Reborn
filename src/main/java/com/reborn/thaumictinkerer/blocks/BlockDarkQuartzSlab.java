package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Dark quartz slab, both halves; the double variant has no item form. */
public class BlockDarkQuartzSlab extends BlockSlab {

    public static final PropertyEnum<Variant> VARIANT = PropertyEnum.create("variant", Variant.class);

    private final boolean doubleSlab;

    public BlockDarkQuartzSlab(String name, boolean doubleSlab) {
        super(Material.ROCK);
        this.doubleSlab = doubleSlab;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        // The double slab is a separate block but the same block in the world: it must
        // borrow the single slab's name, otherwise TOP and friends print the registry
        // key for any two slabs stacked together.
        String key = name.endsWith("_double_slab")
                ? name.substring(0, name.length() - "_double_slab".length())
                : name;
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + key);
        setHardness(3.0F);
        setResistance(10.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 1);
        IBlockState state = blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT);
        if (!doubleSlab) {
            state = state.withProperty(HALF, EnumBlockHalf.BOTTOM);
        }
        setDefaultState(state);
    }

    @Override
    public boolean isDouble() {
        return doubleSlab;
    }

    @Override
    public IProperty<?> getVariantProperty() {
        return VARIANT;
    }

    @Override
    public Comparable<?> getTypeForItem(ItemStack stack) {
        return Variant.DEFAULT;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = getDefaultState().withProperty(VARIANT, Variant.DEFAULT);
        if (!doubleSlab) {
            state = state.withProperty(HALF, (meta & 8) == 0 ? EnumBlockHalf.BOTTOM : EnumBlockHalf.TOP);
        }
        return state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        if (doubleSlab) {
            return 0;
        }
        return state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return doubleSlab
                ? new BlockStateContainer(this, VARIANT)
                : new BlockStateContainer(this, HALF, VARIANT);
    }

    @Override
    public String getTranslationKey(int meta) {
        return super.getTranslationKey();
    }

    @Override
    public boolean doesSideBlockRendering(IBlockState state, net.minecraft.world.IBlockAccess world,
                                          BlockPos pos, EnumFacing face) {
        if (doubleSlab) {
            return true;
        }
        EnumFacing side = face.getOpposite();
        return side == EnumFacing.UP && state.getValue(HALF) == EnumBlockHalf.TOP
                || side == EnumFacing.DOWN && state.getValue(HALF) == EnumBlockHalf.BOTTOM;
    }

    public enum Variant implements IStringSerializable {
        DEFAULT;

        @Override
        public String getName() {
            return "default";
        }
    }
}
