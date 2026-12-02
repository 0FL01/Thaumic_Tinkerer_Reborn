package com.reborn.thaumictinkerer.registry;

import com.reborn.thaumictinkerer.ThaumicTinkererReborn;
import com.reborn.thaumictinkerer.items.ItemResource;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import thaumcraft.api.wands.StaffRod;
import thaumcraft.api.wands.WandCap;
import thaumcraft.api.wands.WandRod;

/**
 * Ichorium cap and ichorcloth-strapped silverwood rod, plus the staff core
 * for the Celestial series (wand / staff / sceptre).
 *
 * <p>Must run in {@code init}, not {@code preInit}: Forge 1.12.2 dispatches
 * {@code FMLPreInitializationEvent} before the {@code RegistryEvent}s, so the
 * component ItemStacks do not exist yet during preInit.</p>
 */
public final class ModWands {

    public static WandCap CAP_ICHOR;
    public static WandRod ROD_ICHORCLOTH;
    public static WandRod ROD_ICHORCLOTH_STAFF;

    private ModWands() {
    }

    public static void init() {
        if (ModItems.resource == null) {
            ThaumicTinkererReborn.LOG.error("[TTR] wand parts skipped: items not registered yet");
            return;
        }

        WandCap existingCap = WandCap.caps.get("ichor");
        if (existingCap != null) {
            CAP_ICHOR = existingCap;
        } else {
            ItemStack capStack = ItemResource.stack(ItemResource.ICHOR_CAP, 1);
            CAP_ICHOR = new WandCap("ichor", 0.8F, capStack, 12);
            CAP_ICHOR.setTexture(new ResourceLocation(ThaumicTinkererReborn.MODID,
                    "textures/models/wand_cap_ichor.png"));
        }

        WandRod existingRod = WandRod.rods.get("ichorcloth");
        if (existingRod != null) {
            ROD_ICHORCLOTH = existingRod;
        } else {
            ItemStack rodStack = ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1);
            ROD_ICHORCLOTH = new WandRod("ichorcloth", 1000, rodStack, 12,
                    new ResourceLocation(ThaumicTinkererReborn.MODID,
                            "textures/models/wand_rod_ichorcloth.png"));
            ROD_ICHORCLOTH.setGlowing(true);
        }

        // Staff core: a StaffRod makes ItemWandCasting treat the wand as a staff
        // (double rod capacity). StaffRod's constructor appends the "_staff"
        // suffix to the tag itself, so pass the bare base tag here -- passing
        // "ichorcloth_staff" registered "ichorcloth_staff_staff" and every
        // lookup for the rod tag in the wand NBT returned null (JEI render NPE).
        WandRod existingStaff = WandRod.rods.get("ichorcloth_staff");
        if (existingStaff != null) {
            ROD_ICHORCLOTH_STAFF = existingStaff;
        } else {
            ItemStack staffStack = ItemResource.stack(ItemResource.ICHORCLOTH_ROD, 1);
            ROD_ICHORCLOTH_STAFF = new StaffRod("ichorcloth", 2000, staffStack, 12,
                    new ResourceLocation(ThaumicTinkererReborn.MODID,
                            "textures/models/wand_rod_ichorcloth.png"));
            ROD_ICHORCLOTH_STAFF.setGlowing(true);
        }
    }
}
