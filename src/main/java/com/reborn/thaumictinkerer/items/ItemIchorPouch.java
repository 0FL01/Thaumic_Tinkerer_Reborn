package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.container.InventoryPouch;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Bottomless Pouch: a 13x9 (117 slot) portable chest stored in the item's NBT.
 *
 * <p>The container writes back on every slot change, so the 1.7.10 duplication
 * ("open the GUI, quit, the pouch still holds the items") cannot happen here: the
 * server-side NBT is already current before the screen is closed.</p>
 */
public class ItemIchorPouch extends ItemBase {

    public ItemIchorPouch() {
        super("ichor_pouch");
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack pouch = player.getHeldItem(hand);
        if (!world.isRemote) {
            player.openGui(ThaumicTinkererReborn.instance, 0, world, hand.ordinal(), 0, 0);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, pouch);
    }

    public static int countItems(ItemStack pouch) {
        if (!pouch.hasTagCompound()) {
            return 0;
        }
        NBTTagList list = pouch.getTagCompound().getTagList("Inventory", 10);
        int total = 0;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            total += new ItemStack(entry).getCount();
        }
        return total;
    }

    public static int usedSlots(ItemStack pouch) {
        if (!pouch.hasTagCompound()) {
            return 0;
        }
        return pouch.getTagCompound().getTagList("Inventory", 10).tagCount();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(TextFormatting.GRAY + I18n.format("ttmisc.pouch.slots",
                usedSlots(stack), InventoryPouch.SIZE));
        tooltip.add(TextFormatting.DARK_GRAY + I18n.format("ttmisc.pouch.items", countItems(stack)));
    }
}
