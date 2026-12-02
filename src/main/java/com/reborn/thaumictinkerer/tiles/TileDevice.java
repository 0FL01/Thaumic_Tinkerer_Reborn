package com.reborn.thaumictinkerer.tiles;

import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.items.ItemMobAspect;
import com.reborn.thaumictinkerer.items.ItemSkyPearl;
import com.reborn.thaumictinkerer.items.ItemSoulMould;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import com.reborn.thaumictinkerer.registry.ModItems;
import com.reborn.thaumictinkerer.soul.MobSoulTable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;

/** All device behaviour in one tile; each block instance selects a Kind. */
public class TileDevice extends TileEntity implements ITickable, net.minecraft.inventory.IInventory {

    public static final int MAX_PEARLS = 10;
    /** Thaumcraft's arcane pedestal, matched by name so the port stays optional. */
    private static final String PEDESTAL_CLASS = "thaumcraft.common.tiles.TilePedestal";

    private BlockDevice.Kind kind = BlockDevice.Kind.ENCHANTER;
    private ItemStack stored = ItemStack.EMPTY;
    /** The two positions a transvector dislocator swaps when pulsed (binder). */
    private BlockPos dislocA;
    private BlockPos dislocB;
    private boolean poweredLast;
    /** Pearls inserted into a warp gate, each one pointing at another gate. */
    private final java.util.List<ItemStack> pearls = new java.util.ArrayList<>();
    private int destination;
    private boolean active;
    /** True while the repairer actually mended durability this cycle (tookLastTick). */
    private boolean repairing;
    private int cooldown;
    /** Levitational locomotive track, handed over by the two relays. */
    private boolean linked;
    private int relayAX;
    private int relayAZ;
    private int relayBX;
    private int relayBZ;
    private net.minecraft.util.EnumFacing moveDir = net.minecraft.util.EnumFacing.EAST;
    /** True once a redstone signal started the run; stops at a track end. */
    private boolean moving;
    /** Ticks until the next movement step (persisted: the tile moves with the run). */
    private int moveCooldown;

    /* ---------------------------------------------------------- magnet tuning */
    /** Per-axis half-... full size of the working box, one value per axis (1..9). */
    private int rangeX = 3;
    private int rangeY = 3;
    private int rangeZ = 3;
    /** Pull strength 1..5; from 3 up mobs cannot drift out of the field. */
    private int suction = 3;
    /** Mob magnet: 0 = all creatures, 1 = adults only, 2 = babies only. */
    private int ageFilter = 0;
    /** Mob magnet: entity ids pulled / pushed explicitly (empty = everything). */
    private final java.util.Set<String> mobAttract = new java.util.LinkedHashSet<>();
    private final java.util.Set<String> mobRepel = new java.util.LinkedHashSet<>();
    /** Mob magnet: 吸取全部 switch. Off = only the soul moulds below decide. */
    private boolean mobFilterAll = true;
    /** Mob magnet: nine soul mould slots; each mould's NBT is a white/blacklist entry. */
    private final ItemStack[] mobMoulds = new ItemStack[FILTER_SLOTS];
    /** Item magnet: filter stacks and white/blacklist switch. */
    private final ItemStack[] itemFilter = new ItemStack[FILTER_SLOTS];
    private boolean blacklist;
    /** Item magnet: ignore the white/blacklist and the filter slots entirely. */
    private boolean noItemFilter;

    public static final int MAGNET_RANGE_MAX = 17;
    public static final int SUCTION_MAX = 5;
    public static final int FILTER_SLOTS = 9;

    {
        java.util.Arrays.fill(itemFilter, ItemStack.EMPTY);
        java.util.Arrays.fill(mobMoulds, ItemStack.EMPTY);
    }

    public TileDevice() {
    }

    public TileDevice(BlockDevice.Kind kind) {
        this.kind = kind;
        if (kind == BlockDevice.Kind.MAGNET || kind == BlockDevice.Kind.MOB_MAGNET) {
            // Attracting (the blue face) is the default, exactly like the original.
            active = true;
        }
    }

    public BlockDevice.Kind getKind() {
        return kind;
    }

    /** GUI toggle button: flip the magnet between attract (blue) and repel (red). */
    public void toggleActive() {
        active = !active;
        markDirty();
        syncToClient();
    }

    public ItemStack getStored() {
        return stored;
    }

    public boolean isActive() {
        return active;
    }

    /** Mirrors the official {@code TileEntityRepairer.isTookLastTick()}: the top
     * swirl texture lights up only while durability is actually being mended. */
    public boolean isRepairing() {
        return repairing;
    }

    /* -------------------------------------------------------- magnet settings */

    public int getRangeX() {
        return rangeX;
    }

    public int getRangeY() {
        return rangeY;
    }

    public int getRangeZ() {
        return rangeZ;
    }

    public int getSuction() {
        return suction;
    }

    public int getAgeFilter() {
        return ageFilter;
    }

    public boolean isBlacklist() {
        return blacklist;
    }

    public boolean isNoItemFilter() {
        return noItemFilter;
    }

    public java.util.Set<String> getMobAttract() {
        return mobAttract;
    }

    public java.util.Set<String> getMobRepel() {
        return mobRepel;
    }

    public void setMagnetConfig(int rx, int ry, int rz, int suck, int age, boolean black,
                                boolean noFilter) {
        rangeX = clamp(rx, 1, MAGNET_RANGE_MAX);
        rangeY = clamp(ry, 1, MAGNET_RANGE_MAX);
        rangeZ = clamp(rz, 1, MAGNET_RANGE_MAX);
        suction = clamp(suck, 1, SUCTION_MAX);
        ageFilter = clamp(age, 0, 2);
        blacklist = black;
        noItemFilter = noFilter;
        markDirty();
        syncToClient();
    }

