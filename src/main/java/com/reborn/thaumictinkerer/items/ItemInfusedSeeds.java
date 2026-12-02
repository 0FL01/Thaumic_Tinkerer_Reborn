package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockInfusedCrop;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.tiles.TileInfusedSoil;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

import javax.annotation.Nullable;
import java.util.List;

/** Imbued seeds; each meta plants its own crop. */
public class ItemInfusedSeeds extends ItemSeeds {

    private static final String[] NAMES = {"infused_seeds_aer", "infused_seeds_ignis",
            "infused_seeds_terra", "infused_seeds_aqua"};
    private static final Aspect[] ASPECTS = {Aspect.AIR, Aspect.FIRE, Aspect.EARTH, Aspect.WATER};

    public ItemInfusedSeeds() {
        super(ModBlocks.infusedCropAer, Blocks.FARMLAND);
        setRegistryName(ThaumicTinkererReborn.MODID, "infused_seeds");
        setTranslationKey(ThaumicTinkererReborn.MODID + ".infused_seeds");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int meta = Math.max(0, Math.min(3, stack.getMetadata()));
        return "item." + ThaumicTinkererReborn.MODID + "." + NAMES[meta];
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            items.add(new ItemStack(this, 1, i));
        }
    }

    private static Block cropFor(int meta) {
        switch (Math.max(0, Math.min(3, meta))) {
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

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (facing != EnumFacing.UP || !world.isAirBlock(pos.up())) {
            return EnumActionResult.FAIL;
        }
        IBlockState soil = world.getBlockState(pos);
        if (soil.getBlock() != Blocks.FARMLAND && soil.getBlock() != ModBlocks.infusedSoil) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            // Planting an infused seed turns ordinary farmland into infused farmland.
            if (soil.getBlock() == Blocks.FARMLAND) {
                world.setBlockState(pos, ModBlocks.infusedSoil.getDefaultState(), 3);
            }
            Block crop = fuse(world, pos, stack.getMetadata(), cropFor(stack.getMetadata()));
            world.setBlockState(pos.up(), crop.getDefaultState(), 3);
            stack.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    /**
     * Residue left by previous harvests fuses with the seed: the stronger the
     * residue, the likelier the crop grows as that aspect instead. Fire seeds fuse
     * more readily, which is the manual's "ignis helps fusion" tendency.
     */
    private static Block fuse(World world, BlockPos soilPos, int seedAspect, Block crop) {
        TileEntity tile = world.getTileEntity(soilPos);
        if (!(tile instanceof TileInfusedSoil)) {
            return crop;
        }
        TileInfusedSoil soil = (TileInfusedSoil) tile;
        // 16.87% of the time a different seed keeps the aspect previously grown here.
        int previous = soil.getLastAspect();
        if (previous >= 0 && previous != seedAspect && world.rand.nextFloat() < 0.1687F) {
            soil.setLastAspect(previous);
            return BlockInfusedCrop.cropFor(previous);
        }
        int dominant = soil.dominant();
        if (dominant < 0 || dominant == seedAspect) {
            soil.setLastAspect(seedAspect);
            return crop;
        }
        float chance = (soil.get(dominant) / (float) TileInfusedSoil.MAX_PER_ASPECT) * 0.5F;
        if (seedAspect == 1) {
            chance *= 1.5F;
        }
        if (world.rand.nextFloat() >= chance) {
            return crop;
        }
        soil.drain(dominant, 10);
        soil.setLastAspect(dominant);
        return BlockInfusedCrop.cropFor(dominant);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.GOLD + ASPECTS[Math.max(0, Math.min(3, stack.getMetadata()))].getName());
    }
}
