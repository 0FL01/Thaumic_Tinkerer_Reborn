package com.reborn.thaumictinkerer.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;

/**
 * Dense fog rendering for the bottled gases (光明/暗影气瓶).
 *
 * <p>The gas block itself is invisible (air semantics), so the cloud is drawn
 * purely with particles. Vanilla's randomDisplayTick only fires on random
 * ticks (~once a minute per block), far too sparse to read as "a cloud of
 * smoke", so this handler scans the volume around the player every other tick
 * and emits a billowing puff of particles per gas cell: white mist for the
 * light gas, thick black smoke for the shadow gas. The density is tuned so a
 * single cell reads as an opaque smoke ball that hides what is behind it.</p>
 */
public final class ClientGasFog {

    /** Chebyshev radius scanned around the player each pass. */
    private static final int RADIUS = 9;
    /** Upper bound of gas cells rendered per pass (bounds particle cost). */
    private static final int MAX_CELLS = 96;

    private static final Random RAND = new Random();

    private ClientGasFog() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        net.minecraft.entity.player.EntityPlayer player = mc.player;
        if (world == null || player == null || mc.isGamePaused()) {
            return;
        }
        if (world.getTotalWorldTime() % 2L != 0L) {
            return;
        }

        BlockPos center = new BlockPos(player);
        int cells = 0;
        for (BlockPos p : BlockPos.getAllInBox(center.add(-RADIUS, -RADIUS, -RADIUS),
                center.add(RADIUS, RADIUS, RADIUS))) {
            // Only the bottled gases smoke; the nitor-gas light block is a
            // particle-free invisible lamp and must stay that way.
            net.minecraft.block.Block block = world.getBlockState(p).getBlock();
            if (block != com.reborn.thaumictinkerer.registry.ModBlocks.gaseousLight
                    && block != com.reborn.thaumictinkerer.registry.ModBlocks.gaseousShadow) {
                continue;
            }
            if (++cells > MAX_CELLS) {
                return;
            }
            emit(world, p, player.posX, player.posY, player.posZ);
        }
    }

    /** One pass of smoke for a single gas cell. */
    private static void emit(World world, BlockPos pos, double px, double py, double pz) {
        double dist = Math.sqrt(pos.distanceSq(px, py, pz));
        if (dist > 14.0D) {
            return;
        }
        // Fade the emission near the scan edge so cells don't pop in/out.
        float fade = dist < 10.0D ? 1.0F : (float) ((14.0D - dist) / 4.0D);
        boolean light = world.getBlockState(pos).getBlock() == com.reborn.thaumictinkerer.registry.ModBlocks.gaseousLight;

        double ox = pos.getX() + 0.5D;
        double oy = pos.getY() + 0.5D;
        double oz = pos.getZ() + 0.5D;
        if (light) {
            // White mist: wide slow puffs that pile up into an opaque ball.
            for (int i = 0; i < 3; i++) {
                world.spawnParticle(EnumParticleTypes.CLOUD,
                        ox + rnd(0.35D), oy + rnd(0.35D), oz + rnd(0.35D),
                        rnd(0.008D), 0.004D + RAND.nextDouble() * 0.008D, rnd(0.008D));
            }
            if (RAND.nextFloat() < 0.25F * fade) {
                world.spawnParticle(EnumParticleTypes.END_ROD,
                        ox + rnd(0.4D), oy + rnd(0.4D), oz + rnd(0.4D), 0.0D, 0.008D, 0.0D);
            }
        } else {
            // Black smoke: big roiling puffs that hide the cell behind them.
            for (int i = 0; i < 2; i++) {
                world.spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                        ox + rnd(0.3D), oy + rnd(0.3D), oz + rnd(0.3D),
                        rnd(0.01D), 0.01D + RAND.nextDouble() * 0.015D, rnd(0.01D));
            }
            for (int i = 0; i < 2; i++) {
                world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
                        ox + rnd(0.4D), oy + rnd(0.4D), oz + rnd(0.4D),
                        rnd(0.015D), 0.02D + RAND.nextDouble() * 0.02D, rnd(0.015D));
            }
        }
    }

    private static double rnd(double spread) {
        return (RAND.nextDouble() - 0.5D) * 2.0D * spread;
    }
}
