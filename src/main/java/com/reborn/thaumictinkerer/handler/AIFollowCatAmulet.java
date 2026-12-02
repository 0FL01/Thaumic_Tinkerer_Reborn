package com.reborn.thaumictinkerer.handler;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Makes wild ocelots walk to whoever wears the Cat Amulet.
 *
 * <p>Ocelots normally run from players ({@code EntityAIAvoidEntity} sits at task
 * priority 3 and holds the movement mutex). This task is installed at priority 2
 * with the same mutex, so while a wearer is nearby it occupies the movement slot
 * first and the flee task never gets to start; the cat paths towards the wearer
 * instead. As soon as no wearer is within range the task stops by itself and the
 * vanilla AI takes over again, so nothing has to be uninstalled.</p>
 */
public class AIFollowCatAmulet extends EntityAIBase {

    /** Matches ItemBaubleReborn.CAT_RANGE. */
    private static final double RANGE = 16.0D;
    private static final double CLOSE_ENOUGH_SQ = 9.0D;
    private static final double SPEED = 1.1D;
    private static final int REPATH_INTERVAL = 10;

    private final EntityOcelot ocelot;
    private EntityPlayer wearer;

    public AIFollowCatAmulet(EntityOcelot ocelot) {
        this.ocelot = ocelot;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        wearer = findWearer();
        return wearer != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        wearer = findWearer();
        return wearer != null;
    }

    @Override
    public void startExecuting() {
        ocelot.getNavigator().clearPath();
    }

    @Override
    public void resetTask() {
        wearer = null;
        ocelot.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        if (wearer == null) {
            return;
        }
        ocelot.getLookHelper().setLookPositionWithEntity(wearer, 30.0F, 30.0F);
        if (ocelot.ticksExisted % REPATH_INTERVAL != 0) {
            return;
        }
        if (ocelot.getDistanceSq(wearer) > CLOSE_ENOUGH_SQ) {
            ocelot.getNavigator().tryMoveToEntityLiving(wearer, SPEED);
        } else {
            // Close enough: stand still next to the wearer instead of crowding into them.
            ocelot.getNavigator().clearPath();
        }
    }

    private EntityPlayer findWearer() {
        if (ocelot.isDead || ocelot.isTamed() || ocelot.isSitting()) {
            return null;
        }
        EntityPlayer best = null;
        double bestDistance = RANGE * RANGE;
        for (EntityPlayer player : ocelot.world.playerEntities) {
            if (!BaubleEventHandler.wearsCatAmulet(player)) {
                continue;
            }
            double distance = ocelot.getDistanceSq(player);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = player;
            }
        }
        return best;
    }
}
