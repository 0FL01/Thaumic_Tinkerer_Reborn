package com.reborn.thaumictinkerer.blocks;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import com.reborn.thaumictinkerer.tiles.TileRelay;
import com.reborn.thaumictinkerer.tiles.TileTablet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** One block class for every Thaumic Tinkerer device; behaviour lives in TileDevice. */
public class BlockDevice extends BlockContainer {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public enum Kind {
        ENCHANTER("enchanter", 3.0F, 4),
        ANIMATION_TABLET("animation_tablet", 3.0F, 2),
        REPAIRER("repairer", 3.0F, 4),
        MAGNET("magnet", 3.0F, 4),
        MOB_MAGNET("mob_magnet", 3.0F, 4),
        FUNNEL("funnel", 3.0F, 4),
        DISLOCATOR("dislocator", 3.0F, 4),
        PLATFORM("platform", 1.0F, 0),
        SPAWNER("spawner", 5.0F, 2),
        WARP_GATE("warp_gate", 5.0F, 8),
        MOBILIZER("mobilizer", 3.0F, 4),
        MOBILIZER_RELAY("mobilizer_relay", 3.0F, 4),
        FORCEFIELD("forcefield", -1.0F, 4);

        public final String id;
        public final float hardness;
        public final int light;

        Kind(String id, float hardness, int light) {
            this.id = id;
            this.hardness = hardness;
            this.light = light;
        }
    }

    private final Kind kind;

