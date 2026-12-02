package com.reborn.thaumictinkerer.dim;

import com.reborn.thaumictinkerer.Config;
import net.minecraft.block.Block;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Faithful 1.7.10 port of the bedrock dimension generator.
 *
 * <p>Every chunk is 256 layers of solid bedrock (beach biome, sky present).
 * Population runs the original OreClusterGenerator algorithm verbatim:
 * {@code density} passes per chunk, each pass picking ONE ore from the
 * EnumOreFrequency weight table, then 200 WorldGenMinable veins of that same
 * ore stacked at random heights along a single column -- which is why veins
 * read as a 5x5 footprint running vertically down to Y ~4.</p>
 *
 * <p>The "other mods' ores hide inside vanilla veins, never as their own
 * veins, no GregTech" quirk of modded 1.7.10 is reproduced explicitly: a
 * vanilla-ore vein has a small chance to be contaminated by 1-2 blocks of a
 * random foreign ore; GregTech and TT's own ores never take part.</p>
 */
public class ChunkGeneratorBedrock implements IChunkGenerator {

    /** EnumOreFrequency verbatim: dictionary name and relative frequency. */
    private static final String[][] ORES = {
            {"oreAluminum", "617"}, {"oreAmber", "161"}, {"oreApatite", "269"},
            {"oreBlueTopaz", "238"}, {"oreCertusQuartz", "234"}, {"oreChimerite", "270"},
            {"oreCinnabar", "172"}, {"oreCoal", "2648"}, {"oreCopper", "603"},
            {"oreDiamond", "67"}, {"oreEmerald", "48"}, {"oreFzDarkIron", "61"},
            {"oreGold", "164"}, {"oreInfusedAir", "94"}, {"oreInfusedEarth", "35"},
            {"oreInfusedEntropy", "53"}, {"oreInfusedFire", "42"}, {"oreInfusedOrder", "31"},
            {"oreInfusedWater", "27"}, {"oreIron", "1503"}, {"oreLapis", "57"},
            {"oreLead", "335"}, {"oreNickel", "72"}, {"orePeridot", "79"},
            {"oreRedstone", "364"}, {"oreRuby", "57"}, {"oreSaltpeter", "768"},
            {"oreSapphire", "70"}, {"oreSilver", "416"}, {"oreSulfur", "105"},
            {"oreTin", "507"}, {"oreUranium", "112"}, {"oreVinteum", "392"},
    };

    private static final List<String> BLACKLIST = Collections.singletonList("oreFirestone");

    /** The plain vanilla ores whose veins may hide a pinch of foreign ore. */
    private static final List<String> VANILLA_VEINS = Arrays.asList(
            "oreCoal", "oreIron", "oreGold", "oreRedstone", "oreLapis",
            "oreDiamond", "oreEmerald");

    /** Namespaces whose ores never take part in vein contamination. */
    private static final List<String> CONTAMINATION_EXCLUDED = Arrays.asList(
            "minecraft", "thaumcraft", "thaumictinkererreborn", "gregtech", "forestry");

    /** 1-in-N vanilla veins hide a pinch of foreign ore. */
    private static final int CONTAMINATION_CHANCE = 14;

    private final World world;
    private final Random rand;

