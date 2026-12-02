package com.reborn.thaumictinkerer.items.baubles;

import baubles.api.BaubleType;
import baubles.api.BaublesApi;
import baubles.api.IBauble;
import com.reborn.thaumictinkerer.items.ItemBase;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The four Thaumic Tinkerer baubles, ported from {@code ItemXPTalisman},
 * {@code ItemCleansingTalisman}, {@code ItemCatAmulet} and {@code ItemBlockTalisman}.
 *
 * <p>The XP talisman stores whole experience levels (plus a point remainder):
 * while switched on it vacuums every experience orb within sixteen blocks into
 * itself, up to 2,048,000 levels; ten levels convert a glass bottle into an
 * experience bottle; sneaking while holding it (or sneaking empty-handed while
 * wearing it) pours everything back into the player. The M key toggles it.</p>
 */
public class ItemBaubleReborn extends ItemBase implements IBauble {

    public enum Kind {XP, CLEANSING, CAT, BLOCK}

    /* Original constants (LibFeatures / ItemCatAmulet). */
    public static final int XP_RANGE = 16;
    /** User spec: the talisman holds up to 2,048,000 whole levels. */
    public static final int XP_MAX_LEVELS = 2_048_000;
    /** User rate: one stored level pays as 100 experience points. */
    public static final int POINTS_PER_LEVEL = 100;
    /** Experience points burnt per glass bottle -> experience bottle conversion. */
    public static final int BOTTLE_COST_POINTS = 15;
    public static final int CLEANSING_USES = 100;
    public static final int CAT_RANGE = 10;
    /** The wiki's 2x10^6 ceiling; the 1.7.10 code simply had no cap. */
    public static final int BLOCK_CAP = 2_000_000;

    private static final String TAG_LVL = "xpLevels";
    private static final String TAG_PTS = "xpPoints";
    private static final String TAG_ENABLED = "enabled";
    /** Cleansing talisman: hearts healed since the last durability point. */
    private static final String TAG_HEALED = "heartsHealed";
    private static final String TAG_BLOCK = "blockName";
    private static final String TAG_META = "blockMeta";
    private static final String TAG_COUNT = "blockCount";

    private final Kind kind;

    public ItemBaubleReborn(String name, Kind kind) {
        super(name);
        this.kind = kind;
        setMaxStackSize(1);
        if (kind == Kind.CLEANSING) {
            setMaxDamage(CLEANSING_USES);
        }
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return kind == Kind.BLOCK ? BaubleType.RING : BaubleType.AMULET;
    }

