package com.reborn.thaumictinkerer.items.armor;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.handler.KamiArmor;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.IGoggles;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.nodes.IRevealer;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Awakened (kami) ichorcloth armour: the four "of the ..." pieces.
 *
 * <p>Each piece has its own base power. It is switched with shift + right click while
 * that piece is held in hand (metadata 1 = off), or with the num1..num4 keys while
 * worn. Either way the vis-powered kami powers of that piece follow the switch,
 * handled in {@link com.reborn.thaumictinkerer.handler.ArmorEventHandler}.</p>
 */
public class ItemIchorArmorAdv extends ItemIchorArmor implements IGoggles, IRevealer {

    /** Base vis discount carried by each awakened piece. */
    public static final int PIECE_DISCOUNT = 10;

    /**
     * The awakened set uses its own material with twice the plain set's protection:
     * 1.12 order is feet / legs / chest / head, so {@code {6, 12, 16, 6}}.
     */
    public static final ArmorMaterial GEM_MATERIAL = EnumHelper.addArmorMaterial(
            "ICHORCLOTH_GEM", ThaumicTinkererReborn.MODID + ":ichor_gem", 0,
            new int[]{6, 12, 16, 6}, 25, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.0F);

    /** Last tick in which a player switched a piece, so one click cannot flip twice. */
    private static final java.util.Map<EntityPlayer, Integer> LAST_TOGGLE =
            new java.util.WeakHashMap<>();

    public ItemIchorArmorAdv(EntityEquipmentSlot slot) {
        super(GEM_MATERIAL, slot);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    /* ------------------------------------------------------------------ state */

    public static boolean isActive(ItemStack stack, EntityPlayer player) {
        return KamiArmor.isOn(stack) && player != null;
    }

    /** The worn awakened piece in that slot, or an empty stack. */
    public static ItemStack worn(EntityPlayer player, EntityEquipmentSlot slot) {
        return KamiArmor.worn(player, slot);
    }

    @Override
    protected boolean isAwakened() {
        return true;
    }

    /** Every awakened piece grants 10% vis discount. */
    @Override
    protected int visDiscount() {
        return PIECE_DISCOUNT;
    }

    /* ------------------------------------------------------------------ toggle */

    /**
     * Shift + right click with that exact piece in hand switches it on or off.
     *
     * <p>The check is explicit: the stack in the clicking hand must be this very
     * item, and the player must be sneaking. A worn piece never reacts on its own,
     * and one click can never flip the same piece twice (both hands, same tick).</p>
     */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty() || stack.getItem() != this || !player.isSneaking()) {
            return super.onItemRightClick(world, player, hand);
        }
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        Integer last = LAST_TOGGLE.get(player);
        int now = player.ticksExisted;
        if (last != null && last == now) {
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        LAST_TOGGLE.put(player, now);
        stack.setItemDamage(~stack.getItemDamage() & 1);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.3F, 0.1F);
        player.sendStatusMessage(new TextComponentTranslation(
                "ttmisc.awakenedArmor" + stack.getItemDamage()), true);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    /* ------------------------------------------------------------------ vision */

    @Override
    public boolean showNodes(ItemStack stack, EntityLivingBase entity) {
        EntityPlayer player = asPlayer(entity);
        return player != null && armorType == EntityEquipmentSlot.HEAD && isActive(stack, player);
    }

    @Override
    public boolean showIngamePopups(ItemStack stack, EntityLivingBase entity) {
        return showNodes(stack, entity);
    }

    private static EntityPlayer asPlayer(EntityLivingBase entity) {
        return entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
    }

    /* ------------------------------------------------------------------- ticks */

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        if (!isActive(stack, player)) {
            return;
        }
        switch (armorType) {
            case HEAD:
                tickCowl(player);
                break;
            case LEGS:
                tickLeggings(world, player);
                break;
            case FEET:
                tickBoots(world, player);
                break;
            default:
                break;
        }
    }

    /** Cowl of the Abyssal Depths: underwater sight, lava blindness, steady healing. */
    private void tickCowl(EntityPlayer player) {
        if (player.isInsideOfMaterial(Material.WATER)) {
            player.setAir(300);
        }
        if (player.ticksExisted % 20 == 0) {
            if (player.isInsideOfMaterial(Material.WATER)) {
                player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 240, 0, true, false));
            } else if (player.isInsideOfMaterial(Material.LAVA)) {
                player.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 240, 0, true, false));
            }
        }
        // One heart every three seconds, no matter how full the hunger bar is.
        if (player.ticksExisted % 60 == 0) {
            player.heal(2.0F);
        }
    }

    /** Leggings of the Burning Mantle: fire resistance and a trail of sourceless light. */
    private void tickLeggings(World world, EntityPlayer player) {
        if (player.ticksExisted % 20 == 0) {
            player.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 240, 0, true, false));
        }
        // One light every two seconds, at the feet: short-lived and harmless.
        if (world.isRemote || player.ticksExisted % 40 != 0) {
            return;
        }
        placeGlow(world, MathHelper.floor(player.posX),
                MathHelper.floor(player.posY) + 1, MathHelper.floor(player.posZ));
    }

    private static void placeGlow(World world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block.isAir(state, world, pos)
                || block == com.reborn.thaumictinkerer.registry.ModBlocks.nitorGlow) {
            world.setBlockState(pos,
                    com.reborn.thaumictinkerer.registry.ModBlocks.nitorGlow.getDefaultState(), 2);
        }
    }

    /** Boots of the Horizontal Shield: haste, speed, higher jumps, one-block steps. */
    private void tickBoots(World world, EntityPlayer player) {
        if (player.ticksExisted % 20 == 0) {
            player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 240, 1, true, false));
        }
        if ((player.onGround || player.capabilities.isFlying) && player.moveForward > 0.0F) {
            player.moveRelative(0.0F, 0.0F, 1.0F,
                    player.capabilities.isFlying ? 0.075F : 0.15F);
        }
        player.jumpMovementFactor = player.isSprinting() ? 0.05F : 0.04F;
        player.fallDistance = 0.0F;
        if (!world.isRemote) {
            BlockPos below = new BlockPos(MathHelper.floor(player.posX),
                    MathHelper.floor(player.posY) - 1, MathHelper.floor(player.posZ));
            if (world.getBlockState(below).getBlock() == Blocks.DIRT) {
                world.setBlockState(below, Blocks.GRASS.getDefaultState(), 2);
            }
        }
    }

    /* ----------------------------------------------------------------- tooltip */

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        super.addInformation(stack, world, tooltip, flag);
        boolean on = stack.getMetadata() == 0;
        tooltip.add((on ? TextFormatting.AQUA : TextFormatting.GRAY)
                + I18n.format(on ? "ttmisc.kami.state.on" : "ttmisc.kami.state.off"));
    }
}