    public void setMobFilter(java.util.Set<String> attract, java.util.Set<String> repel) {
        mobAttract.clear();
        mobRepel.clear();
        for (String id : attract) {
            if (isLivingEntity(id)) {
                mobAttract.add(id);
            }
        }
        for (String id : repel) {
            if (isLivingEntity(id) && !mobAttract.contains(id)) {
                mobRepel.add(id);
            }
        }
        markDirty();
        syncToClient();
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static boolean isLivingEntity(String id) {
        try {
            net.minecraft.util.ResourceLocation loc = new net.minecraft.util.ResourceLocation(id);
            Class<?> cls = net.minecraft.entity.EntityList.getClass(loc);
            return cls != null && net.minecraft.entity.EntityLiving.class.isAssignableFrom(cls);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public ItemStack getFilterSlot(int index) {
        return index >= 0 && index < itemFilter.length ? itemFilter[index] : ItemStack.EMPTY;
    }

    public void setFilterSlot(int index, ItemStack stack) {
        if (index >= 0 && index < itemFilter.length) {
            itemFilter[index] = stack == null ? ItemStack.EMPTY : stack;
            markDirty();
        }
    }

    /** Mob magnet: the nine soul mould slots. */
    public ItemStack getMouldSlot(int index) {
        return index >= 0 && index < mobMoulds.length ? mobMoulds[index] : ItemStack.EMPTY;
    }

    public void setMouldSlot(int index, ItemStack stack) {
        if (index >= 0 && index < mobMoulds.length) {
            mobMoulds[index] = stack == null ? ItemStack.EMPTY : stack;
            markDirty();
        }
    }

    /** Mob magnet: true while "attract all" is on. */
    public boolean isMobFilterAll() {
        return mobFilterAll;
    }

    public void setMobFilterAll(boolean value) {
        mobFilterAll = value;
        markDirty();
        syncToClient();
    }

    /** The working box, centred on this magnet (sizes are full lengths). */
    public AxisAlignedBB workingBox() {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;
        return new AxisAlignedBB(
                cx - rangeX / 2.0D, cy - rangeY / 2.0D, cz - rangeZ / 2.0D,
                cx + rangeX / 2.0D, cy + rangeY / 2.0D, cz + rangeZ / 2.0D);
    }

    public boolean onActivated(EntityPlayer player, EnumHand hand, EnumFacing facing,
                               float hitX, float hitY, float hitZ) {
        if (kind == BlockDevice.Kind.WARP_GATE || kind == BlockDevice.Kind.DISLOCATOR) {
            // Both are silent anchors on BOTH sides: returning false lets the
            // click fall through to the held item (the recall focus, or the
            // binder that binds this dislocator). Returning true on the client
            // would swallow the click and the "use item" packet would never be
            // sent, silently killing the held item's onItemUse.
            return false;
        }
        if (world == null || world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        switch (kind) {
            case ENCHANTER:
                return enchant(player, held);
            case ANIMATION_TABLET:
                return tablet(player, held);
            case REPAIRER:
                return repairerSlot(player, held);
            case SPAWNER:
                player.sendStatusMessage(new TextComponentTranslation(
                        "ttmisc.altar.hint"), true);
                return true;
            case DISLOCATOR:
                // Returning false lets the held binder item handle the click:
                // it binds THIS device into its NBT (see ItemConnector).
                return false;
            case MOB_MAGNET:
                if (player.isSneaking()) {
                    active = !active;
                    markDirty();
                    syncToClient();
                    player.sendStatusMessage(new TextComponentTranslation(
                            active ? "ttmisc.magnet.attract" : "ttmisc.magnet.repel"), true);
                    return true;
                }
                openMagnetGui(player);
                return true;
            case MAGNET:
                if (player.isSneaking()) {
                    active = !active;
                    markDirty();
                    syncToClient();
                    player.sendStatusMessage(new TextComponentTranslation(
                            active ? "ttmisc.magnet.attract" : "ttmisc.magnet.repel"), true);
                    return true;
                }
                openMagnetGui(player);
                return true;
            case FUNNEL:
            case MOBILIZER_RELAY:
                active = !active;
                markDirty();
                player.sendStatusMessage(new TextComponentString(
                        kind.id + ": " + (active ? "on" : "off")), true);
                return true;
            case MOBILIZER:
                // The platform has no right-click behaviour at all: it is a pure
                // pass-through-while-sneaking block (see BlockDevice collision).
                return false;
            default:
                return false;
        }
    }

    /** Opens the magnet tuning screen (server side). */
    private void openMagnetGui(EntityPlayer player) {
        syncToClient();
        player.openGui(com.reborn.thaumictinkerer.ThaumicTinkererReborn.instance, 5,
                world, pos.getX(), pos.getY(), pos.getZ());
    }

    private boolean enchant(EntityPlayer player, ItemStack held) {
        if (held.isEmpty() || !held.isItemEnchantable()) {
            return false;
        }
        if (player.experienceLevel < 3) {
            player.sendStatusMessage(new TextComponentString("Requires 3 levels"), true);
            return true;
        }
        EnchantmentHelper.addRandomEnchantment(world.rand, held, 5 + world.rand.nextInt(10), false);
        player.addExperienceLevel(-3);
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS,
                1.0F, 1.0F);
        markDirty();
        return true;
    }

    private boolean tablet(EntityPlayer player, ItemStack held) {
        if (!held.isEmpty() && stored.isEmpty()) {
            stored = held.copy();
            stored.setCount(1);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
            markDirty();
            syncToClient();
            return true;
        }
        if (held.isEmpty()) {
            active = !active;
            markDirty();
            player.sendStatusMessage(new TextComponentString(
                    "Tablet: " + (active ? "on" : "off")), true);
            return true;
        }
        return false;
    }

    /**
     * Thaumic Restorer (奥法修复台): draws one point of Tool essentia from any adjacent
     * essentia transport every ten ticks and mends eight points of durability, exactly
     * as the 1.7.10 {@code TileRepairer} did. While durability is actually being
     * mended the "tookLastTick" flag lights the top swirl texture, as in the
     * official 1.12.2 {@code TileEntityRepairer}.
     */
    private void tickRepairer() {
        if (world.getTotalWorldTime() % 10L != 0L) {
            return;
        }
        ItemStack stack = stored;
        boolean progressing = false;
        if (!stack.isEmpty() && stack.isItemStackDamageable() && stack.getItemDamage() > 0
                && drawToolEssentia()) {
            stack.setItemDamage(Math.max(0, stack.getItemDamage() - 8));
            markDirty();
            progressing = true;
            if (world.rand.nextBoolean()) {
                world.spawnParticle(net.minecraft.util.EnumParticleTypes.ENCHANTMENT_TABLE,
                        pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
                        0.0D, 0.02D, 0.0D);
            }
        }
        // Repairing state or item damage changed -> push to clients so the TESR
        // shows the item, its damage bar and the lit swirl texture.
        if (repairing != progressing) {
            repairing = progressing;
            markDirty();
            syncToClient(); // the off-transition must reach the client too, or the
                            // swirl icon stays lit after the item is repaired
        }
        if (progressing) {
            syncToClient();
        }
    }

    /** Right-click puts an item in or takes it back out (official BlockRepairer). */
    private boolean repairerSlot(EntityPlayer player, ItemStack held) {
        if (stored.isEmpty()) {
            if (held.isEmpty() || !held.isItemStackDamageable()) {
                return false;
            }
            stored = held.copy();
            stored.setCount(1);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
            markDirty();
            // Without this the client never learns an item was stored and the
            // TESR renders an empty cage.
            syncToClient();
            return true;
        }
        ItemStack out = stored;
        stored = ItemStack.EMPTY;
        markDirty();
        syncToClient();
        if (!player.inventory.addItemStackToInventory(out)) {
            player.dropItem(out, false);
        }
        return true;
    }

    private boolean drawToolEssentia() {
        for (EnumFacing facing : EnumFacing.VALUES) {
            TileEntity tile = world.getTileEntity(pos.offset(facing));
            if (!(tile instanceof thaumcraft.api.aspects.IEssentiaTransport)) {
                continue;
            }
            thaumcraft.api.aspects.IEssentiaTransport transport =
                    (thaumcraft.api.aspects.IEssentiaTransport) tile;
            EnumFacing side = facing.getOpposite();
            if (transport.getEssentiaAmount(side) <= 0) {
                continue;
            }
            if (transport.takeEssentia(Aspect.TOOL, 1, side) > 0) {
                return true;
            }
        }
        return false;
    }


    /* ------------------------------------------------- transvector dislocator */

    /** Distance cap between the dislocator and either bound block. */
    public static final int DISLOCATOR_RANGE = 16;

    private static boolean withinDislocatorRange(BlockPos device, BlockPos target) {
        return Math.abs(target.getX() - device.getX()) <= DISLOCATOR_RANGE
                && Math.abs(target.getY() - device.getY()) <= DISLOCATOR_RANGE
                && Math.abs(target.getZ() - device.getZ()) <= DISLOCATOR_RANGE;
    }

    /** Binder: sets the first swap position. Returns false when too far away. */
    public boolean setDislocA(BlockPos target) {
        if (!withinDislocatorRange(pos, target)) {
            return false;
        }
        dislocA = target;
        markDirty();
        return true;
    }

    /** Binder: sets the second swap position. Returns false when too far away. */
    public boolean setDislocB(BlockPos target) {
        if (!withinDislocatorRange(pos, target)) {
            return false;
        }
        dislocB = target;
        markDirty();
        return true;
    }

    public BlockPos getDislocA() {
        return dislocA;
    }

    public BlockPos getDislocB() {
        return dislocB;
    }

    /** Whether the device already knows both swap positions. */
    public boolean isDislocFullyBound() {
        return dislocA != null && dislocB != null;
    }

    /**
     * Transvector Dislocator (矢量转位仪): on a redstone rising edge it swaps the two
     * binder-bound positions; containers keep their whole tile NBT (inventory
     * included) and other tile blocks keep their NBT, like a cardboard box move.
     */
    private void tickDislocator() {
        boolean powered = world.isBlockPowered(pos);
        if (powered == poweredLast) {
            return;
        }
        poweredLast = powered;
        if (!powered || dislocA == null || dislocB == null) {
            return;
        }
        if (dislocA.equals(dislocB)) {
            return;
        }
        swap(dislocA, dislocB);
        world.playSound(null, pos, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.BLOCKS,
                0.6F, 0.6F);
    }

    private void swap(BlockPos a, BlockPos b) {
        IBlockState sa = world.getBlockState(a);
        IBlockState sb = world.getBlockState(b);
        NBTTagCompound ta = tileTag(a);
        NBTTagCompound tb = tileTag(b);

        moveEntities(a, b);
        moveEntities(b, a);

        world.setBlockState(a, sb, 2 | 16);
        world.setBlockState(b, sa, 2 | 16);
        restoreTile(a, tb);
        restoreTile(b, ta);
        world.notifyNeighborsOfStateChange(a, sb.getBlock(), false);
        world.notifyNeighborsOfStateChange(b, sa.getBlock(), false);
    }

    private NBTTagCompound tileTag(BlockPos target) {
        TileEntity tile = world.getTileEntity(target);
        if (tile == null) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        tag.removeTag("x");
        tag.removeTag("y");
        tag.removeTag("z");
        return tag;
    }

    private void restoreTile(BlockPos target, NBTTagCompound tag) {
        TileEntity tile = world.getTileEntity(target);
        if (tile != null && tag != null) {
            tag.setInteger("x", target.getX());
            tag.setInteger("y", target.getY());
            tag.setInteger("z", target.getZ());
            tile.readFromNBT(tag);
            tile.setPos(target);
            tile.markDirty();
        }
    }

    private void moveEntities(BlockPos from, BlockPos to) {
        AxisAlignedBB box = new AxisAlignedBB(from).grow(0.05D);
        for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(null, box)) {
            if (entity instanceof EntityPlayer || entity.isRiding() || entity.isBeingRidden()) {
                continue;
            }
            entity.setPositionAndUpdate(to.getX() + 0.5D, to.getY() + 0.1D, to.getZ() + 0.5D);
        }
    }

    /**
     * Tablet of Necromancy (死灵祭坛), ported from 1.7.10 {@code TileSummon}: every 15
     * seconds it looks for three Thaumcraft pedestals within five blocks on its own
     * level, each holding a soul aspect, and spawns the creature whose triple matches.
     * Normal and dense aspects are consumed; infused ones are kept and only fire once
     * a minute.
     */
    private void tickAltar() {
        int interval = Math.max(20, com.reborn.thaumictinkerer.Config.altarInterval);
        int perRitual = Math.max(1, com.reborn.thaumictinkerer.Config.altarSpawnCount);
        int limit = Math.max(1, com.reborn.thaumictinkerer.Config.altarMobLimit);
        if (world.getTotalWorldTime() % interval != 0L || world.isBlockPowered(pos)) {
            return;
        }
        java.util.List<net.minecraft.inventory.IInventory> pedestals = new java.util.ArrayList<>();
        for (int x = pos.getX() - 5; x <= pos.getX() + 5; x++) {
            for (int z = pos.getZ() - 5; z <= pos.getZ() + 5; z++) {
                TileEntity tile = world.getTileEntity(new BlockPos(x, pos.getY(), z));
                if (!(tile instanceof net.minecraft.inventory.IInventory)
                        || !tile.getClass().getName().equals(PEDESTAL_CLASS)) {
                    continue;
                }
                net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) tile;
                ItemStack stack = inv.getStackInSlot(0);
                if (!stack.isEmpty() && stack.getItem() == ModItems.mobAspect) {
                    pedestals.add(inv);
                }
            }
        }
        for (int i = 0; i < pedestals.size(); i++) {
            for (int j = i + 1; j < pedestals.size(); j++) {
                for (int k = j + 1; k < pedestals.size(); k++) {
                    net.minecraft.inventory.IInventory p1 = pedestals.get(i);
                    net.minecraft.inventory.IInventory p2 = pedestals.get(j);
                    net.minecraft.inventory.IInventory p3 = pedestals.get(k);
                    ItemStack s1 = p1.getStackInSlot(0);
                    ItemStack s2 = p2.getStackInSlot(0);
                    ItemStack s3 = p3.getStackInSlot(0);
                    MobSoulTable.Recipe recipe = MobSoulTable.find(
                            ItemMobAspect.getAspect(s1), ItemMobAspect.getAspect(s2),
                            ItemMobAspect.getAspect(s3));
                    if (recipe == null) {
                        continue;
                    }
                    // Never exceed the configured cap of the same creature nearby.
                    int nearby = world.getEntitiesWithinAABB(recipe.type,
                            new AxisAlignedBB(pos).grow(2.5D)).size();
                    if (nearby >= limit) {
                        return;
                    }
                    for (int n = 0; n < perRitual && nearby + n < limit; n++) {
                        Entity spawned = MobSoulTable.create(recipe.type, world);
                        if (!(spawned instanceof EntityLivingBase)) {
                            break;
                        }
                        EntityLivingBase living = (EntityLivingBase) spawned;
                        living.setLocationAndAngles(pos.getX() + 0.5D + (world.rand.nextDouble() - 0.5D),
                                pos.getY() + 1.0D,
                                pos.getZ() + 0.5D + (world.rand.nextDouble() - 0.5D),
                                world.rand.nextFloat() * 360.0F, 0.0F);
                        if (living instanceof EntityLiving) {
                            ((EntityLiving) living).onInitialSpawn(
                                    world.getDifficultyForLocation(pos), null);
                        }
                        world.spawnEntity(living);
                    }
                    spend(p1);
                    spend(p2);
                    spend(p3);
                    world.playSound(null, pos, SoundEvents.BLOCK_PORTAL_TRAVEL,
                            SoundCategory.BLOCKS, 0.4F, 1.2F);
                    return;
                }
            }
        }
    }


    /** Uses up one summoning from a pedestal; clears it when exhausted. */
    private static void spend(net.minecraft.inventory.IInventory pedestal) {
        ItemStack stack = pedestal.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }
        if (!ItemMobAspect.consumeUse(stack)) {
            pedestal.setInventorySlotContents(0, ItemStack.EMPTY);
        } else {
            pedestal.setInventorySlotContents(0, stack);
        }
    }