    /* ----------------------------------------------------------------- ticking */

    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase entity) {
        if (entity.world.isRemote || !(entity instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        switch (kind) {
            case XP:
                absorbXp(stack, player);
                break;
            case CLEANSING:
                cleanse(stack, player);
                break;
            case BLOCK:
                compress(stack, player);
                break;
            default:
                // CAT needs mob events, handled by BaubleEventHandler.
                break;
        }
    }

    /**
     * Pulls every orb within sixteen blocks while switched on, storing whole
     * levels (plus a point remainder) up to the 2,048,000 level ceiling.
     */
    private static void absorbXp(ItemStack stack, EntityPlayer player) {
        if (!enabled(stack)) {
            return;
        }
        int levels = getLevels(stack);
        int points = getPoints(stack);
        if (levels >= XP_MAX_LEVELS) {
            return;
        }
        AxisAlignedBB box = new AxisAlignedBB(
                player.posX - XP_RANGE, player.posY - XP_RANGE, player.posZ - XP_RANGE,
                player.posX + XP_RANGE, player.posY + XP_RANGE, player.posZ + XP_RANGE);
        List<EntityXPOrb> orbs = player.world.getEntitiesWithinAABB(EntityXPOrb.class, box);
        boolean changed = false;
        for (EntityXPOrb orb : orbs) {
            if (orb.isDead) {
                continue;
            }
            points += orb.getXpValue();
            orb.world.playSound(null, orb.posX, orb.posY, orb.posZ,
                    SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.2F, 1.0F);
            orb.setDead();
            changed = true;
        }
        if (!changed) {
            return;
        }
        // Roll the leftover points into whole levels (vanilla level curve).
        while (levels < XP_MAX_LEVELS && points >= capForLevel(levels)) {
            points -= capForLevel(levels);
            levels++;
        }
        setLevels(stack, levels);
        setPoints(stack, points);
    }

    /** Vanilla 1.12.2 level curve ({@code EntityPlayer.xpBarCap}). */
    public static int capForLevel(int level) {
        return level >= 30 ? 112 + (level - 30) * 9
                : level >= 15 ? 37 + (level - 15) * 5
                : 7 + level * 2;
    }

    /**
     * User spec (防身护身符): while switched on and worn, every 20 ticks it mends
     * one heart of missing health and strips every harmful effect at once; ten
     * restored hearts cost one of its 100 charges, and the last one breaks it
     * (the Thaumic Restorer can mend the damage back).
     */
    private static void cleanse(ItemStack stack, EntityPlayer player) {
        if (!enabled(stack) || player.ticksExisted % 20 != 0) {
            return;
        }
        if (stack.getItemDamage() >= stack.getMaxDamage()) {
            return;
        }
        boolean hurt = player.getHealth() < player.getMaxHealth();
        if (hurt) {
            float before = player.getHealth();
            player.heal(2.0F);
            float restored = player.getHealth() - before;
            if (restored > 0.0F) {
                int hearts = Math.round(restored / 2.0F);
                int healed = getHealed(stack) + hearts;
                while (healed >= 10) {
                    healed -= 10;
                    stack.damageItem(1, player);
                    if (stack.isEmpty()) {
                        // The last charge spent itself; nothing left to write.
                        player.world.playSound(null, player.posX, player.posY, player.posZ,
                                SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.6F, 1.0F);
                        return;
                    }
                }
                setHealed(stack, healed);
            }
        }
        boolean cleared = false;
        for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            if (effect.getPotion().isBadEffect()) {
                player.removePotionEffect(effect.getPotion());
                cleared = true;
            }
        }
        if (hurt || cleared) {
            player.world.playSound(null, player.posX, player.posY, player.posZ,
                    SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.3F, 0.6F);
        }
    }

    private static int getHealed(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_HEALED) : 0;
    }

    private static void setHealed(ItemStack stack, int value) {
        tag(stack).setInteger(TAG_HEALED, Math.max(0, Math.min(10, value)));
    }

    /**
     * While switched on: merge every spare stack of the bound block into the ring and
     * keep exactly one stack topped up in the inventory (the original behaviour).
     */
    private static void compress(ItemStack stack, EntityPlayer player) {
        if (!enabled(stack)) {
            return;
        }
        Block block = getBoundBlock(stack);
        if (block == null) {
            return;
        }
        int meta = getBoundMeta(stack);
        Item item = Item.getItemFromBlock(block);
        int maxSize = Math.max(1, new ItemStack(block, 1, meta).getMaxStackSize());

        List<ItemStack> inv = player.inventory.mainInventory;
        int highest = -1;
        boolean freeSlot = false;
        int[] counts = new int[inv.size()];
        for (int i = 0; i < inv.size(); i++) {
            ItemStack slot = inv.get(i);
            if (slot.isEmpty()) {
                freeSlot = true;
                continue;
            }
            if (slot.getItem() == item && slot.getMetadata() == meta) {
                counts[i] = slot.getCount();
                if (highest == -1 || counts[i] > counts[highest]) {
                    highest = i;
                }
            }
        }

        if (highest == -1) {
            if (freeSlot) {
                eject(stack, player, block, meta, maxSize);
            }
            return;
        }

        int stored = getBlockCount(stack);
        for (int i = 0; i < inv.size(); i++) {
            if (i == highest || counts[i] == 0) {
                continue;
            }
            int take = Math.min(counts[i], BLOCK_CAP - stored);
            if (take <= 0) {
                break;
            }
            stored += take;
            ItemStack slot = inv.get(i);
            slot.shrink(take);
            if (slot.isEmpty()) {
                inv.set(i, ItemStack.EMPTY);
            }
        }

        ItemStack keeper = inv.get(highest);
        if (!keeper.isEmpty() && keeper.getCount() < maxSize) {
            int refill = Math.min(maxSize - keeper.getCount(), stored);
            if (refill > 0) {
                keeper.grow(refill);
                stored -= refill;
            }
        }
        setBlockCount(stack, stored);
        player.inventory.markDirty();
    }

    private static void eject(ItemStack stack, EntityPlayer player, Block block, int meta, int maxSize) {
        int stored = getBlockCount(stack);
        int amount = Math.min(Math.min(64, maxSize), stored);
        if (amount <= 0) {
            return;
        }
        ItemStack out = new ItemStack(block, amount, meta);
        if (!player.inventory.addItemStackToInventory(out) && !out.isEmpty()) {
            player.dropItem(out, false, false);
        }
        setBlockCount(stack, stored - amount);
    }

    /* --------------------------------------------------------------- clicking */

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (kind == Kind.XP) {
                // Pour everything back into the player.
                if (!world.isRemote) {
                    pourInto(player, stack);
                }
                return new ActionResult<>(EnumActionResult.SUCCESS, stack);
            }
            toggle(stack, world, player);
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        if (kind == Kind.XP && !world.isRemote) {
            convertBottle(player, stack, null);
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return super.onItemRightClick(world, player, hand);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (kind != Kind.BLOCK) {
            return EnumActionResult.PASS;
        }
        ItemStack talisman = player.getHeldItem(hand);
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        if (!isBound(talisman) || getBlockCount(talisman) <= 0) {
            // Empty ring (or one that ran dry): bind the clicked block instead.
            bind(talisman, world.getBlockState(pos));
            return EnumActionResult.SUCCESS;
        }
        Block block = getBoundBlock(talisman);
        if (block == null) {
            return EnumActionResult.FAIL;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof IInventory) {
            insertInto((IInventory) tile, talisman, block, getBoundMeta(talisman), facing);
            return EnumActionResult.SUCCESS;
        }
        ItemStack one = new ItemStack(block, 1, getBoundMeta(talisman));
        EnumActionResult result = one.getItem().onItemUse(player, world, pos, hand,
                facing, hitX, hitY, hitZ);
        if (result == EnumActionResult.SUCCESS) {
            setBlockCount(talisman, Math.max(0, getBlockCount(talisman) - 1));
        }
        return result;
    }

    private static void insertInto(IInventory inventory, ItemStack talisman, Block block, int meta,
                                   EnumFacing side) {
        int[] slots;
        if (inventory instanceof ISidedInventory) {
            slots = ((ISidedInventory) inventory).getSlotsForFace(side);
        } else {
            slots = new int[inventory.getSizeInventory()];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = i;
            }
        }
        ItemStack prototype = new ItemStack(block, 1, meta);
        for (int slot : slots) {
            if (getBlockCount(talisman) <= 0) {
                return;
            }
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing.isEmpty()) {
                int amount = Math.min(prototype.getMaxStackSize(), getBlockCount(talisman));
                ItemStack insert = new ItemStack(block, amount, meta);
                if (inventory.isItemValidForSlot(slot, insert)
                        && (!(inventory instanceof ISidedInventory)
                        || ((ISidedInventory) inventory).canInsertItem(slot, insert, side))) {
                    inventory.setInventorySlotContents(slot, insert);
                    setBlockCount(talisman, getBlockCount(talisman) - amount);
                    inventory.markDirty();
                }
            } else if (existing.getItem() == prototype.getItem()
                    && existing.getMetadata() == meta) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int amount = Math.min(space, getBlockCount(talisman));
                if (amount > 0 && inventory.isItemValidForSlot(slot, existing)) {
                    existing.grow(amount);
                    setBlockCount(talisman, getBlockCount(talisman) - amount);
                    inventory.markDirty();
                }
            }
        }
    }

    private static void toggle(ItemStack stack, World world, EntityPlayer player) {
        setEnabled(stack, !enabled(stack));
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.3F, 0.1F);
    }

    /* ------------------------------------------------------- xp amulet state */

    /** Finds the worn bauble of the given kind, or ItemStack.EMPTY. */
    public static ItemStack findWorn(EntityPlayer entity, Kind kind) {
        IInventory baubles = BaublesApi.getBaubles(entity);
        for (int i = 0; i < baubles.getSizeInventory(); i++) {
            ItemStack worn = baubles.getStackInSlot(i);
            if (!worn.isEmpty() && worn.getItem() instanceof ItemBaubleReborn
                    && ((ItemBaubleReborn) worn.getItem()).kind == kind) {
                return worn;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Server: pours the whole storage back into the player as XP. */
    public static void pourInto(EntityPlayer player, ItemStack stack) {
        int levels = getLevels(stack);
        int points = getPoints(stack);
        if (levels <= 0 && points <= 0) {
            return;
        }
        setLevels(stack, 0);
        setPoints(stack, 0);
        if (levels > 0) {
            player.addExperienceLevel(levels);
        }
        if (points > 0) {
            player.addExperience(points);
        }
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.4F, 0.7F);
        player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation(
                "ttmisc.xp.extracted", levels), true);
    }

    /**
     * Server: burn fifteen experience points to turn one glass bottle (from the
     * held stack, or searched in the inventory when {@code held} is null) into
     * an experience bottle. Payment comes from the amulet's storage first (one
     * stored level pays as 100 points); when the storage runs short the
     * player's own experience is deducted instead. If neither can pay, nothing
     * happens — nothing is consumed either.
     */
    public static void convertBottle(EntityPlayer player, ItemStack amulet, ItemStack heldBottle) {
        int stored = getLevels(amulet) * POINTS_PER_LEVEL + getPoints(amulet);
        if (stored >= BOTTLE_COST_POINTS) {
            payFromAmulet(amulet, BOTTLE_COST_POINTS);
        } else if (player.experienceTotal >= BOTTLE_COST_POINTS) {
            removePlayerPoints(player, BOTTLE_COST_POINTS);
        } else {
            return;
        }
        ItemStack bottle = heldBottle != null && !heldBottle.isEmpty()
                && heldBottle.getItem() == Items.GLASS_BOTTLE ? heldBottle : null;
        if (bottle == null) {
            for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
                ItemStack slotStack = player.inventory.getStackInSlot(slot);
                if (!slotStack.isEmpty() && slotStack.getItem() == Items.GLASS_BOTTLE) {
                    bottle = slotStack;
                    break;
                }
            }
            if (bottle == null) {
                return;
            }
        }
        bottle.shrink(1);
        ItemStack out = new ItemStack(Items.EXPERIENCE_BOTTLE);
        if (!player.inventory.addItemStackToInventory(out) && !out.isEmpty()) {
            player.dropItem(out, false);
        }
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.2F, 1.4F);
    }

    /** Pays the cost from the amulet, breaking stored levels at 100 points each. */
    private static void payFromAmulet(ItemStack amulet, int cost) {
        int points = getPoints(amulet);
        int levels = getLevels(amulet);
        int pay = Math.min(points, cost);
        points -= pay;
        cost -= pay;
        while (cost > 0 && levels > 0) {
            levels--;
            points += POINTS_PER_LEVEL;
            pay = Math.min(points, cost);
            points -= pay;
            cost -= pay;
        }
        setLevels(amulet, levels);
        setPoints(amulet, points);
    }

    /** Removes whole points from the player's own XP, rebuilding level and bar. */
    private static void removePlayerPoints(EntityPlayer player, int amount) {
        int total = Math.max(0, player.experienceTotal - amount);
        int level = 0;
        int points = total;
        while (points >= capForLevel(level) && level < 24791) {
            points -= capForLevel(level);
            level++;
        }
        player.experienceLevel = level;
        player.experience = (float) points / (float) Math.max(1, capForLevel(level));
        player.experienceTotal = total;
    }

    /* ------------------------------------------------------------------- state */

    public static boolean enabled(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean(TAG_ENABLED);
    }

    public static void setEnabled(ItemStack stack, boolean value) {
        tag(stack).setBoolean(TAG_ENABLED, value);
    }

    public static int getLevels(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_LVL) : 0;
    }

    public static void setLevels(ItemStack stack, int value) {
        tag(stack).setInteger(TAG_LVL,
                Math.max(0, Math.min(XP_MAX_LEVELS, value)));
    }

    public static int getPoints(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_PTS) : 0;
    }

    public static void setPoints(ItemStack stack, int value) {
        tag(stack).setInteger(TAG_PTS, Math.max(0, value));
    }

    public static boolean isBound(ItemStack stack) {
        return getBoundBlock(stack) != null;
    }

    @Nullable
    public static Block getBoundBlock(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            return null;
        }
        String name = stack.getTagCompound().getString(TAG_BLOCK);
        if (name.isEmpty()) {
            return null;
        }
        Block block = Block.getBlockFromName(name);
        return block == null || block == net.minecraft.init.Blocks.AIR ? null : block;
    }

    public static int getBoundMeta(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger(TAG_META) : 0;
    }

    public static int getBlockCount(ItemStack stack) {
        return stack.hasTagCompound()
                ? Math.max(0, Math.min(BLOCK_CAP, stack.getTagCompound().getInteger(TAG_COUNT))) : 0;
    }

    public static void setBlockCount(ItemStack stack, int value) {
        tag(stack).setInteger(TAG_COUNT, Math.max(0, Math.min(BLOCK_CAP, value)));
    }

    private static void bind(ItemStack stack, IBlockState state) {
        Block block = state.getBlock();
        if (block == net.minecraft.init.Blocks.AIR) {
            return;
        }
        tag(stack).setString(TAG_BLOCK, block.getRegistryName().toString());
        tag(stack).setInteger(TAG_META, block.getMetaFromState(state));
        setBlockCount(stack, 0);
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        return stack.getTagCompound();
    }

    /* ----------------------------------------------------------------- baubles */

    /** The activated cleansing talisman carries the enchantment glint. */
    @Override
    public boolean hasEffect(ItemStack stack) {
        return kind == Kind.CLEANSING && enabled(stack);
    }

    @Override
    public boolean canEquip(ItemStack stack, EntityLivingBase entity) {
        return true;
    }

    @Override
    public boolean canUnequip(ItemStack stack, EntityLivingBase entity) {
        return true;
    }

    @Override
    public void onEquipped(ItemStack stack, EntityLivingBase entity) {
    }

    @Override
    public void onUnequipped(ItemStack stack, EntityLivingBase entity) {
    }

    @Override
    public void onBreak(ItemStack stack, EntityLivingBase entity) {
    }

    /* ----------------------------------------------------------------- tooltip */

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        switch (kind) {
            case XP:
                tooltip.add(TextFormatting.GRAY + I18n.format("ttmisc.xp", getLevels(stack), XP_MAX_LEVELS));
                if (getLevels(stack) >= XP_MAX_LEVELS) {
                    tooltip.add(TextFormatting.GOLD + I18n.format("ttmisc.xp.full"));
                } else {
                    tooltip.add(TextFormatting.DARK_GRAY
                            + I18n.format(enabled(stack) ? "ttmisc.absorbing" : "ttmisc.notAbsorbing"));
                }
                break;
            case CLEANSING:
                tooltip.add(TextFormatting.GRAY + I18n.format("ttmisc.cleansing",
                        stack.getMaxDamage() - stack.getItemDamage()));
                tooltip.add(TextFormatting.DARK_GRAY
                        + I18n.format(enabled(stack) ? "ttmisc.active" : "ttmisc.inactive"));
                break;
            case CAT:
                // No tooltip lines: the amulet's behaviour is left to be discovered in game.
                break;
            case BLOCK:
                Block block = getBoundBlock(stack);
                if (block != null) {
                    String name = new ItemStack(block, 1, getBoundMeta(stack)).getDisplayName();
                    tooltip.add(TextFormatting.GRAY + name + " (x" + getBlockCount(stack) + ")");
                }
                tooltip.add(TextFormatting.DARK_GRAY
                        + I18n.format(enabled(stack) ? "ttmisc.active" : "ttmisc.inactive"));
                break;
            default:
                break;
        }
    }
}
