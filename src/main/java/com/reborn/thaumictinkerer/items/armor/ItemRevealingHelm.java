package com.reborn.thaumictinkerer.items.armor;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.IGoggles;
import thaumcraft.api.IRepairable;
import thaumcraft.api.IVisDiscountGear;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.nodes.IRevealer;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.ItemResource;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Revealing Helmet: Thaumcraft goggles fused with a thaumium helmet.
 *
 * <p>Reveals aura nodes and in-game popups, keeps the thaumium helmet's protection
 * and the original 5% vis discount. Repaired with a thaumium ingot on an anvil.</p>
 */
public class ItemRevealingHelm extends ItemArmor
        implements IRepairable, IRevealer, IGoggles, IVisDiscountGear {

    /** Original TT value. */
    private static final int VIS_DISCOUNT = 5;

    public ItemRevealingHelm() {
        super(ThaumcraftApi.armorMatThaumium, 2, EntityEquipmentSlot.HEAD);
        setMaxDamage(500);
        setMaxStackSize(1);
    }

    @Override
    public boolean showNodes(ItemStack stack, EntityLivingBase entity) {
        return true;
    }

    @Override
    public boolean showIngamePopups(ItemStack stack, EntityLivingBase entity) {
        return true;
    }

    @Override
    public int getVisDiscount(ItemStack stack, EntityPlayer player, Aspect aspect) {
        return VIS_DISCOUNT;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.getItem() == ConfigItems.itemResource
                && repair.getMetadata() == ItemResource.META_THAUMIUM_INGOT;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        return ThaumicTinkererReborn.MODID + ":textures/models/armor/revealing_layer_1.png";
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.GREEN + I18n.format("tc.visdiscount") + ": "
                + VIS_DISCOUNT + "%");
    }
}
