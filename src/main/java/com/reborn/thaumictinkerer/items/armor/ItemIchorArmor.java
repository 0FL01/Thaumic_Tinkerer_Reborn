package com.reborn.thaumictinkerer.items.armor;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.IVisDiscountGear;
import thaumcraft.api.aspects.Aspect;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ichorcloth armour (the plain set). Diamond-grade protection, unbreakable, and a
 * vis discount per piece.
 *
 * <p>The 1.12.2 armour-material array is indexed feet, legs, chest, helmet, so the
 * original 1.7.10 values (helmet 3, chest 8, legs 6, boots 3) appear here as
 * {@code {3, 6, 8, 3}}.</p>
 */
public class ItemIchorArmor extends ItemArmor implements ISpecialArmor, IVisDiscountGear {

    /**
     * The plain ichorcloth material. 1.7.10 had a single material shared by both sets;
     * the awakened set now carries its own doubled one, so this stays the base.
     */
    public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial(
            "ICHORCLOTH", ThaumicTinkererReborn.MODID + ":ichor", 0,
            new int[]{3, 6, 8, 3}, 25, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.0F);

    /** Original reduction: 4.25% of incoming damage per armour point, never consumed. */
    private static final double ABSORB_PER_POINT = 0.0425D;

    /** Vis discount per piece; the wiki lists 5% for all four ichorcloth pieces. */
    protected static final int VIS_DISCOUNT = 5;

    public ItemIchorArmor(EntityEquipmentSlot slot) {
        this(MATERIAL, slot);
    }

    protected ItemIchorArmor(ArmorMaterial material, EntityEquipmentSlot slot) {
        super(material, 0, slot);
        setMaxStackSize(1);
        // Durability 0 => not damageable => infinite durability, as in the original.
        setMaxDamage(0);
    }

    /* ------------------------------------------------------------ unbreakable */

    @Override
    public boolean isDamageable() {
        return false;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        // Nothing to repair: the set never takes damage. Keep the hook harmless.
        return false;
    }

    /* ---------------------------------------------------------- special armor */

    @Override
    public ArmorProperties getProperties(EntityLivingBase entity, ItemStack armor,
                                         DamageSource source, double damage, int slot) {
        if (source.isUnblockable() || source.isDamageAbsolute()) {
            return new ArmorProperties(0, 0.0D, 0);
        }
        return new ArmorProperties(0, pointsFor(slot) * ABSORB_PER_POINT, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack armor, int slot) {
        return pointsFor(slot);
    }

    @Override
    public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source,
                            int damage, int slot) {
        // Unbreakable: the original implements ISpecialArmor purely to skip damage.
    }

    /** {@code slot} follows the vanilla armour index: 0 feet, 1 legs, 2 chest, 3 head. */
    protected int pointsFor(int slot) {
        return getArmorMaterial().getDamageReductionAmount(armorSlot(slot));
    }

    protected static EntityEquipmentSlot armorSlot(int index) {
        switch (index) {
            case 0:
                return EntityEquipmentSlot.FEET;
            case 1:
                return EntityEquipmentSlot.LEGS;
            case 2:
                return EntityEquipmentSlot.CHEST;
            default:
                return EntityEquipmentSlot.HEAD;
        }
    }

    /* ------------------------------------------------------------ vis discount */

    @Override
    public int getVisDiscount(ItemStack stack, EntityPlayer player, Aspect aspect) {
        return visDiscount();
    }

    protected int visDiscount() {
        return VIS_DISCOUNT;
    }

    /* ------------------------------------------------------------------ visuals */

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot,
                                  String type) {
        String set = isAwakened() ? "ichor_layer_%d_awakened" : "ichor_layer_%d";
        String layer = String.format(set, slot == EntityEquipmentSlot.LEGS ? 2 : 1);
        return ThaumicTinkererReborn.MODID + ":textures/models/armor/" + layer + ".png";
    }

    protected boolean isAwakened() {
        return false;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return isAwakened() ? EnumRarity.EPIC : EnumRarity.RARE;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        if (visDiscount() > 0) {
            tooltip.add(TextFormatting.GREEN + I18n.format("tc.visdiscount") + ": "
                    + visDiscount() + "%");
        }
    }
}
