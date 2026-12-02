package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemInfusedGrain;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.registry.ModItems;
import com.reborn.thaumictinkerer.tiles.TileInfusedCrop;
import com.reborn.thaumictinkerer.tiles.TileInfusedSoil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Imbued crop; one instance per primal aspect, all sharing the same growth logic.
 *
 * <p>The block's aspect is the block itself, so "breeding" a new aspect means
 * swapping the crop block. Each crop carries a {@link TileInfusedCrop} that records
 * how strongly its neighbours pull it towards their aspect; at twenty points it
 * fuses and becomes that aspect.</p>
 */
public class BlockInfusedCrop extends BlockBush implements IGrowable {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 7);

    private static final AxisAlignedBB[] SHAPES = new AxisAlignedBB[8];
    private static final EnumFacing[] SIDES = {
            EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST
    };
    /** Chance a growing crop siphons tendency points out of a neighbour, per the manual. */
    private static final float SIPHON_CHANCE = 0.359F;

    static {
        for (int i = 0; i < 8; i++) {
            double h = 0.125D * (i + 2);
            SHAPES[i] = new AxisAlignedBB(0.1875D, 0.0D, 0.1875D, 0.8125D, h, 0.8125D);
        }
    }

    private final int meta;

    public BlockInfusedCrop(String name, int meta) {
        super(net.minecraft.block.material.Material.PLANTS);
        this.meta = meta;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setHardness(0.0F);
        setSoundType(SoundType.PLANT);
        setTickRandomly(true);
        setDefaultState(blockState.getBaseState().withProperty(AGE, 0));
    }

    public int getMeta() {
        return meta;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(AGE, MathHelper.clamp(meta, 0, 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.FARMLAND || block == ModBlocks.infusedSoil;
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        return canSustainBush(world.getBlockState(pos.down()));
    }

    /* ----------------------------------------------------------- tile entity */

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileInfusedCrop();
    }

    /* ---------------------------------------------------------------- growth */

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        super.updateTick(world, pos, state, rand);
        if (world.isRemote) {
            return;
        }
        if (world.getLightFromNeighbors(pos.up()) >= 9) {
            int age = state.getValue(AGE);
            if (age < 7 && rand.nextInt(7) == 0) {
                world.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
            }
        }
        if (rand.nextInt(2) == 0) {
            socialise(world, pos, state, rand);
        }
    }

    /**
     * Neighbour influence: a crop slowly takes on the aspect of the crops around it,
     * can siphon their accumulated tendency, and fuses once it holds 20 points.
     */
    private void socialise(World world, BlockPos pos, IBlockState state, Random rand) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof TileInfusedCrop)) {
            return;
        }
        TileInfusedCrop crop = (TileInfusedCrop) tile;
        // Air is the sensitive aspect: its crops are swayed more easily.
        boolean sensitive = meta == 0;
        for (EnumFacing side : SIDES) {
            BlockPos otherPos = pos.offset(side);
            IBlockState otherState = world.getBlockState(otherPos);
            if (!(otherState.getBlock() instanceof BlockInfusedCrop)) {
                continue;
            }
            int aspect = ((BlockInfusedCrop) otherState.getBlock()).getMeta();
            if (aspect == meta) {
                continue;
            }
            // A neighbour can only push five points at a time.
            if (rand.nextInt(sensitive ? 1 : 2) == 0) {
                crop.add(aspect, 5);
            }
            // Siphoning only pulls points that already exist on the neighbour.
            if (rand.nextFloat() < SIPHON_CHANCE) {
                TileEntity neighbour = world.getTileEntity(otherPos);
                if (neighbour instanceof TileInfusedCrop) {
                    TileInfusedCrop donor = (TileInfusedCrop) neighbour;
                    int source = donor.strongest();
                    if (source >= 0 && source != meta) {
                        int taken = donor.take(source, 5);
                        if (taken > 0) {
                            crop.add(source, taken);
                        }
                    }
                }
            }
        }
        int fused = crop.fused();
        if (fused >= 0 && fused != meta) {
            // Re-read the state: growth may have advanced the age this very tick.
            convert(world, pos, world.getBlockState(pos), fused);
        }
    }

    /** Swaps this crop for the given aspect's crop, keeping the growth stage. */
    public static void convert(World world, BlockPos pos, IBlockState state, int aspect) {
        Block target = cropFor(aspect);
        if (target == null || target == state.getBlock()) {
            return;
        }
        int age = state.getValue(AGE);
        world.setBlockState(pos, target.getDefaultState().withProperty(AGE, age), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileInfusedCrop) {
            ((TileInfusedCrop) tile).clear();
        }
        world.playEvent(2005, pos, 0);
    }

    public static Block cropFor(int aspect) {
        switch (Math.max(0, Math.min(3, aspect))) {
            case 1:
                return ModBlocks.infusedCropIgnis;
            case 2:
                return ModBlocks.infusedCropTerra;
            case 3:
                return ModBlocks.infusedCropAqua;
            default:
                return ModBlocks.infusedCropAer;
        }
    }

    /* --------------------------------------------------------------- harvest */

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state,
                             @Nullable TileEntity tile, ItemStack stack) {
        super.harvestBlock(world, player, pos, state, tile, stack);
        if (world.isRemote || state.getValue(AGE) < 7) {
            return;
        }
        // Ripe crops leave their aspect behind in the soil. Earth leaves the most.
        TileEntity below = world.getTileEntity(pos.down());
        if (below instanceof TileInfusedSoil) {
            int amount = meta == 2 ? 6 : 3;
            ((TileInfusedSoil) below).add(meta, amount);
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        int age = state.getValue(AGE);
        // Breaking an unripe crop only yields its seed; a ripe one yields one
        // seed plus 1 grain (75%) or 2 grains (25%).
        drops.add(new ItemStack(ModItems.infusedSeeds, 1, meta));
        if (age >= 7) {
            World realWorld = world instanceof World ? (World) world : null;
            Random rand = realWorld == null ? new Random() : realWorld.rand;
            drops.add(ItemInfusedGrain.stack(meta, rand.nextFloat() < 0.25F ? 2 : 1));
        }
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(ModItems.infusedSeeds, 1, meta);
    }

    /* -------------------------------------------------------------- bonemeal */

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return state.getValue(AGE) < 7;
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        int age = state.getValue(AGE);
        int step = MathHelper.getInt(rand, 1, 3);
        IBlockState grown = state.withProperty(AGE, Math.min(7, age + step));
        world.setBlockState(pos, grown, 2);
        if (!world.isRemote) {
            // Bonemeal also stirs the neighbours: the fast way to breed a new aspect.
            socialise(world, pos, grown, rand);
        }
    }
}
