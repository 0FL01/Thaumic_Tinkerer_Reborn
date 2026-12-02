package com.reborn.thaumictinkerer.proxy;

import com.reborn.thaumictinkerer.container.ContainerIchorPouch;
import com.reborn.thaumictinkerer.container.ContainerOsmoticEnchanter;
import com.reborn.thaumictinkerer.tiles.TileDevice;
import com.reborn.thaumictinkerer.tiles.TileEnchanter;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/** Server/common half of the proxy pair; the client subclass adds key bindings. */
public class CommonProxy implements IGuiHandler {

    public void preInit(FMLPreInitializationEvent event) {
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    /** 0 = bottomless pouch; the x coordinate carries the hand ordinal. */
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == 0) {
            return new ContainerIchorPouch(player, EnumHand.values()[Math.max(0, Math.min(1, x))]);
        }
        TileEntity tile = world.getTileEntity(new BlockPos(x, y, z));
        if (id == 3 && tile instanceof TileEnchanter) {
            return new ContainerOsmoticEnchanter(player, (TileEnchanter) tile);
        }
        if (id == 4 && tile instanceof com.reborn.thaumictinkerer.tiles.TileTablet) {
            return new com.reborn.thaumictinkerer.container.ContainerTablet(player,
                    (com.reborn.thaumictinkerer.tiles.TileTablet) tile);
        }
        if (id == 5 && tile instanceof TileDevice) {
            return new com.reborn.thaumictinkerer.container.ContainerMagnet(player,
                    (TileDevice) tile);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }
}
