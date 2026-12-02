package com.reborn.thaumictinkerer.soul;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCaveSpider;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.entities.monster.EntityBrainyZombie;
import thaumcraft.common.entities.monster.EntityFireBat;
import thaumcraft.common.entities.monster.EntityWisp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The 1.7.10 {@code EnumMobAspect} table: which three soul aspects a creature is
 * made of, and which creature three aspects summon.
 *
 * <p>Used both by the Cursed Spirit's Blade (what a kill drops) and by the Tablet of
 * Necromancy (what a matching triple spawns), so the two can never drift apart.</p>
 */
public final class MobSoulTable {

    public static final class Recipe {
        public final Class<? extends Entity> type;
        public final Aspect[] aspects;

        Recipe(Class<? extends Entity> type, Aspect a, Aspect b, Aspect c) {
            this.type = type;
            this.aspects = new Aspect[]{a, b, c};
        }

        public boolean matches(Aspect a, Aspect b, Aspect c) {
            int[] used = new int[3];
            return covers(new Aspect[]{a, b, c}, used);
        }

        private boolean covers(Aspect[] given, int[] used) {
            for (Aspect want : aspects) {
                boolean found = false;
                for (int i = 0; i < given.length; i++) {
                    if (used[i] == 1 || given[i] != want) {
                        continue;
                    }
                    used[i] = 1;
                    found = true;
                    break;
                }
                if (!found) {
                    return false;
                }
            }
            return true;
        }

        public String id() {
            return EntityList.getKey(type) == null ? type.getSimpleName()
                    : EntityList.getKey(type).toString();
        }
    }

    private static final List<Recipe> RECIPES = new ArrayList<>();
    private static final Map<Class<?>, Recipe> BY_CLASS = new HashMap<>();
    private static final Set<Aspect> ASPECTS = new HashSet<>();

    static {
        add(EntitySnowman.class, Aspect.WATER, Aspect.WATER, Aspect.MAN);
        add(EntityBat.class, Aspect.AIR, Aspect.AIR, Aspect.FLIGHT);
        add(EntityBlaze.class, Aspect.FIRE, Aspect.FIRE, Aspect.FIRE);
        add(EntityBrainyZombie.class, Aspect.MAGIC, Aspect.UNDEAD, Aspect.FLESH);
        add(EntityFireBat.class, Aspect.FLIGHT, Aspect.FIRE, Aspect.MAGIC);
        add(EntityCaveSpider.class, Aspect.BEAST, Aspect.POISON, Aspect.POISON);
        add(EntityChicken.class, Aspect.CROP, Aspect.FLIGHT, Aspect.BEAST);
        add(EntityCow.class, Aspect.BEAST, Aspect.EARTH, Aspect.BEAST);
        add(EntityCreeper.class, Aspect.MAGIC, Aspect.BEAST, Aspect.ELDRITCH);
        add(EntityEnderman.class, Aspect.ELDRITCH, Aspect.ELDRITCH, Aspect.MAN);
        add(EntityGhast.class, Aspect.FIRE, Aspect.FLIGHT, Aspect.FLIGHT);
        add(EntityHorse.class, Aspect.BEAST, Aspect.BEAST, Aspect.TRAVEL);
        add(EntityIronGolem.class, Aspect.METAL, Aspect.METAL, Aspect.MAN);
        add(EntityMagmaCube.class, Aspect.FIRE, Aspect.SLIME, Aspect.SLIME);
        add(EntityMooshroom.class, Aspect.BEAST, Aspect.EARTH, Aspect.CROP);
        add(EntityOcelot.class, Aspect.BEAST, Aspect.EARTH, Aspect.ELDRITCH);
        add(EntityPig.class, Aspect.BEAST, Aspect.EARTH, Aspect.TRAVEL);
        add(EntityPigZombie.class, Aspect.UNDEAD, Aspect.FLESH, Aspect.FIRE);
        add(EntitySheep.class, Aspect.EARTH, Aspect.EARTH, Aspect.BEAST);
        add(EntitySilverfish.class, Aspect.METAL, Aspect.METAL, Aspect.EARTH);
        add(EntitySkeleton.class, Aspect.UNDEAD, Aspect.MAN, Aspect.UNDEAD);
        add(EntitySlime.class, Aspect.SLIME, Aspect.SLIME, Aspect.BEAST);
        add(EntitySpider.class, Aspect.BEAST, Aspect.UNDEAD, Aspect.UNDEAD);
        add(EntitySquid.class, Aspect.WATER, Aspect.WATER, Aspect.WATER);
        add(EntityVillager.class, Aspect.MAN, Aspect.MAN, Aspect.MAN);
        add(EntityWisp.class, Aspect.AIR, Aspect.MAGIC, Aspect.MAGIC);
        add(EntityWitch.class, Aspect.MAGIC, Aspect.UNDEAD, Aspect.ELDRITCH);
        add(EntityWolf.class, Aspect.BEAST, Aspect.BEAST, Aspect.BEAST);
        add(EntityZombie.class, Aspect.FLESH, Aspect.FLESH, Aspect.UNDEAD);
    }

    private MobSoulTable() {
    }

    private static void add(Class<? extends Entity> type, Aspect a, Aspect b, Aspect c) {
        Recipe recipe = new Recipe(type, a, b, c);
        RECIPES.add(recipe);
        BY_CLASS.put(type, recipe);
        ASPECTS.add(a);
        ASPECTS.add(b);
        ASPECTS.add(c);
    }

    /** The three aspects a kill drops, or an empty list for creatures outside the table. */
    public static List<Aspect> aspectsFor(Entity entity) {
        Recipe recipe = BY_CLASS.get(entity.getClass());
        if (recipe == null) {
            return new ArrayList<>();
        }
        List<Aspect> aspects = new ArrayList<>();
        for (Aspect aspect : recipe.aspects) {
            aspects.add(aspect);
        }
        return aspects;
    }

    /** Recipe matching a triple of aspects, or null. */
    public static Recipe find(Aspect a, Aspect b, Aspect c) {
        for (Recipe recipe : RECIPES) {
            if (recipe.matches(a, b, c)) {
                return recipe;
            }
        }
        return null;
    }

    public static Entity create(Class<? extends Entity> type, World world) {
        return EntityList.newEntity(type, world);
    }

    public static Collection<Aspect> allAspects() {
        return ASPECTS;
    }
}
