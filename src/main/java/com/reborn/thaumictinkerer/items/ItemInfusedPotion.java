package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;

import javax.annotation.Nullable;
import java.util.List;

/** Four primal elemental potions, drunk like a vanilla potion. */
public class ItemInfusedPotion extends ItemBase {

    public static final int AER = 0;
    public static final int IGNIS = 1;
    public static final int TERRA = 2;
    public static final int AQUA = 3;
    private static final String[] NAMES = {"potion_aer", "potion_ignis", "potion_terra", "potion_aqua"};
    private static final Aspect[] ASPECTS = {Aspect.AIR, Aspect.FIRE, Aspect.EARTH, Aspect.WATER};

    public ItemInfusedPotion() {
        super("infused_potion");
        setHasSubtypes(true);
        setMaxStackSize(1);
        setMaxDamage(0);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        int meta = Math.max(0, Math.min(3, stack.getMetadata()));
        return "item." + com.reborn.thaumictinkerer.ThaumicTinkererReborn.MODID + "." + NAMES[meta];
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

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, net.minecraft.entity.EntityLivingBase entity) {
        if (!world.isRemote && entity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) entity;
            int meta = Math.max(0, Math.min(3, stack.getMetadata()));
            player.addPotionEffect(new PotionEffect(com.reborn.thaumictinkerer.potions.ModPotions.byMeta(meta),
                    2400, 0, false, true));
            world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 0.7F, 1.0F);
            if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return new ItemStack(Items.GLASS_BOTTLE);
                }
                player.inventory.addItemStackToInventory(new ItemStack(Items.GLASS_BOTTLE));
            }
        }
        return stack;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        int meta = Math.max(0, Math.min(3, stack.getMetadata()));
        tooltip.add(TextFormatting.GOLD + ASPECTS[meta].getName());
        tooltip.add(TextFormatting.GRAY + "2:00");
    }

    public static ItemStack stack(int meta, int count) {
        return new ItemStack(ModItems.infusedPotion, count, meta);
    }
}
