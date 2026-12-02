package com.reborn.thaumictinkerer.dim;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeProviderSingle;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A world that is nothing but bedrock, all the way from y=0 to y=255. */
public class WorldProviderBedrock extends WorldProvider {

    @Override
    public DimensionType getDimensionType() {
        return ModDimensions.BEDROCK;
    }

    @Override
    public String getSaveFolder() {
        return "DIM_BEDROCK";
    }

    @Override
    protected void init() {
        this.biomeProvider = new BiomeProviderSingle(net.minecraft.init.Biomes.BEACH);
        // 1.7.10 original: hasNoSky = false -- the bedrock world has a sky.
        this.hasSkyLight = true;
    }

    /**
     * Original generateLightBrightnessTable with f = 12: every light level
     * reads as near-full brightness, so no torches are ever needed here.
     */
    @Override
    protected void generateLightBrightnessTable() {
        float f = 12.0F;
        for (int i = 0; i <= 15; i++) {
            float f1 = 12.0F - i / 15.0F;
            this.lightBrightnessTable[i] =
                    (1.0F - f1) / (f1 * 3.0F + 1.0F) * (1.0F - f) + f;
        }
    }

    @Override
    public IChunkGenerator createChunkGenerator() {
        return new ChunkGeneratorBedrock(this.world, this.world.getSeed());
    }

    @Override
    public int getAverageGroundLevel() {
        return 1;
    }

    @Override
    public boolean isSurfaceWorld() {
        return false;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return false;
    }

    @Override
    public BlockPos getSpawnCoordinate() {
        return new BlockPos(50, 252, 0);
    }

    @Override
    public float calculateCelestialAngle(long worldTime, float partialTicks) {
        return 0.5F;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public float[] calcSunriseSunsetColors(float celestialAngle, float partialTicks) {
        return null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        int color = 0xA08080;
        float brightness = MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        brightness = MathHelper.clamp(brightness, 0.0F, 1.0F);
        float red = (float) (color >> 16 & 0xFF) / 255.0F;
        float green = (float) (color >> 8 & 0xFF) / 255.0F;
        float blue = (float) (color & 0xFF) / 255.0F;
        red *= 0.15F;
        green *= 0.15F;
        blue *= 0.15F;
        return new Vec3d(red, green, blue);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean doesXZShowFog(int x, int z) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean isSkyColored() {
        return false;
    }

    @Override
    public float getCloudHeight() {
        return 0.0F;
    }

    @Override
    public float getStarBrightness(float celestialAngle) {
        // Original: stars always fully bright.
        return 10.0F;
    }

    @Override
    public boolean canDoLightning(net.minecraft.world.chunk.Chunk chunk) {
        return false;
    }

    @Override
    public boolean canDoRainSnowIce(net.minecraft.world.chunk.Chunk chunk) {
        return false;
    }
}