    /** Gate contents, dropped when the block is broken (legacy saves only). */
    public java.util.List<ItemStack> getPearls() {
        return pearls;
    }

    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        if (kind == BlockDevice.Kind.ANIMATION_TABLET || kind == BlockDevice.Kind.MOBILIZER_RELAY) {
            // Old saves hold this generic tile where a dedicated one now lives.
            migrateLegacyTile();
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        switch (kind) {
            case ANIMATION_TABLET:
                tickTablet();
                break;
            case SPAWNER:
                tickAltar();
                break;
            case MAGNET:
                if (world.isBlockPowered(pos)) {
                    moveItems(active);
                }
                break;
            case MOB_MAGNET:
                if (world.isBlockPowered(pos)) {
                    moveMobs(active);
                }
                break;
            case REPAIRER:
                tickRepairer();
                break;
            case FUNNEL:
                tickFunnel();
                break;
            case DISLOCATOR:
                tickDislocator();
                break;
            case MOBILIZER:
                tickMobilizer();
                break;
            default:
                break;
        }
    }

    /* ------------------------------------------------------- levitational locomotive */

    public boolean isLinked() {
        return linked;
    }

    /** Called by a relay pair to put this locomotive on their beam. */
    public void linkTrack(int ax, int az, int bx, int bz, net.minecraft.util.EnumFacing dir) {
        relayAX = ax;
        relayAZ = az;
        relayBX = bx;
        relayBZ = bz;
        linked = true;
        moveDir = dir == null ? net.minecraft.util.EnumFacing.EAST : dir;
        markDirty();
    }

