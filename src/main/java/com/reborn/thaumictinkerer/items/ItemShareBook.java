package com.reborn.thaumictinkerer.items;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.registry.ModItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.common.lib.research.ResearchManager;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Tome of Knowledge Sharing: writes one player's research list, then teaches it to others. */
public class ItemShareBook extends ItemBase {

    private static final String TAG_PLAYER = "player";
    private static final String TAG_RESEARCH = "research";
    private static final String NONE = "[none]";

    public ItemShareBook() {
        super("share_book");
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        String name = getPlayerName(stack);
        if (NONE.equals(name)) {
            if (!world.isRemote) {
                setPlayerName(stack, player.getName());
                setResearch(stack, ResearchManager.getResearchForPlayer(player.getName()));
                player.sendStatusMessage(new TextComponentTranslation(
                        "ttmisc.shareTome.write"), true);
            }
        } else if (!world.isRemote) {
            // Always ask the owner's live research list first, so a book bound once keeps
            // teaching whatever its owner learns later. The stored copy is the fallback
            // for when the owner is offline (nothing new can be written then anyway).
            List<String> stored = ResearchManager.getResearchForPlayer(name);
            if (stored == null || stored.isEmpty()) {
                stored = getResearch(stack);
            }
            int copied = 0;
            for (String key : stored) {
                if (ResearchManager.completeResearchUnsaved(player.getName(), key)) {
                    copied++;
                }
            }
            player.sendStatusMessage(new TextComponentTranslation(
                    "ttmisc.shareTome.sync", copied), true);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private static String getPlayerName(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getString(TAG_PLAYER) : NONE;
    }

    private static void setPlayerName(ItemStack stack, String name) {
        tag(stack).setString(TAG_PLAYER, name);
    }

    private static void setResearch(ItemStack stack, List<String> research) {
        NBTTagList list = new NBTTagList();
        for (String key : research) {
            list.appendTag(new NBTTagString(key));
        }
        tag(stack).setTag(TAG_RESEARCH, list);
    }

    private static List<String> getResearch(ItemStack stack) {
        List<String> out = new ArrayList<>();
        if (!stack.hasTagCompound()) {
            return out;
        }
        NBTTagList list = stack.getTagCompound().getTagList(TAG_RESEARCH, Constants.NBT.TAG_STRING);
        for (int i = 0; i < list.tagCount(); i++) {
            out.add(list.getStringTagAt(i));
        }
        return out;
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        String name = getPlayerName(stack);
        if (NONE.equals(name)) {
            tooltip.add(TextFormatting.GRAY + net.minecraft.client.resources.I18n.format(
                    "ttmisc.shareTome.unbound"));
        } else {
            tooltip.add(TextFormatting.AQUA + net.minecraft.client.resources.I18n.format(
                    "ttmisc.shareTome.owner", name));
        }
    }

    public static ItemStack create() {
        return new ItemStack(ModItems.shareBook);
    }
}
