package com.reborn.thaumictinkerer.potions;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * The four elemental imbuements. They carry no vanilla stat change of their own; the actual
 * behaviour lives in {@link com.reborn.thaumictinkerer.handler.PotionHandler}.
 */
@Mod.EventBusSubscriber(modid = ThaumicTinkererReborn.MODID)
public final class ModPotions {

    public static final int AER = 0;
    public static final int IGNIS = 1;
    public static final int TERRA = 2;
    public static final int AQUA = 3;

    public static Potion aer;
    public static Potion ignis;
    public static Potion terra;
    public static Potion aqua;

    private ModPotions() {
    }

    @SubscribeEvent
    public static void onRegisterPotions(RegistryEvent.Register<Potion> event) {
        IForgeRegistry<Potion> reg = event.getRegistry();
        aer = reg(reg, new PotionImbued("aer", 0x7EC0EE), "aer");
        ignis = reg(reg, new PotionImbued("ignis", 0xFF6A00), "ignis");
        terra = reg(reg, new PotionImbued("terra", 0x6B8E23), "terra");
        aqua = reg(reg, new PotionImbued("aqua", 0x3CB4E6), "aqua");
    }

    private static Potion reg(IForgeRegistry<Potion> reg, Potion potion, String name) {
        potion.setRegistryName(new ResourceLocation(ThaumicTinkererReborn.MODID, name));
        reg.register(potion);
        return potion;
    }

    /** Maps the infused-potion item metadata to its potion. */
    public static Potion byMeta(int meta) {
        switch (meta & 3) {
            case IGNIS:
                return ignis;
            case TERRA:
                return terra;
            case AQUA:
                return aqua;
            default:
                return aer;
        }
    }

    public static PotionEffect effect(int meta, int duration, int amplifier) {
        Potion potion = byMeta(meta);
        return potion == null ? null : new PotionEffect(potion, duration, amplifier, false, true);
    }

    /** True when the entity currently has the imbuement of that aspect. */
    public static boolean has(net.minecraft.entity.EntityLivingBase entity, int meta) {
        Potion potion = byMeta(meta);
        return potion != null && entity.isPotionActive(potion);
    }
}