    /**
     * Levitational Locomotive (仙域平台): rides the beam between two relays, carrying the
     * block above it. A redstone signal starts the run; at a track end it reverses when
     * the signal is still there (lever) and stops when it is gone (button).
     */
    private void tickMobilizer() {
        if (!linked) {
            return;
        }
        if (!(world.getTileEntity(new BlockPos(relayAX, pos.getY(), relayAZ)) instanceof TileRelay)
                || !(world.getTileEntity(new BlockPos(relayBX, pos.getY(), relayBZ))
                instanceof TileRelay)) {
            linked = false;
            moving = false;
            markDirty();
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (powered && !moving) {
            // Signal received: start the run towards the far relay, first step
            // right away (the old global-time-modulo cadence could sit idle
            // for a whole interval before the first decision).
            moving = true;
            moveCooldown = 1;
            markDirty();
        }
        if (!moving || --moveCooldown > 0) {
            return;
        }
        moveCooldown = Math.max(10, Math.min(40, com.reborn.thaumictinkerer.Config.mobilizerInterval));
        BlockPos ahead = pos.offset(moveDir);
        if (isRelayBlock(ahead)) {
            // Reached the end of the track.
            if (powered) {
                // Persistent signal: turn around and head back.
                moveDir = moveDir.getOpposite();
            } else {
                // One-shot signal (button): stop here.
                moving = false;
            }
            markDirty();
        } else if (!canEnter(ahead)) {
            moveDir = moveDir.getOpposite();
            markDirty();
        } else {
            movePassenger(ahead.up());
            shiftSelf(ahead);
        }
    }

    private boolean isRelayBlock(BlockPos target) {
        return world.getBlockState(target).getBlock() == com.reborn.thaumictinkerer.registry.ModBlocks
                .DEVICES.get(com.reborn.thaumictinkerer.blocks.BlockDevice.Kind.MOBILIZER_RELAY);
    }

    private boolean canEnter(BlockPos target) {
        return world.isAirBlock(target) && world.isAirBlock(target.up());
    }

    /** Carries the block (and its tile data) that sits on top of the platform. */
    private void movePassenger(BlockPos target) {
        BlockPos above = pos.up();
        net.minecraft.block.state.IBlockState state = world.getBlockState(above);
        if (state.getBlock().isAir(state, world, above)) {
            return;
        }
        if (state.getBlock() == net.minecraft.init.Blocks.BEDROCK
                || state.getBlock() == net.minecraft.init.Blocks.OBSIDIAN
                || state.getBlock() instanceof BlockDevice) {
            return;
        }
        if (world.isBlockPowered(above)) {
            return;
        }
        NBTTagCompound tag = null;
        TileEntity tile = world.getTileEntity(above);
        if (tile != null) {
            tag = new NBTTagCompound();
            tile.writeToNBT(tag);
        }
        world.removeTileEntity(above);
        world.setBlockToAir(above);
        world.setBlockState(target, state, 3);
        if (tag != null) {
            TileEntity fresh = world.getTileEntity(target);
            fresh = createTileFor(state, target);
            if (fresh != null) {
                tag.setInteger("x", target.getX());
                tag.setInteger("y", target.getY());
                tag.setInteger("z", target.getZ());
                fresh.readFromNBT(tag);
                fresh.markDirty();
            }
        }
        // Without this the client only learns the block moved and rebuilds a
        // DEFAULT tile (an enchanter!) — the platform would lose its model.
        world.notifyBlockUpdate(target, state, state, 3);
        world.notifyNeighborsOfStateChange(target, state.getBlock(), false);
    }

    /** Moves the locomotive itself, tile data included. */
    private void shiftSelf(BlockPos target) {
        net.minecraft.block.state.IBlockState self = world.getBlockState(pos);
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        world.removeTileEntity(pos);
        world.setBlockToAir(pos);
        world.setBlockState(target, self, 3);
        TileEntity fresh = world.getTileEntity(target);
        if (fresh == null) {
            fresh = createTileFor(self, target);
        }
        if (fresh != null) {
            tag.setInteger("x", target.getX());
            tag.setInteger("y", target.getY());
            tag.setInteger("z", target.getZ());
            fresh.readFromNBT(tag);
            fresh.markDirty();
        }
        // Push the restored tile (linked track, heading) to clients,
        // otherwise they rebuild a default enchanter tile at the new spot.
        world.notifyBlockUpdate(target, self, self, 3);
        world.notifyNeighborsOfStateChange(target, self.getBlock(), false);
    }

    /** Swaps this generic tile for the dedicated implementation on an old save. */
    private void migrateLegacyTile() {
        net.minecraft.block.Block block = world.getBlockState(pos).getBlock();
        if (!(block instanceof BlockDevice)) {
            return;
        }
        TileEntity fresh = ((BlockDevice) block).createNewTileEntity(world, 0);
        if (fresh instanceof TileTablet) {
            ((TileTablet) fresh).setInventorySlotContents(TileTablet.SLOT, stored);
        }
        world.removeTileEntity(pos);
        world.setTileEntity(pos, fresh);
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }

    /** Makes a tile entity for a moved block, since Block lost that helper in 1.12. */
    private TileEntity createTileFor(net.minecraft.block.state.IBlockState state, BlockPos target) {
        net.minecraft.block.Block block = state.getBlock();
        if (!(block instanceof net.minecraft.block.BlockContainer)) {
            return null;
        }
        TileEntity fresh = ((net.minecraft.block.BlockContainer) block).createNewTileEntity(world,
                block.getMetaFromState(state));
        if (fresh != null) {
            world.setTileEntity(target, fresh);
        }
        return fresh;
    }

    private void tickTablet() {
        if (!active || stored.isEmpty() || world.getTotalWorldTime() % 20L != 0L) {
            return;
        }
        EntityPlayer actor = world.getClosestPlayer(pos.getX(), pos.getY(), pos.getZ(), 8.0D, false);
        if (actor == null) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        EnumFacing facing = state.getBlock() instanceof BlockDevice
                ? state.getValue(BlockDevice.FACING) : EnumFacing.NORTH;
        BlockPos target = pos.offset(facing);
        ItemStack copy = stored.copy();
        copy.getItem().onItemUse(actor, world, target, EnumHand.MAIN_HAND, EnumFacing.UP,
                0.5F, 0.5F, 0.5F);
    }

    /**
     * Essentia funnel (要素漏斗), ported from {@code TileFunnel}: one point at a time
     * from the jar above into the jar below, and only when the lower jar accepts it.
     */
    private void tickFunnel() {
        if (world.getTotalWorldTime() % 5L != 0L) {
            return;
        }
        TileEntity above = world.getTileEntity(pos.up());
        TileEntity below = world.getTileEntity(pos.down());
        if (!(above instanceof thaumcraft.api.aspects.IAspectContainer)
                || !(below instanceof thaumcraft.api.aspects.IAspectContainer)) {
            return;
        }
        thaumcraft.api.aspects.IAspectContainer from =
                (thaumcraft.api.aspects.IAspectContainer) above;
        thaumcraft.api.aspects.IAspectContainer to =
                (thaumcraft.api.aspects.IAspectContainer) below;
        AspectList source = from.getAspects();
        if (source == null || source.size() == 0) {
            return;
        }
        AspectList target = to.getAspects();
        // User spec: move the ENTIRE content of the upper container into the
        // lower one in one shot — the upper container is debited directly, the
        // lower one credited directly. Works for jars, the essentia storage
        // and any other IAspectContainer.
        boolean movedAny = false;
        for (Aspect aspect : source.getAspects()) {
            int amount = source.getAmount(aspect);
            if (amount <= 0 || !to.doesContainerAccept(aspect)) {
                continue;
            }
            // A partly filled lower jar only takes its own aspect.
            if (target != null && target.size() > 0 && target.getAmount(aspect) <= 0) {
                continue;
            }
            // FOREVA's addToContainer returns the REMAINDER, not the amount it
            // stored: when the lower jar is full it hands everything back. Only
            // debit the upper container for what the lower one actually kept.
            int leftover = to.addToContainer(aspect, amount);
            int stored = amount - leftover;
            if (stored > 0) {
                if (from.takeFromContainer(aspect, stored)) {
                    movedAny = true;
                } else {
                    // Upper container changed underneath us: give it back.
                    to.takeFromContainer(aspect, stored);
                }
            }
        }
        if (movedAny) {
            markDirty();
        }
    }

    /** Kinetic attractor: filtered items within the working box. */
    private void moveItems(boolean attract) {
        AxisAlignedBB box = workingBox();
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, box)) {
            if (passesItemFilter(item.getItem())) {
                pull(item, attract);
            }
        }
    }

    /** Corporeal attractor: living creatures, filtered, attracted or pushed. */
    private void moveMobs(boolean attract) {
        AxisAlignedBB box = workingBox();
        boolean repath = world.getTotalWorldTime() % 20L == 0L;
        // 吸取全部：开 pulls every creature; 关 hands the decision to the soul
        // moulds: whitelist mode attracts only matching creatures, blacklist
        // mode repels them (everything else is attracted).
        boolean filterAll = isMobFilterAll();
        boolean blacklist = isBlacklist();
        for (EntityLivingBase living : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (living instanceof EntityPlayer) {
                continue;
            }
            boolean mode = attract;
            if (!filterAll) {
                boolean matched = false;
                for (ItemStack mould : mobMoulds) {
                    if (!mould.isEmpty() && ItemSoulMould.matches(mould, living)) {
                        matched = true;
                        break;
                    }
                }
                // Whitelist: only moulded creatures feel the field. Blacklist:
                // moulded creatures are ignored, everything else feels it.
                if (matched == blacklist) {
                    continue;
                }
            }
            // Navigation-driven like the 1.7.10 original: an idle mob's own AI
            // walks it toward/away from the magnet, so the mode is visible the
            // instant it flips — not only after the creature has been attacked
            // and its AI woke up. The velocity nudge below keeps it snappy.
            navigateMob(living, mode, repath);
            pull(living, mode);
        }
    }

    /**
     * Gives a creature a path toward (attract) or away from (repel) the magnet.
     * Attraction stops one and a half blocks short so creatures crowd around
     * the magnet instead of trying to walk into it; repulsion retargets every
     * second so the mob keeps retreating for as long as the field is on.
     */
    private void navigateMob(EntityLivingBase living, boolean attract, boolean repath) {
        if (!(living instanceof EntityLiving)) {
            return;
        }
        EntityLiving mob = (EntityLiving) living;
        if (!repath && !mob.getNavigator().noPath()) {
            return;
        }
        double mx = pos.getX() + 0.5D;
        double mz = pos.getZ() + 0.5D;
        double dx = living.posX - mx;
        double dz = living.posZ - mz;
        double hd = Math.sqrt(dx * dx + dz * dz);
        if (hd < 0.5D) {
            dx = mob.getRNG().nextDouble() - 0.5D;
            dz = mob.getRNG().nextDouble() - 0.5D;
            hd = 0.001D;
        }
        double nx = dx / hd;
        double nz = dz / hd;
        double tx;
        double tz;
        if (attract) {
            tx = mx + nx * 1.6D;
            tz = mz + nz * 1.6D;
        } else {
            tx = living.posX + nx * 8.0D;
            tz = living.posZ + nz * 8.0D;
        }
        mob.getNavigator().tryMoveToXYZ(tx, pos.getY(), tz, 1.1D);
    }

    /** Does the dropped item pass the item magnet's white/blacklist? */
    private boolean passesItemFilter(ItemStack stack) {
        if (noItemFilter) {
            return true;
        }
        boolean anyFilter = false;
        for (ItemStack filter : itemFilter) {
            if (!filter.isEmpty()) {
                anyFilter = true;
                if (filter.getItem() == stack.getItem()
                        && filter.getItemDamage() == stack.getItemDamage()) {
                    return !blacklist;
                }
            }
        }
        return !anyFilter || blacklist;
    }

    /** Acceleration per suction level; level five is nearly three times level three. */
    private static final double[] SUCTION_SPEED = {0.010D, 0.025D, 0.050D, 0.090D, 0.140D};

    /**
     * Suction-driven pull. Strength 1..5 scales the acceleration and from level
     * three on creatures lose part of their outward drift: 50% at three, 80% at
     * four and the full component at five, so an aggrieved monster cannot leave
     * the field.
     */
    private void pull(Entity entity, boolean attract) {
        double cx = pos.getX() + 0.5D - entity.posX;
        double cz = pos.getZ() + 0.5D - entity.posZ;
        double dist = Math.sqrt(cx * cx + cz * cz);
        // Living creatures are pulled horizontally only: y-directed suction shoves
        // them into the ground or into the magnet's own cell, where wedged mobs then
        // trip the vanilla pathfinder NPE (WalkNodeProcessor#getSafePoint) on tick.
        boolean living = entity instanceof EntityLiving;
        if (dist < (living ? 1.1D : 0.8D)) {
            return;
        }
        double speed = SUCTION_SPEED[Math.min(SUCTION_SPEED.length - 1, suction - 1)];
        double dir = attract ? 1.0D : -1.0D;
        entity.motionX += cx / dist * speed * dir;
        entity.motionZ += cz / dist * speed * dir;
        if (!living) {
            double cy = pos.getY() + 0.5D - entity.posY;
            entity.motionY += cy / (dist + 0.001D) * speed * dir;
        }
        if (living && suction >= 3) {
            double damp = suction >= 5 ? 1.0D : suction >= 4 ? 0.8D : 0.5D;
            // Anti-escape: strip the outward velocity component, so an aggrieved
            // monster cannot walk/fly away from the magnet.
            double ox = -cx / dist * dir;
            double oz = -cz / dist * dir;
            double outward = entity.motionX * ox + entity.motionZ * oz;
            if (outward > 0.0D) {
                entity.motionX -= ox * outward * damp;
                entity.motionZ -= oz * outward * damp;
            }
        }
        if (entity instanceof net.minecraft.entity.item.EntityXPOrb) {
            entity.motionY += 0.01D;
        }
    }


    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("kind")) {
            try {
                kind = BlockDevice.Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException ignored) {
                kind = BlockDevice.Kind.ENCHANTER;
            }
        }
        stored = tag.hasKey("stored") ? new ItemStack(tag.getCompoundTag("stored")) : ItemStack.EMPTY;
        dislocA = tag.hasKey("dislocA") ? NBTUtil.getPosFromTag(tag.getCompoundTag("dislocA"))
                : tag.hasKey("dislocTarget") ? NBTUtil.getPosFromTag(tag.getCompoundTag("dislocTarget"))
                : null;
        dislocB = tag.hasKey("dislocB") ? NBTUtil.getPosFromTag(tag.getCompoundTag("dislocB")) : null;
        active = tag.getBoolean("active");
        repairing = tag.getBoolean("repairing");
        cooldown = tag.getInteger("cooldown");
        destination = tag.getInteger("destination");
        poweredLast = tag.getBoolean("poweredLast");
        linked = tag.getBoolean("linked");
        relayAX = tag.getInteger("relayAX");
        relayAZ = tag.getInteger("relayAZ");
        relayBX = tag.getInteger("relayBX");
        relayBZ = tag.getInteger("relayBZ");
        moveDir = net.minecraft.util.EnumFacing.byIndex(tag.getInteger("moveDir"));
        moving = tag.getBoolean("moving");
        moveCooldown = tag.getInteger("moveCooldown");
        rangeX = clamp(tag.getInteger("rangeX"), 1, MAGNET_RANGE_MAX);
        rangeY = clamp(tag.getInteger("rangeY"), 1, MAGNET_RANGE_MAX);
        rangeZ = clamp(tag.getInteger("rangeZ"), 1, MAGNET_RANGE_MAX);
        suction = clamp(tag.getInteger("suction"), 1, SUCTION_MAX);
        ageFilter = clamp(tag.getInteger("ageFilter"), 0, 2);
        blacklist = tag.getBoolean("blacklist");
        noItemFilter = tag.getBoolean("noItemFilter");
        mobAttract.clear();
        mobRepel.clear();
        NBTTagList attractList = tag.getTagList("mobAttract", 8);
        for (int i = 0; i < attractList.tagCount(); i++) {
            mobAttract.add(attractList.getStringTagAt(i));
        }
        NBTTagList repelList = tag.getTagList("mobRepel", 8);
        for (int i = 0; i < repelList.tagCount(); i++) {
            mobRepel.add(repelList.getStringTagAt(i));
        }
        for (int i = 0; i < itemFilter.length; i++) {
            itemFilter[i] = tag.hasKey("filter" + i)
                    ? new ItemStack(tag.getCompoundTag("filter" + i)) : ItemStack.EMPTY;
        }
        mobFilterAll = !tag.hasKey("mobFilterAll") || tag.getBoolean("mobFilterAll");
        for (int i = 0; i < mobMoulds.length; i++) {
            mobMoulds[i] = tag.hasKey("mouldSlot" + i)
                    ? new ItemStack(tag.getCompoundTag("mouldSlot" + i)) : ItemStack.EMPTY;
        }
        pearls.clear();
        NBTTagList list = tag.getTagList("pearls", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            pearls.add(new ItemStack(list.getCompoundTagAt(i)));
        }
    }

    /** Renderers on the client need the polarity, the stored item and the relay pair. */
    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
                             net.minecraft.network.play.server.SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }

    /** Sends this tile to nearby clients after a visual change. */
    private void syncToClient() {
        if (world != null && !world.isRemote) {
            net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("kind", kind.name());
        if (!stored.isEmpty()) {
            NBTTagCompound storedTag = new NBTTagCompound();
            stored.writeToNBT(storedTag);
            tag.setTag("stored", storedTag);
        }
        tag.setBoolean("active", active);
        tag.setBoolean("repairing", repairing);
        tag.setInteger("cooldown", cooldown);
        tag.setInteger("destination", destination);
        tag.setBoolean("poweredLast", poweredLast);
        tag.setBoolean("linked", linked);
        tag.setInteger("relayAX", relayAX);
        tag.setInteger("relayAZ", relayAZ);
        tag.setInteger("relayBX", relayBX);
        tag.setInteger("relayBZ", relayBZ);
        tag.setInteger("moveDir", moveDir.getIndex());
        tag.setBoolean("moving", moving);
        tag.setInteger("moveCooldown", moveCooldown);
        tag.setInteger("rangeX", rangeX);
        tag.setInteger("rangeY", rangeY);
        tag.setInteger("rangeZ", rangeZ);
        tag.setInteger("suction", suction);
        tag.setInteger("ageFilter", ageFilter);
        tag.setBoolean("blacklist", blacklist);
        tag.setBoolean("noItemFilter", noItemFilter);
        NBTTagList attractList = new NBTTagList();
        for (String id : mobAttract) {
            attractList.appendTag(new net.minecraft.nbt.NBTTagString(id));
        }
        tag.setTag("mobAttract", attractList);
        NBTTagList repelList = new NBTTagList();
        for (String id : mobRepel) {
            repelList.appendTag(new net.minecraft.nbt.NBTTagString(id));
        }
        tag.setTag("mobRepel", repelList);
        for (int i = 0; i < itemFilter.length; i++) {
            if (!itemFilter[i].isEmpty()) {
                NBTTagCompound filterTag = new NBTTagCompound();
                itemFilter[i].writeToNBT(filterTag);
                tag.setTag("filter" + i, filterTag);
            }
        }
        tag.setBoolean("mobFilterAll", mobFilterAll);
        for (int i = 0; i < mobMoulds.length; i++) {
            if (!mobMoulds[i].isEmpty()) {
                NBTTagCompound mouldNbt = new NBTTagCompound();
                mobMoulds[i].writeToNBT(mouldNbt);
                tag.setTag("mouldSlot" + i, mouldNbt);
            }
        }
        if (dislocA != null) {
            tag.setTag("dislocA", NBTUtil.createPosTag(dislocA));
        }
        if (dislocB != null) {
            tag.setTag("dislocB", NBTUtil.createPosTag(dislocB));
        }
        NBTTagList list = new NBTTagList();
        for (ItemStack pearl : pearls) {
            NBTTagCompound pearlTag = new NBTTagCompound();
            pearl.writeToNBT(pearlTag);
            list.appendTag(pearlTag);
        }
        tag.setTag("pearls", list);
        return tag;
    }
    /* ------------------------------------------------------- warp gate slots */

    @Override
    public int getSizeInventory() {
        return MAX_PEARLS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack pearl : pearls) {
            if (!pearl.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < pearls.size() ? pearls.get(index) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        ItemStack stack = getStackInSlot(index);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        pearls.set(index, ItemStack.EMPTY);
        markDirty();
        return stack;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        ItemStack stack = getStackInSlot(index);
        if (!stack.isEmpty()) {
            pearls.set(index, ItemStack.EMPTY);
            markDirty();
        }
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 0 || index >= MAX_PEARLS) {
            return;
        }
        while (pearls.size() <= index) {
            pearls.add(ItemStack.EMPTY);
        }
        pearls.set(index, stack == null ? ItemStack.EMPTY : stack);
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world != null && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModItems.skyPearl;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        pearls.clear();
    }

    @Override
    public String getName() {
        return "container.thaumictinkererreborn.warp_gate";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public net.minecraft.util.text.ITextComponent getDisplayName() {
        return new TextComponentString(getName());
    }
}
