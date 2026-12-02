package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Elemental fire (元素之焰).
 *
 * <p>Like the 1.7.10 original it is a real spreading fire: it creeps into any air
 * block next to something it can transmute, converts what it touches, and only
 * dies out once nothing burnable is left around it. Unlike vanilla fire it never
 * hurts entities, water does not put it out, and rain only helps on blocks that
 * can see the sky.</p>
 *
 * <p>Each aspect owns a transmutation table; {@link #decay(int)} sets the odds of a
 * conversion actually producing the result (the rest of the time the block is
 * simply destroyed), which is what gives the order fire its 20-40% ore yield.
 * {@link #broad(Block)} adds a catch-all rule for the air fire ("everything that
 * is not sand becomes sand").</p>
 */
public class BlockInfusedFire extends Block {

    private static final AxisAlignedBB SHAPE =
            new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.0625D, 1.0D);

    private final Map<Block, Block> transformation = new HashMap<>();
    private final String fireName;

    private int decayChance = 1;
    private int spreadAttempts = 10;
    private int spreadRadius = 1;
    private int spreadChance = 3;
    private int tickDelay = 30;
    private boolean extinguishesInRain = true;
    private boolean mergeOreDictionary;
    private boolean oreDictMerged;
    @Nullable
    private Block broadResult;

    public BlockInfusedFire(String name) {
        super(Material.FIRE);
        this.fireName = name;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setHardness(0.0F);
        setLightLevel(1.0F);
        setSoundType(SoundType.CLOTH);
        setTickRandomly(true);
    }

    public String getFireName() {
        return fireName;
    }

    /* ------------------------------------------------------------------ setup */

    public BlockInfusedFire put(Block from, Block to) {
        if (from != null && to != null) {
            transformation.put(from, to);
        }
        return this;
    }

    /** 1 in {@code chance} conversions succeed; the rest of the time the block is destroyed. */
    public BlockInfusedFire decay(int chance) {
        this.decayChance = Math.max(1, chance);
        return this;
    }

    public BlockInfusedFire spread(int attempts, int radius, int chance) {
        this.spreadAttempts = Math.max(1, attempts);
        this.spreadRadius = Math.max(0, radius);
        this.spreadChance = Math.max(1, chance);
        return this;
    }

    public BlockInfusedFire tickDelay(int ticks) {
        this.tickDelay = Math.max(1, ticks);
        return this;
    }

    /** Catch-all: any solid, non-liquid block that is not already this one turns into {@code result}. */
    public BlockInfusedFire broad(Block result) {
        this.broadResult = result;
        return this;
    }

    /** Adds {@code oreXxx -> blockXxx} pairs from the ore dictionary (order fire). */
    public BlockInfusedFire ores() {
        this.mergeOreDictionary = true;
        return this;
    }

    public BlockInfusedFire keepInRain() {
        this.extinguishesInRain = false;
        return this;
    }

    public Map<Block, Block> getTransformation() {
        if (mergeOreDictionary && !oreDictMerged) {
            oreDictMerged = true;
            transformation.putAll(oreDictionaryPairs());
        }
        return transformation;
    }

    /** oreXxx blocks that have a matching blockXxx storage block. */
    private static Map<Block, Block> oreDictionaryPairs() {
        Map<Block, Block> pairs = new HashMap<>();
        String[] names = OreDictionary.getOreNames();
        for (String ore : names) {
            if (ore == null || !ore.startsWith("ore")) {
                continue;
            }
            for (String storage : names) {
                if (storage == null || !storage.startsWith("block") || storage.length() <= 5) {
                    continue;
                }
                // oreCopper <-> blockCopper
                if (!storage.substring(5).equalsIgnoreCase(ore.substring(3))) {
                    continue;
                }
                Block from = blockOf(ore);
                Block to = blockOf(storage);
                if (from != null && to != null && from != to) {
                    pairs.put(from, to);
                }
            }
        }
        return pairs;
    }

    @Nullable
    private static Block blockOf(String oreName) {
        List<ItemStack> stacks = OreDictionary.getOres(oreName);
        if (stacks.isEmpty()) {
            return null;
        }
        ItemStack stack = stacks.get(0);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlock)) {
            return null;
        }
        return ((ItemBlock) stack.getItem()).getBlock();
    }

    /* ------------------------------------------------------------------ logic */

    /** What this fire turns that block into, or null when it cannot burn it. */
    @Nullable
    private Block resultFor(World world, BlockPos pos, IBlockState state) {
        Block result = getTransformation().get(state.getBlock());
        if (result != null) {
            return result;
        }
        if (broadResult == null || state.getBlock() == broadResult) {
            return null;
        }
        if (state.getBlock().isAir(state, world, pos) || state.getMaterial().isLiquid()) {
            return null;
        }
        if (state.getBlock() instanceof BlockInfusedFire || state.getBlock() instanceof BlockFire) {
            return null;
        }
        if (state.getBlockHardness(world, pos) < 0.0F) {
            return null;
        }
        if (world.getTileEntity(pos) != null) {
            return null;
        }
        return broadResult;
    }

    private boolean hasTargetNearby(World world, BlockPos pos) {
        for (EnumFacing facing : EnumFacing.VALUES) {
            BlockPos side = pos.offset(facing);
            // Never touch a chunk we have not loaded: fire must not pull in terrain.
            if (!world.isBlockLoaded(side)) {
                continue;
            }
            if (resultFor(world, side, world.getBlockState(side)) != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.getGameRules().getBoolean("doFireTick")) {
            return;
        }
        if (extinguishesInRain && world.isRaining() && world.canSeeSky(pos)) {
            world.setBlockToAir(pos);
            return;
        }

        spreadFire(world, pos, rand);

        for (EnumFacing facing : EnumFacing.VALUES) {
            BlockPos side = pos.offset(facing);
            if (!world.isBlockLoaded(side)) {
                continue;
            }
            Block result = resultFor(world, side, world.getBlockState(side));
            if (result == null) {
                continue;
            }
            if (rand.nextInt(decayChance) == 0) {
                world.setBlockState(side, result.getDefaultState(), 3);
            } else {
                world.setBlockToAir(side);
            }
        }

        // No fuel left: this patch is done.
        if (!hasTargetNearby(world, pos)) {
            world.setBlockToAir(pos);
            return;
        }
        world.scheduleUpdate(pos, this, tickDelay + rand.nextInt(tickDelay / 2 + 1));
    }

    /** Ignites air blocks that sit next to something this fire can burn. */
    private void spreadFire(World world, BlockPos pos, Random rand) {
        for (int i = 0; i < spreadAttempts; i++) {
            int dx = rand.nextInt(spreadRadius * 2 + 1) - spreadRadius;
            int dz = rand.nextInt(spreadRadius * 2 + 1) - spreadRadius;
            int dy = rand.nextInt(3) - 1;
            if (rand.nextInt(4) == 0) {
                dy++; // fire prefers to climb
            }
            BlockPos target = pos.add(dx, dy, dz);
            if (target.equals(pos) || !world.isBlockLoaded(target) || !world.isAirBlock(target)) {
                continue;
            }
            if (!hasTargetNearby(world, target)) {
                continue;
            }
            if (rand.nextInt(spreadChance) == 0) {
                world.setBlockState(target, getDefaultState(), 3);
            }
        }
    }

    @Override
    public int tickRate(World world) {
        return tickDelay;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        world.scheduleUpdate(pos, this, tickDelay + world.rand.nextInt(10));
    }

    /* ---------------------------------------------------------------- visuals */

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    /** Elemental fire never burns entities, unlike vanilla fire. */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state,
                                  net.minecraft.entity.Entity entity) {
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        if (rand.nextInt(24) == 0) {
            world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    net.minecraft.init.SoundEvents.BLOCK_FIRE_AMBIENT,
                    net.minecraft.util.SoundCategory.BLOCKS,
                    1.0F + rand.nextFloat(), rand.nextFloat() * 0.7F + 0.3F, false);
        }
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + rand.nextDouble();
            double y = pos.getY() + rand.nextDouble() * 0.5D + 0.5D;
            double z = pos.getZ() + rand.nextDouble();
            world.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_LARGE, x, y, z, 0.0D, 0.0D, 0.0D);
        }
    }

    /* --- factory helpers, one per aspect; tables follow the 1.7.10 sources --- */

    /**
     * Air fire (巽风之焰): everything solid crumbles to sand, water bakes into cake,
     * ice melts into glass. Spreads the furthest and the fastest of the six.
     */
    public static BlockInfusedFire air(String name) {
        return new BlockInfusedFire(name)
                .put(Blocks.LOG, Blocks.SAND)
                .put(Blocks.LOG2, Blocks.SAND)
                .put(Blocks.LEAVES, Blocks.SANDSTONE)
                .put(Blocks.LEAVES2, Blocks.SANDSTONE)
                .put(Blocks.ICE, Blocks.GLASS)
                .put(Blocks.WATER, Blocks.CAKE)
                .put(Blocks.FLOWING_WATER, Blocks.CAKE)
                .put(Blocks.DIRT, Blocks.SAND)
                .put(Blocks.GRASS, Blocks.SAND)
                .broad(Blocks.SAND)
                .spread(12, 1, 2)
                .tickDelay(25);
    }

    /**
     * Fire fire (离火之焰): burns the surface into its nether counterpart, water
     * touches turn to obsidian. Hurts nothing that walks through it.
     */
    public static BlockInfusedFire ignis(String name) {
        return new BlockInfusedFire(name)
                .put(Blocks.GRASS, Blocks.NETHERRACK)
                .put(Blocks.DIRT, Blocks.NETHERRACK)
                .put(Blocks.SAND, Blocks.SOUL_SAND)
                .put(Blocks.GRAVEL, Blocks.SOUL_SAND)
                .put(Blocks.CLAY, Blocks.GLOWSTONE)
                .put(Blocks.COAL_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.IRON_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.GOLD_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.DIAMOND_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.EMERALD_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.LAPIS_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.REDSTONE_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.LIT_REDSTONE_ORE, Blocks.QUARTZ_ORE)
                .put(Blocks.LAVA, Blocks.WATER)
                .put(Blocks.FLOWING_LAVA, Blocks.WATER)
                .put(Blocks.WATER, Blocks.OBSIDIAN)
                .put(Blocks.FLOWING_WATER, Blocks.OBSIDIAN)
                .put(Blocks.WHEAT, Blocks.NETHER_WART)
                .put(Blocks.POTATOES, Blocks.NETHER_WART)
                .put(Blocks.CARROTS, Blocks.NETHER_WART)
                .put(Blocks.RED_FLOWER, Blocks.BROWN_MUSHROOM)
                .spread(8, 1, 3)
                .tickDelay(30);
    }

    /** Earth fire (坤地之焰): everything baked down to plain dirt. */
    public static BlockInfusedFire terra(String name) {
        return new BlockInfusedFire(name)
                .put(Blocks.SAND, Blocks.DIRT)
                .put(Blocks.GRAVEL, Blocks.CLAY)
                .put(Blocks.NETHER_BRICK, Blocks.PLANKS)
                .put(Blocks.NETHER_BRICK_FENCE, Blocks.OAK_FENCE)
                .put(Blocks.CACTUS, Blocks.LOG)
                .put(Blocks.SNOW_LAYER, Blocks.TALLGRASS)
                .put(Blocks.STONE, Blocks.DIRT)
                .put(Blocks.COBBLESTONE, Blocks.DIRT)
                .put(Blocks.PLANKS, Blocks.DIRT)
                .put(Blocks.GLASS, Blocks.DIRT)
                .put(Blocks.MOB_SPAWNER, Blocks.IRON_BLOCK)
                .put(Blocks.LOG, Blocks.DIRT)
                .put(Blocks.LOG2, Blocks.DIRT)
                .put(Blocks.LEAVES, Blocks.DIRT)
                .put(Blocks.LEAVES2, Blocks.DIRT)
                .put(Blocks.GRASS, Blocks.DIRT)
                .put(Blocks.STONEBRICK, Blocks.DIRT)
                .put(Blocks.SANDSTONE, Blocks.DIRT)
                .spread(8, 1, 3)
                .tickDelay(30);
    }

    /**
     * Water fire (坎水之焰): the burnt ground freezes into ice or snow and lava sets
     * into obsidian. The ice and snow melt again later, which is why this one can
     * never be fully cleaned up.
     */
    public static BlockInfusedFire aqua(String name) {
        return new BlockInfusedFire(name)
                .put(Blocks.SAND, Blocks.ICE)
                .put(Blocks.NETHERRACK, Blocks.SNOW)
                .put(Blocks.SOUL_SAND, Blocks.ICE)
                .put(Blocks.GLOWSTONE, Blocks.ICE)
                .put(Blocks.LAVA, Blocks.OBSIDIAN)
                .put(Blocks.FLOWING_LAVA, Blocks.OBSIDIAN)
                .put(Blocks.DIRT, Blocks.SNOW)
                .put(Blocks.GRASS, Blocks.SNOW)
                .put(Blocks.STONE, Blocks.ICE)
                .put(Blocks.COBBLESTONE, Blocks.ICE)
                .put(Blocks.SNOW_LAYER, Blocks.SNOW)
                .spread(8, 1, 3)
                .tickDelay(30);
    }

    /**
     * Order fire (秩序之焰): ores condense into their storage block, at a 1 in 3
     * success rate. The safest and most useful of the six.
     */
    public static BlockInfusedFire ordo(String name) {
        return new BlockInfusedFire(name)
                .put(Blocks.REDSTONE_ORE, Blocks.REDSTONE_BLOCK)
                .put(Blocks.LIT_REDSTONE_ORE, Blocks.REDSTONE_BLOCK)
                .put(Blocks.LAPIS_ORE, Blocks.LAPIS_BLOCK)
                .put(Blocks.IRON_ORE, Blocks.IRON_BLOCK)
                .put(Blocks.EMERALD_ORE, Blocks.EMERALD_BLOCK)
                .put(Blocks.DIAMOND_ORE, Blocks.DIAMOND_BLOCK)
                .put(Blocks.COAL_ORE, Blocks.COAL_BLOCK)
                .put(Blocks.GOLD_ORE, Blocks.GOLD_BLOCK)
                .put(Blocks.QUARTZ_ORE, Blocks.QUARTZ_BLOCK)
                .ores()
                .decay(3)
                .spread(6, 1, 4)
                .tickDelay(30);
    }

    /**
     * Entropy fire (混沌之焰): every other elemental fire collapses back into plain
     * fire, which is the only way to put them out for good.
     */
    public static BlockInfusedFire perditio(String name, Block... otherFires) {
        BlockInfusedFire fire = new BlockInfusedFire(name);
        for (Block other : otherFires) {
            fire.put(other, Blocks.FIRE);
        }
        return fire.spread(8, 1, 3).tickDelay(25);
    }
}
