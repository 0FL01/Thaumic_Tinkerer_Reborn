package com.reborn.thaumictinkerer.items.tools;

import com.google.common.collect.Multimap;
import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.handler.SoulHeartHandler;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ichorium sword and its awakened variant.
 *
 * <p>The awakened sword cycles three modes with shift-right-click: single (normal
 * damage, but it goes straight through the target's armour points), area
 * (everything of the target's kind within 3 blocks) and reaping (a little weaker,
 * but every hit grants a soul heart). Every mode hits twice as hard as the plain
 * ichorium sword.</p>
 */
public class ItemIchorSword extends ItemSword implements IModeTool {

    private static final String TAG_MODE = "mode";
    private static final double REAPING_DAMAGE = 10.0D;
    private final boolean awakened;
    private static boolean areaAttacking;

    public ItemIchorSword(String name, boolean awakened) {
        super(IchorMaterial.ICHORIUM);
        this.awakened = awakened;
        setRegistryName(ThaumicTinkererReborn.MODID, name);
        setTranslationKey(ThaumicTinkererReborn.MODID + "." + name);
        setMaxStackSize(1);
        if (awakened) {
            setMaxDamage(0);
        }
    }

    public boolean isAwakened() {
        return awakened;
    }

    @Override
    public int modeOf(ItemStack stack) {
        return getMode(stack);
    }

    public static int getMode(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_MODE) % 3 : 0;
    }

    public static void setMode(ItemStack stack, int mode) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger(TAG_MODE, mode % 3);
    }

    /** Twice the plain sword's damage; reaping trades the extra for a soul heart per hit. */
    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot,
                                                                     ItemStack stack) {
        Multimap<String, AttributeModifier> map = super.getAttributeModifiers(slot, stack);
        if (awakened && slot == EntityEquipmentSlot.MAINHAND) {
            double base = 3.0D + IchorMaterial.ICHORIUM.getAttackDamage();
            double damage = getMode(stack) == 2 ? REAPING_DAMAGE : base * 2.0D;
            map.removeAll(SharedMonsterAttributes.ATTACK_DAMAGE.getName());
            map.put(SharedMonsterAttributes.ATTACK_DAMAGE.getName(),
                    new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", damage, 0));
        }
        return map;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (awakened && player.isSneaking()) {
            if (!world.isRemote) {
                cycleMode(stack, player);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return super.onItemRightClick(world, player, hand);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity entity) {
        if (!awakened || areaAttacking || player.world.isRemote) {
            return super.onLeftClickEntity(stack, player, entity);
        }
        if (!(entity instanceof EntityLivingBase) || ((EntityLivingBase) entity).isDead) {
            return super.onLeftClickEntity(stack, player, entity);
        }
        int mode = getMode(stack);
        if (mode == 1) {
            AxisAlignedBB box = entity.getEntityBoundingBox().grow(3.0D);
            List<Entity> around = player.world.getEntitiesWithinAABB(entity.getClass(), box);
            areaAttacking = true;
            try {
                for (Entity other : around) {
                    // The wielder is explicitly excluded: area mode must never hurt its user.
                    if (other != entity && other != player && other instanceof EntityLivingBase) {
                        player.attackTargetEntityWithCurrentItem(other);
                    }
                }
            } finally {
                areaAttacking = false;
            }
        } else if (mode == 2) {
            ((EntityLivingBase) entity).addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 1, 1));
            SoulHeartHandler.addHeart(player);
        }
        return super.onLeftClickEntity(stack, player, entity);
    }

    /** Cycles the mode and reports it; shared by sneak-right-click and the tool key. */
    public void cycleMode(ItemStack stack, EntityPlayer player) {
        if (!awakened) {
            return;
        }
        setMode(stack, (getMode(stack) + 1) % 3);
        if (!player.world.isRemote) {
            player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                    modeKey(getMode(stack))), true);
        }
    }

    /** Translation key for a mode name, shared by the tooltip and the action bar. */
    public static String modeKey(int mode) {
        return "ttmisc.mode.sword." + Math.floorMod(mode, 3);
    }

    @SideOnly(Side.CLIENT)
    public static String modeText(int mode) {
        return net.minecraft.client.resources.I18n.format("ttmisc.tool.mode",
                net.minecraft.client.resources.I18n.format(modeKey(mode)));
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.isItemEqual(new ItemStack(ModItems.resource, 1, 4))
                || super.getIsRepairable(toRepair, repair);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        if (awakened) {
            tooltip.add(TextFormatting.LIGHT_PURPLE + modeText(getMode(stack)));
        }
    }
}
