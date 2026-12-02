package com.reborn.thaumictinkerer.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** Single channel for the handful of packets this mod needs. */
public final class ModNetwork {

    /** Channel names are capped at 20 characters, hence the short id. */
    public static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel("ttreborn");

    private ModNetwork() {
    }

    public static void init() {
        INSTANCE.registerMessage(MessageArmorToggle.Handler.class, MessageArmorToggle.class,
                0, Side.SERVER);
        INSTANCE.registerMessage(MessageSoulHearts.Handler.class, MessageSoulHearts.class,
                1, Side.CLIENT);
        INSTANCE.registerMessage(MessageToolMode.Handler.class, MessageToolMode.class,
                2, Side.SERVER);
        INSTANCE.registerMessage(MessageEnchanterAction.Handler.class, MessageEnchanterAction.class,
                5, Side.SERVER);
        INSTANCE.registerMessage(MessageEnchanterState.Handler.class, MessageEnchanterState.class,
                6, Side.CLIENT);
        INSTANCE.registerMessage(MessageTabletConfig.Handler.class, MessageTabletConfig.class,
                7, Side.SERVER);
        INSTANCE.registerMessage(MessageMagnetConfig.Handler.class, MessageMagnetConfig.class,
                8, Side.SERVER);
        INSTANCE.registerMessage(MessageShadowBeam.Handler.class, MessageShadowBeam.class,
                9, Side.CLIENT);
        INSTANCE.registerMessage(MessageRecallOps.Handler.class, MessageRecallOps.class,
                10, Side.SERVER);
        INSTANCE.registerMessage(MessageTalismanAction.Handler.class, MessageTalismanAction.class,
                11, Side.SERVER);
    }
}