    public ChunkGeneratorBedrock(World world, long seed) {
        this.world = world;
        this.rand = new Random(seed);
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        ChunkPrimer primer = new ChunkPrimer();
        IBlockState bedrock = Blocks.BEDROCK.getDefaultState();
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    primer.setBlockState(x, y, z, bedrock);
                }
            }
        }

        Chunk chunk = new Chunk(world, primer, chunkX, chunkZ);
        byte[] biomes = chunk.getBiomeArray();
        byte beach = (byte) Biome.getIdForBiome(Biomes.BEACH);
        Arrays.fill(biomes, beach);
        chunk.generateSkylightMap();
        return chunk;
    }

    @Override
    public void populate(int chunkX, int chunkZ) {
        int density = Math.max(0, Config.bedrockOreDensity);
        if (density == 0) {
            return;
        }
        // Same chunk-seed scramble as the 1.7.10 populate().
        this.rand.setSeed(world.getSeed());
        long a = this.rand.nextLong() / 2L * 2L + 1L;
        long b = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed((long) chunkX * a + (long) chunkZ * b ^ world.getSeed());

        for (int pass = 0; pass < density; pass++) {
            // One ore per pass, one (x, z) column per pass, 200 veins stacked
            // at random heights -- exactly the original OreClusterGenerator.
            IBlockState ore = randomOre();
            int x = chunkX * 16 + this.rand.nextInt(16);
            int z = chunkZ * 16 + this.rand.nextInt(16);
            boolean vanilla = isVanillaVein(ore);
            for (int vein = 0; vein < 200; vein++) {
                int y = this.rand.nextInt(245) + 6;
                new WorldGenMinable(ore, this.rand.nextInt(20), BlockMatcher.forBlock(Blocks.BEDROCK))
                        .generate(world, this.rand, new BlockPos(x, y, z));
                // Modded 1.7.10 quirk: foreign ores hide inside vanilla veins.
                if (vanilla && this.rand.nextInt(CONTAMINATION_CHANCE) == 0) {
                    IBlockState foreign = randomForeignOre();
                    if (foreign != null) {
                        new WorldGenMinable(foreign, 1 + this.rand.nextInt(2),
                                BlockMatcher.forBlock(Blocks.BEDROCK)).generate(world, this.rand,
                                new BlockPos(x + this.rand.nextInt(5) - 2,
                                        y + this.rand.nextInt(3) - 1,
                                        z + this.rand.nextInt(5) - 2));
                    }
                }
            }
        }
    }

    private static boolean isVanillaVein(IBlockState ore) {
        Block block = ore.getBlock();
        if (block.getRegistryName() == null
                || !"minecraft".equals(block.getRegistryName().getNamespace())) {
            return false;
        }
        for (String dict : VANILLA_VEINS) {
            List<ItemStack> stacks = OreDictionary.getOres(dict);
            if (!stacks.isEmpty() && stacks.get(0).getItem() instanceof ItemBlock
                    && ((ItemBlock) stacks.get(0).getItem()).getBlock() == block) {
                return true;
            }
        }
        return false;
    }

    /** A foreign (modded, non-GT) ore block, or null when none is loaded. */
    private static IBlockState randomForeignOre() {
        List<IBlockState> foreign = new ArrayList<>();
        for (String dict : OreDictionary.getOreNames()) {
            if (!dict.startsWith("ore") || dict.length() < 4
                    || BLACKLIST.contains(dict) || VANILLA_VEINS.contains(dict)) {
                continue;
            }
            List<ItemStack> stacks = OreDictionary.getOres(dict);
            if (stacks.isEmpty() || !(stacks.get(0).getItem() instanceof ItemBlock)) {
                continue;
            }
            Block block = ((ItemBlock) stacks.get(0).getItem()).getBlock();
            if (block.getRegistryName() == null
                    || CONTAMINATION_EXCLUDED.contains(block.getRegistryName().getNamespace())) {
                continue;
            }
            foreign.add(block.getStateFromMeta(stacks.get(0).getMetadata()));
        }
        if (foreign.isEmpty()) {
            return null;
        }
        return foreign.get(new Random().nextInt(foreign.size()));
    }

    /** Weighted pick over the valid EnumOreFrequency entries (original logic). */
    private static IBlockState randomOre() {
        List<IBlockState> valid = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (String[] entry : ORES) {
            if (BLACKLIST.contains(entry[0])) {
                continue;
            }
            List<ItemStack> stacks = OreDictionary.getOres(entry[0]);
            if (stacks.isEmpty() || !(stacks.get(0).getItem() instanceof ItemBlock)) {
                continue;
            }
            Block block = ((ItemBlock) stacks.get(0).getItem()).getBlock();
            valid.add(block.getStateFromMeta(stacks.get(0).getMetadata()));
            weights.add(Integer.parseInt(entry[1]));
            total += Integer.parseInt(entry[1]);
        }
        if (valid.isEmpty() || total <= 0) {
            return Blocks.IRON_ORE.getDefaultState();
        }
        int pick = new Random().nextInt(total);
        for (int i = 0; i < valid.size(); i++) {
            pick -= weights.get(i);
            if (pick < 0) {
                return valid.get(i);
            }
        }
        return Blocks.IRON_ORE.getDefaultState();
    }

    @Override
    public boolean generateStructures(Chunk chunk, int x, int z) {
        return false;
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
        Biome biome = world.getBiome(pos);
        return biome == null ? Collections.emptyList() : biome.getSpawnableList(creatureType);
    }

    @Override
    public BlockPos getNearestStructurePos(World worldIn, String structureName, BlockPos position,
                                          boolean findUnexplored) {
        return null;
    }

    @Override
    public boolean isInsideStructure(World worldIn, String structureName, BlockPos pos) {
        return false;
    }

    @Override
    public void recreateStructures(Chunk chunk, int x, int z) {
        // No structures in the bedrock world.
    }
}
