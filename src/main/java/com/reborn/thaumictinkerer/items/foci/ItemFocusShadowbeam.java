package com.reborn.thaumictinkerer.items.foci;

import com.reborn.thaumictinkerer.network.MessageShadowBeam;
import com.reborn.thaumictinkerer.network.ModNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.nodes.NodeType;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.wands.ItemWandCasting;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wand Focus: Shadowbeam. A near-instant laser that traces through the world
 * reflecting off every surface it meets, hurting everything it passes through
 * without making endermen blink. Hungry nodes pull the beam sideways. The
 * traced segments linger 8 seconds for every viewer. FIRE 5 + ENTROPY 5 vis.
 */
public class ItemFocusShadowbeam extends FocusBase {

    private static final AspectList COST = new AspectList()
            .add(Aspect.FIRE, 5).add(Aspect.ENTROPY, 5);

    private static final int MAX_SEGMENTS = 24;
    private static final double SEGMENT_LENGTH = 48.0D;
    /** Hungry nodes within this range of a segment start bend the next one. */
    private static final double NODE_GRAVITY_RANGE = 8.0D;
    private static final float DAMAGE = 8.0F;

    @Override
    protected AspectList cost() {
        return COST;
    }

    @Override
    public int getFocusColor(ItemStack stack) {
        return 0x201030;
    }

    @Override
    public String getSortingHelper(ItemStack stack) {
        return "SHADOWBEAM";
    }

    @Override
    public ItemStack onFocusRightClick(ItemStack wandStack, World world, EntityPlayer player,
                                       RayTraceResult hit) {
        if (!consume(wandStack, player, COST, true)) {
            return wandStack;
        }
        if (!world.isRemote) {
            List<double[]> segments = new ArrayList<>();
            Set<Entity> struck = new HashSet<>();
            trace(world, player, segments, struck);
            for (Entity e : struck) {
                if (e instanceof EntityLivingBase) {
                    // Direct player damage: endermen take it without teleporting.
                    e.attackEntityFrom(DamageSource.causePlayerDamage(player), DAMAGE);
                }
            }
            ModNetwork.INSTANCE.sendToAll(new MessageShadowBeam(flat(segments)));
        }
        return wandStack;
    }

    // ------------------------------------------------------------------ //

    private static void trace(World world, EntityPlayer player,
                              List<double[]> segments, Set<Entity> struck) {
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d dir = player.getLookVec().normalize();
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            dir = bendTowardsHungryNodes(world, start, dir);
            Vec3d end = start.add(dir.scale(SEGMENT_LENGTH));
            RayTraceResult wall = world.rayTraceBlocks(start, end, false, true, false);
            if (wall != null && wall.typeOfHit == RayTraceResult.Type.BLOCK) {
                end = wall.hitVec;
            }
            segments.add(new double[]{start.x, start.y, start.z, end.x, end.y, end.z});
            strike(world, start, end, player, struck);
            if (wall == null || wall.typeOfHit != RayTraceResult.Type.BLOCK) {
                return;   // the beam escaped into the sky
            }
            // Reflect about the struck face and keep going.
            Vec3d normal = new Vec3d(wall.sideHit.getDirectionVec());
            dir = dir.subtract(normal.scale(2.0D * dir.dotProduct(normal))).normalize();
            start = wall.hitVec.add(normal.scale(0.05D));
        }
    }

    /**
     * Hungry nodes drag the beam: any node within range pulls the direction a
     * quarter of the way toward itself before the segment is traced.
     */
    private static Vec3d bendTowardsHungryNodes(World world, Vec3d start, Vec3d dir) {
        Vec3d pull = null;
        for (TileEntity tile : world.loadedTileEntityList) {
            if (!(tile instanceof INode)
                    || ((INode) tile).getNodeType() != NodeType.HUNGRY) {
                continue;
            }
            Vec3d nodePos = new Vec3d(tile.getPos().getX() + 0.5D,
                    tile.getPos().getY() + 0.5D, tile.getPos().getZ() + 0.5D);
            if (nodePos.distanceTo(start) > NODE_GRAVITY_RANGE) {
                continue;
            }
            Vec3d toward = nodePos.subtract(start).normalize();
            pull = pull == null ? toward : pull.add(toward);
        }
        if (pull == null) {
            return dir;
        }
        return dir.scale(3.0D).add(pull.normalize().scale(1.0D)).normalize();
    }

    private static void strike(World world, Vec3d start, Vec3d end,
                               EntityPlayer caster, Set<Entity> struck) {
        AxisAlignedBB box = new AxisAlignedBB(
                Math.min(start.x, end.x), Math.min(start.y, end.y), Math.min(start.z, end.z),
                Math.max(start.x, end.x), Math.max(start.y, end.y), Math.max(start.z, end.z))
                .grow(1.2D);
        for (Entity e : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            if (e == caster || e.isDead || struck.contains(e)) {
                continue;
            }
            // Only entities the segment actually passes close to.
            if (distanceSqToSegment(e.posX, e.posY + e.height * 0.5D, e.posZ,
                    start, end) > 1.44D) {
                continue;
            }
            struck.add(e);
        }
    }

    private static double distanceSqToSegment(double px, double py, double pz,
                                              Vec3d a, Vec3d b) {
        Vec3d ab = b.subtract(a);
        double lenSq = ab.lengthSquared();
        if (lenSq < 1.0e-6D) {
            return a.squareDistanceTo(px, py, pz);
        }
        double t = ((px - a.x) * ab.x + (py - a.y) * ab.y + (pz - a.z) * ab.z) / lenSq;
        t = Math.max(0.0D, Math.min(1.0D, t));
        Vec3d closest = a.add(ab.scale(t));
        return closest.squareDistanceTo(px, py, pz);
    }

    private static double[] flat(List<double[]> segments) {
        double[] out = new double[segments.size() * 6];
        int i = 0;
        for (double[] seg : segments) {
            System.arraycopy(seg, 0, out, i, 6);
            i += 6;
        }
        return out;
    }
}
