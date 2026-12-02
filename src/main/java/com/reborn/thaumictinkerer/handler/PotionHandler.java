package com.reborn.thaumictinkerer.handler;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.blocks.BlockDevice;
import com.reborn.thaumictinkerer.potions.ModPotions;
import com.reborn.thaumictinkerer.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Runtime behaviour of the four elemental imbuements, per the item spec:
 *
 * <ul>
 * <li><b>Aer</b> (wind): an attack blows the creature five blocks skyward and
 *     three wind orbs rising from underneath strike it.</li>
 * <li><b>Ignis</b> (fire): an attack sets the creature ablaze; the flames die
 *     out on their own after four seconds.</li>
 * <li><b>Terra</b> (earth): an attack raises a forcefield between the player
 *     and the creature; it dissolves after four seconds.</li>
 * <li><b>Aqua</b> (water): lava within a 5x5x5 box around the player freezes
 *     into packed ice while the imbuement lasts.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class PotionHandler {

    private static final Random RAND = new Random();

    /** Wind strikes still owed to a target (3 orbs, one every 10 ticks). */
    private static final List<WindStrike> WIND_STRIKES = new ArrayList<>();
    private static final int ORB_DAMAGE = 3;
    private static final int ORB_INTERVAL = 10;
    private static final int ORB_FIRST_DELAY = 10;

    /** Forcefield blocks raised by the earth imbuement, gone after 4 seconds. */
    private static final List<TemporaryWall> WALLS = new ArrayList<>();
    private static final long WALL_LIFE = 80L;

    private PotionHandler() {
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        // The wind orbs themselves count as projectiles; without this guard
        // each orb hit would relaunch the creature and schedule new orbs forever.
        if (event.getSource().isProjectile()
                || !(event.getSource().getTrueSource() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getSource().getTrueSource();
        Entity target = event.getEntity();
        if (player.world.isRemote || target == null || target == player) {
            return;
        }

        if (ModPotions.has(player, ModPotions.AER)) {
            // Blow the creature five blocks into the air, then three orbs
            // rising from below hit it one after another.
            Vec3d push = new Vec3d(target.posX - player.posX, 0.0D, target.posZ - player.posZ);
            if (push.lengthSquared() < 1.0e-4D) {
                push = new Vec3d(RAND.nextDouble() - 0.5D, 0.0D, RAND.nextDouble() - 0.5D);
            }
            push = push.normalize().scale(0.3D);
            target.motionX = push.x;
            // ~5 blocks of lift for a normal-sized creature.
            target.motionY = 1.0D;
            target.motionZ = push.z;
            target.fallDistance = 0.0F;
            target.velocityChanged = true;
            windBurst(target.world, target, 14);
            WIND_STRIKES.add(new WindStrike(player, target, ORB_FIRST_DELAY, 3));
        }
        if (ModPotions.has(player, ModPotions.IGNIS)) {
            // Four seconds of flame, then it burns out on its own.
            target.setFire(4);
            fireBurst(target.world, target);
        }
        if (ModPotions.has(player, ModPotions.TERRA)) {
            buildWall(player, target);
        }
    }

    /** Earth imbuement raises a forcefield plane between player and target. */
    private static void buildWall(EntityPlayer player, Entity target) {
        Block wall = ModBlocks.DEVICES.get(BlockDevice.Kind.FORCEFIELD);
        if (wall == null) {
            return;
        }
        boolean xAxis = Math.abs(target.posZ - player.posZ) < Math.abs(target.posX - player.posX);
        int centerX = MathHelper.floor((target.posX + player.posX) / 2.0D);
        int centerY = MathHelper.floor(player.posY) + 2;
        int centerZ = MathHelper.floor((target.posZ + player.posZ) / 2.0D);

        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                BlockPos pos = xAxis ? new BlockPos(centerX, centerY + i, centerZ + j)
                        : new BlockPos(centerX + j, centerY + i, centerZ);
                if (player.world.isAirBlock(pos)) {
                    player.world.setBlockState(pos, wall.getDefaultState(), 3);
                    WALLS.add(new TemporaryWall(player.world, pos,
                            player.world.getTotalWorldTime() + WALL_LIFE));
                }
            }
        }
    }

    /** Removes forcefield blocks whose four seconds are up. */
    private static void expireWalls() {
        Iterator<TemporaryWall> it = WALLS.iterator();
        while (it.hasNext()) {
            TemporaryWall wall = it.next();
            if (wall.world.getTotalWorldTime() < wall.expires) {
                continue;
            }
            it.remove();
            Block field = ModBlocks.DEVICES.get(BlockDevice.Kind.FORCEFIELD);
            if (field == null || !wall.world.isBlockLoaded(wall.pos)) {
                continue;
            }
            if (wall.world.getBlockState(wall.pos).getBlock() == field) {
                wall.world.setBlockToAir(wall.pos);
            }
        }
    }

    /** A forcefield block conjured by the earth imbuement, with its expiry time. */
    private static final class TemporaryWall {

        final net.minecraft.world.World world;
        final BlockPos pos;
        final long expires;

        TemporaryWall(net.minecraft.world.World world, BlockPos pos, long expires) {
            this.world = world;
            this.pos = pos;
            this.expires = expires;
        }
    }

    /** One pending hit from the wind orbs rising under an aer-struck target. */
    private static final class WindStrike {

        final EntityPlayer player;
        final Entity target;
        int delay;
        int orbs;

        WindStrike(EntityPlayer player, Entity target, int delay, int orbs) {
            this.player = player;
            this.target = target;
            this.delay = delay;
            this.orbs = orbs;
        }
    }

    private static void processWindStrikes() {
        Iterator<WindStrike> it = WIND_STRIKES.iterator();
        while (it.hasNext()) {
            WindStrike strike = it.next();
            Entity target = strike.target;
            if (strike.orbs <= 0 || target == null || target.isDead
                    || !target.isEntityAlive()
                    || !target.world.isBlockLoaded(target.getPosition())) {
                it.remove();
                continue;
            }
            if (--strike.delay > 0) {
                continue;
            }
            strike.orbs--;
            strike.delay = ORB_INTERVAL;
            // The orb rising from underneath hurts and nudges the creature up.
            target.attackEntityFrom(
                    DamageSource.causePlayerDamage(strike.player).setProjectile(), ORB_DAMAGE);
            target.motionY += 0.25D;
            target.velocityChanged = true;
            windBurst(target.world, target, 10);
        }
    }

    private static void windBurst(net.minecraft.world.World world, Entity target, int count) {
        for (int i = 0; i < count; i++) {
            world.spawnParticle(EnumParticleTypes.CLOUD,
                    target.posX + (RAND.nextDouble() - 0.5D) * target.width * 1.4D,
                    target.posY - 1.0D + RAND.nextDouble() * target.height,
                    target.posZ + (RAND.nextDouble() - 0.5D) * target.width * 1.4D,
                    0.0D, 0.25D + RAND.nextDouble() * 0.2D, 0.0D);
        }
    }

    private static void fireBurst(net.minecraft.world.World world, Entity target) {
        for (int i = 0; i < 16; i++) {
            world.spawnParticle(EnumParticleTypes.FLAME,
                    target.posX + (RAND.nextDouble() - 0.5D) * target.width * 1.4D,
                    target.posY + RAND.nextDouble() * target.height * 1.2D,
                    target.posZ + (RAND.nextDouble() - 0.5D) * target.width * 1.4D,
                    0.0D, 0.05D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        EntityPlayer player = event.player;
        if (player.world.isRemote || !ModPotions.has(player, ModPotions.AQUA)) {
            return;
        }
        // Water imbuement: lava in a 5x5x5 box around the caster freezes.
        BlockPos base = player.getPosition();
        for (BlockPos pos : BlockPos.getAllInBox(base.add(-2, -2, -2), base.add(2, 2, 2))) {
            IBlockState state = player.world.getBlockState(pos);
            if (state.getBlock() == Blocks.LAVA || state.getBlock() == Blocks.FLOWING_LAVA) {
                player.world.setBlockState(pos, Blocks.PACKED_ICE.getDefaultState(), 3);
                player.world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK,
                        SoundCategory.BLOCKS, 0.5F, 1.6F);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        expireWalls();
        processWindStrikes();
    }
}