    public BlockDevice(Kind kind) {
        super(Material.IRON);
        this.kind = kind;
        setRegistryName(ThaumicTinkererReborn.MODID, kind.id);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + kind.id);
        setHardness(kind.hardness);
        setResistance(10.0F);
        setLightLevel(kind.light / 15.0F);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        if (kind == Kind.FORCEFIELD) {
            setBlockUnbreakable();
            setResistance(6000000.0F);
        }
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        switch (kind) {
            case ENCHANTER:
                return new TileEnchanter();
            case ANIMATION_TABLET:
                return new TileTablet();
            case MOBILIZER_RELAY:
                return new TileRelay();
            default:
                return new TileDevice(kind);
        }
    }

    /**
     * Shapes that are purely a TESR model with no baked cube underneath. The
     * mobilizer stays TESR-drawn because its disguise needs to replace the
     * whole cube (Forge 1.12.2 has no per-tile render-type hook); its relay is
     * a plain baked cube like the funnel.
     */
    private boolean tesrOnly() {
        // Block's own constructor queries isOpaqueCube() before this.kind is assigned.
        if (kind == null) {
            return false;
        }
        switch (kind) {
            case MAGNET:
            case MOB_MAGNET:
            case REPAIRER:
                return true;
            default:
                return false;
        }
    }

    /**
     * Blocks whose baked model is NOT a full cube (the animation tablet and the
     * necromancy altar are two-pixel plates). They must not claim opacity, or
     * Minecraft culls the touching faces of the neighbouring blocks and holes
     * appear in the world around them.
     */
    private boolean nonCube() {
        if (tesrOnly()) {
            return true;
        }
        return kind != null && (kind == Kind.ANIMATION_TABLET || kind == Kind.SPAWNER);
    }

    private static final AxisAlignedBB PLATE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.125D, 1.0D);
    private static final AxisAlignedBB MAGNET_SHAPE =
            new AxisAlignedBB(0.0625D, 0.0D, 0.0625D, 0.9375D, 0.125D, 0.9375D);

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return tesrOnly() ? EnumBlockRenderType.INVISIBLE : EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return kind != Kind.FORCEFIELD && !nonCube();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return kind != Kind.FORCEFIELD && !nonCube();
    }

    @Override
    public boolean isNormalCube(IBlockState state, IBlockAccess world, BlockPos pos) {
        return kind != Kind.FORCEFIELD && !nonCube();
    }

    @Override
    public int getLightOpacity(IBlockState state) {
        return nonCube() ? 0 : super.getLightOpacity(state);
    }

    @Nullable
    /**
     * The funnel's texture has fully transparent pixels; on the default solid
     * layer they render as black, so it must go through cutout like the
     * original. The other device textures are fully opaque.
     */
    @Override
    public BlockRenderLayer getRenderLayer() {
        return kind == Kind.FUNNEL ? BlockRenderLayer.CUTOUT : super.getRenderLayer();
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (kind == Kind.FORCEFIELD && !isPowered(world, pos)) {
            return NULL_AABB;
        }
        // The celestial platform (仙域平台) and the levitational platform (悬浮平台)
        // let a sneaking player walk straight through instead of being blocked.
        // The box is grown a little so a sneaking player walking up to the face
        // is already considered "in" (their bounding box only touches the face
        // otherwise, and vanilla would then still stop them).
        if ((kind == Kind.MOBILIZER || kind == Kind.PLATFORM) && world instanceof World) {
            AxisAlignedBB blockBox = new AxisAlignedBB(pos).grow(0.25D);
            for (EntityPlayer player : ((World) world).playerEntities) {
                if (player.isSneaking() && player.getEntityBoundingBox().intersects(blockBox)) {
                    return NULL_AABB;
                }
            }
        }
        return getBoundingBox(state, world, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (kind) {
            case MAGNET:
            case MOB_MAGNET:
                return MAGNET_SHAPE;
            case ANIMATION_TABLET:
            case SPAWNER:
                return PLATE;
            default:
                return super.getBoundingBox(state, world, pos);
        }
    }

    private static boolean isPowered(IBlockAccess world, BlockPos pos) {
        return world instanceof World && ((World) world).isBlockPowered(pos);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileDevice && kind == Kind.ENCHANTER) {
            // Worlds saved before the GUI existed still hold the old generic tile.
            if (!world.isRemote) {
                world.removeTileEntity(pos);
                world.setTileEntity(pos, new TileEnchanter());
            }
            tile = world.getTileEntity(pos);
        }
        if (tile instanceof TileEnchanter) {
            if (player.isSneaking()) {
                return false;
            }
            if (!world.isRemote) {
                player.openGui(ThaumicTinkererReborn.instance, 3, world,
                        pos.getX(), pos.getY(), pos.getZ());
            }
            return true;
        }
        if (kind == Kind.ANIMATION_TABLET && tile instanceof TileDevice) {
            // Old saves still carry the generic tile; swap it for the tablet one.
            ItemStack legacy = ((TileDevice) tile).getStored();
            world.removeTileEntity(pos);
            TileTablet fresh = new TileTablet();
            world.setTileEntity(pos, fresh);
            if (!legacy.isEmpty()) {
                fresh.setInventorySlotContents(TileTablet.SLOT, legacy);
            }
            tile = world.getTileEntity(pos);
        }
        if (tile instanceof TileTablet) {
            if (!world.isRemote) {
                if (!player.getHeldItem(hand).isEmpty()
                        && player.getHeldItem(hand).getItem() instanceof thaumcraft.common.items.wands.ItemWandCasting) {
                    // A wand turns the tablet instead of opening it.
                    world.setBlockState(pos, state.withProperty(FACING,
                            state.getValue(FACING).rotateY()), 3);
                    world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_WOOD_BUTTON_CLICK_ON,
                            net.minecraft.util.SoundCategory.BLOCKS, 0.6F, 1.0F);
                    return true;
                }
                player.openGui(ThaumicTinkererReborn.instance, 4, world,
                        pos.getX(), pos.getY(), pos.getZ());
            }
            return true;
        }
        if (!(tile instanceof TileDevice)) {
            return false;
        }
        return ((TileDevice) tile).onActivated(player, hand, state.getValue(FACING), hitX, hitY, hitZ);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (kind == Kind.ANIMATION_TABLET && !world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileTablet) {
                boolean powered = world.isBlockPowered(pos) || world.isBlockPowered(pos.up());
                ((TileTablet) tile).onNeighborChanged(powered);
            }
        }
    }

    @Override
    public boolean eventReceived(IBlockState state, World world, BlockPos pos, int id, int param) {
        if (kind == Kind.ANIMATION_TABLET) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileTablet) {
                ((TileTablet) tile).onSwingEvent(param);
                return true;
            }
        }
        return super.eventReceived(state, world, pos, id, param);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (kind == Kind.PLATFORM && entity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) entity;
            if (living.motionY < -0.08D) {
                living.motionY *= 0.6D;
                living.fallDistance = 0.0F;
            }
        }
        if (kind == Kind.FORCEFIELD && isPowered(world, pos) && entity instanceof EntityLivingBase) {
            EntityLivingBase living = (EntityLivingBase) entity;
            if (living.motionX * living.motionX + living.motionZ * living.motionZ > 0.05D) {
                living.attackEntityFrom(net.minecraft.util.DamageSource.MAGIC, 1.0F);
            }
        }
    }

    /** Warp gates hold pearls; breaking one has to give them back. */
    /** Both magnets are indestructible to every non-player entity (ender dragon,
     * chaos guardian, wither, ...) and to explosions. */
    private boolean isProtectedMagnet() {
        return kind == Kind.MAGNET || kind == Kind.MOB_MAGNET;
    }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos,
                                    Entity entity) {
        if (isProtectedMagnet() && !(entity instanceof EntityPlayer)) {
            return false;
        }
        return super.canEntityDestroy(state, world, pos, entity);
    }

    @Override
    public void onBlockExploded(net.minecraft.world.World worldIn, BlockPos pos,
                                net.minecraft.world.Explosion explosionIn) {
        if (!isProtectedMagnet()) {
            super.onBlockExploded(worldIn, pos, explosionIn);
        }
    }

    /** Warp gates hold pearls; breaking one has to give them back. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileDevice) {
            for (ItemStack pearl : ((TileDevice) tile).getPearls()) {
                if (!pearl.isEmpty()) {
                    spawnAsEntity(world, pos, pearl);
                }
            }
        }
        if (tile instanceof TileEnchanter) {
            for (int i = 0; i < TileEnchanter.SIZE; i++) {
                ItemStack stack = ((TileEnchanter) tile).getStackInSlot(i);
                if (!stack.isEmpty()) {
                    spawnAsEntity(world, pos, stack);
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void dropBlockAsItemWithChance(World world, BlockPos pos, IBlockState state, float chance,
                                          int fortune) {
        if (kind != Kind.FORCEFIELD) {
            super.dropBlockAsItemWithChance(world, pos, state, chance, fortune);
        }
    }

    public static boolean isSameKind(ItemStack stack, Kind kind) {
        return !stack.isEmpty() && stack.getItem() instanceof net.minecraft.item.ItemBlock
                && ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock() instanceof BlockDevice
                && ((BlockDevice) ((net.minecraft.item.ItemBlock) stack.getItem()).getBlock()).kind == kind;
    }
}
