package com.reborn.thaumictinkerer.items.tools;

import com.google.common.collect.Multimap;
import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemResource;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Cursed Spirit's Blade ({@code ItemBloodSword}).
 *
 * <p>10 attack damage, +25% movement speed while held, 2 points of magic damage to the
 * wielder on every hit, and blocking turns any incoming damage into exactly 3 points
 * of magic damage. Shift-right-click toggles the soul harvest mode, stored as
 * {@code Activated} (1 = on).</p>
 */
public class ItemBloodSword extends ItemSword {

    private static final String TAG_ACTIVATED = "Activated";

    public static final Item.ToolMaterial BLOOD = EnumHelper.addToolMaterial(
            "TT_BLOOD", 0, 950, 0.0F, 0.0F, 18);

    public ItemBloodSword() {
        super(BLOOD);
        setRegistryName(ThaumicTinkererReborn.MODID, "blood_sword");
        setTranslationKey(ThaumicTinkererReborn.MODID + ".blood_sword");
        setMaxStackSize(1);
        setMaxDamage(950);
    }

    /* ------------------------------------------------------------- attributes */

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(EntityEquipmentSlot slot,
                                                                     ItemStack stack) {
        Multimap<String, AttributeModifier> map = super.getAttributeModifiers(slot, stack);
        if (slot == EntityEquipmentSlot.MAINHAND) {
            map.removeAll(SharedMonsterAttributes.ATTACK_DAMAGE.getName());
            map.put(SharedMonsterAttributes.ATTACK_DAMAGE.getName(),
                    new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", 9.0D, 0));
            map.put(SharedMonsterAttributes.MOVEMENT_SPEED.getName(),
                    new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", 0.25D, 1));
        }
        return map;
    }

    /* -------------------------------------------------------------------- hit */

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        boolean result = super.hitEntity(stack, target, attacker);
        if (attacker instanceof EntityPlayer && !attacker.world.isRemote) {
            attacker.attackEntityFrom(DamageSource.MAGIC, 2.0F);
        }
        return result;
    }

    /* ----------------------------------------------------------------- trying */

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (!world.isRemote) {
                setActivated(stack, !isActivated(stack));
                player.sendStatusMessage(new TextComponentTranslation(
                        isActivated(stack) ? "ttmisc.bloodSword.activateEssentiaHarvest"
                                : "ttmisc.bloodSword.deactivateEssentiaHarvest"), true);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return super.onItemRightClick(world, player, hand);
    }

    public static boolean isActivated(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getInteger(TAG_ACTIVATED) == 1;
    }

    public static void setActivated(ItemStack stack, boolean value) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setInteger(TAG_ACTIVATED, value ? 1 : 0);
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.isItemEqual(ItemResource.stack(ItemResource.ICHORIUM, 1))
                || super.getIsRepairable(toRepair, repair);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.RED + "10 " + net.minecraft.client.resources.I18n.format("ttmisc.damage")
                + "  +25% " + net.minecraft.client.resources.I18n.format("ttmisc.speed"));
        tooltip.add(TextFormatting.DARK_GRAY + net.minecraft.client.resources.I18n.format("ttmisc.bloodSword.hit"));
        tooltip.add(TextFormatting.DARK_GRAY + net.minecraft.client.resources.I18n.format("ttmisc.bloodSword.block"));
        tooltip.add(TextFormatting.DARK_RED + net.minecraft.client.resources.I18n.format(
                isActivated(stack) ? "ttmisc.bloodSword.harvest.on" : "ttmisc.bloodSword.harvest.off"));
    }
}
