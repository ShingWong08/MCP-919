package net.minecraft.world;

import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderDebug;
import net.minecraft.world.gen.ChunkProviderFlat;
import net.minecraft.world.gen.ChunkProviderGenerate;
import net.minecraft.world.gen.FlatGeneratorInfo;

public abstract class WorldProvider
{
    public static final float[] moonPhaseFactors = new float[] {1.0F, 0.75F, 0.5F, 0.25F, 0.0F, 0.25F, 0.5F, 0.75F};
    protected World worldObj;
    private WorldType terrainType;
    private String generatorSettings;
    protected WorldChunkManager worldChunkMgr;
    protected boolean isHellWorld;
    protected boolean hasNoSky;
    protected final float[] lightBrightnessTable = new float[16];
    protected int dimensionId;
    private final float[] colorsSunriseSunset = new float[4];

    public final void registerWorld(World worldIn)
    {
        this.worldObj = worldIn;
        this.terrainType = worldIn.getWorldInfo().getTerrainType();
        this.generatorSettings = worldIn.getWorldInfo().getGeneratorOptions();
        this.registerWorldChunkManager();
        this.generateLightBrightnessTable();
    }

    protected void generateLightBrightnessTable()
    {
        float minBrightness = 0.0F;

        for (int index = 0; index <= 15; index++)
        {
            float darknessFraction = 1.0F - index / 15.0F;
            this.lightBrightnessTable[index] = (1.0F - darknessFraction) / (darknessFraction * 3.0F + 1.0F) * (1.0F - minBrightness) + minBrightness;
        }
    }

    protected void registerWorldChunkManager()
    {
        WorldType terrainType = this.worldObj.getWorldInfo().getTerrainType();

        if (terrainType == WorldType.FLAT)
        {
            FlatGeneratorInfo flatGeneratorInfo = FlatGeneratorInfo.createFlatGeneratorFromString(this.worldObj.getWorldInfo().getGeneratorOptions());
            this.worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.getBiomeFromBiomeList(flatGeneratorInfo.getBiome(), BiomeGenBase.DEFAULT), 0.5F);
        }
        else if (terrainType == WorldType.DEBUG_WORLD)
        {
            this.worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.plains, 0.0F);
        }
        else
        {
            this.worldChunkMgr = new WorldChunkManager(this.worldObj);
        }
    }

    public IChunkProvider createChunkGenerator()
    {
        if (this.terrainType == WorldType.FLAT)
        {
            return new ChunkProviderFlat(
                       this.worldObj, this.worldObj.getSeed(), this.worldObj.getWorldInfo().isMapFeaturesEnabled(), this.generatorSettings
                   );
        }
        else if (this.terrainType == WorldType.DEBUG_WORLD)
        {
            return new ChunkProviderDebug(this.worldObj);
        }
        else
        {
            return this.terrainType == WorldType.CUSTOMIZED
                   ? new ChunkProviderGenerate(
                       this.worldObj, this.worldObj.getSeed(), this.worldObj.getWorldInfo().isMapFeaturesEnabled(), this.generatorSettings
                   )
                   : new ChunkProviderGenerate(
                       this.worldObj, this.worldObj.getSeed(), this.worldObj.getWorldInfo().isMapFeaturesEnabled(), this.generatorSettings
                   );
        }
    }

    public boolean canCoordinateBeSpawn(int x, int z)
    {
        return this.worldObj.getGroundAboveSeaLevel(new BlockPos(x, 0, z)) == Blocks.grass;
    }

    public float calculateCelestialAngle(long worldTime, float partialTicks)
    {
        int timeOfDay = (int)(worldTime % 24000L);
        float celestialAngle = (timeOfDay + partialTicks) / 24000.0F - 0.25F;

        if (celestialAngle < 0.0F)
        {
            celestialAngle++;
        }

        if (celestialAngle > 1.0F)
        {
            celestialAngle--;
        }

        float linearAngle = celestialAngle;
        celestialAngle = 1.0F - (float)((Math.cos(celestialAngle * Math.PI) + 1.0) / 2.0);
        return linearAngle + (celestialAngle - linearAngle) / 3.0F;
    }

    public int getMoonPhase(long worldTime)
    {
        return (int)(worldTime / 24000L % 8L + 8L) % 8;
    }

    public boolean isSurfaceWorld()
    {
        return true;
    }

    public float[] calcSunriseSunsetColors(float celestialAngle, float partialTicks)
    {
        float horizonRange = 0.4F;
        float sunHeight = MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) - 0.0F;
        float horizonCenter = -0.0F;

        if (sunHeight >= horizonCenter - horizonRange && sunHeight <= horizonCenter + horizonRange)
        {
            float sunsetProgress = (sunHeight - horizonCenter) / horizonRange * 0.5F + 0.5F;
            float colorAlpha = 1.0F - (1.0F - MathHelper.sin(sunsetProgress * (float) Math.PI)) * 0.99F;
            colorAlpha *= colorAlpha;
            this.colorsSunriseSunset[0] = sunsetProgress * 0.3F + 0.7F;
            this.colorsSunriseSunset[1] = sunsetProgress * sunsetProgress * 0.7F + 0.2F;
            this.colorsSunriseSunset[2] = sunsetProgress * sunsetProgress * 0.0F + 0.2F;
            this.colorsSunriseSunset[3] = colorAlpha;
            return this.colorsSunriseSunset;
        }
        else
        {
            return null;
        }
    }

    public Vec3 getFogColor(float celestialAngle, float partialTicks)
    {
        float brightness = MathHelper.cos(celestialAngle * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        brightness = MathHelper.clamp_float(brightness, 0.0F, 1.0F);
        float x = 0.7529412F;
        float y = 0.84705883F;
        float z = 1.0F;
        x *= brightness * 0.94F + 0.06F;
        y *= brightness * 0.94F + 0.06F;
        z *= brightness * 0.91F + 0.09F;
        return new Vec3(x, y, z);
    }

    public boolean canRespawnHere()
    {
        return true;
    }

    public static WorldProvider getProviderForDimension(int dimension)
    {
        if (dimension == -1)
        {
            return new WorldProviderHell();
        }
        else if (dimension == 0)
        {
            return new WorldProviderSurface();
        }
        else
        {
            return dimension == 1 ? new WorldProviderEnd() : null;
        }
    }

    public float getCloudHeight()
    {
        return 128.0F;
    }

    public boolean isSkyColored()
    {
        return true;
    }

    public BlockPos getSpawnCoordinate()
    {
        return null;
    }

    public int getAverageGroundLevel()
    {
        return this.terrainType == WorldType.FLAT ? 4 : this.worldObj.getSeaLevel() + 1;
    }

    public double getVoidFogYFactor()
    {
        return this.terrainType == WorldType.FLAT ? 1.0 : 0.03125;
    }

    public boolean doesXZShowFog(int x, int z)
    {
        return false;
    }

    public abstract String getDimensionName();

    public abstract String getInternalNameSuffix();

    public WorldChunkManager getWorldChunkManager()
    {
        return this.worldChunkMgr;
    }

    public boolean doesWaterVaporize()
    {
        return this.isHellWorld;
    }

    public boolean getHasNoSky()
    {
        return this.hasNoSky;
    }

    public float[] getLightBrightnessTable()
    {
        return this.lightBrightnessTable;
    }

    public int getDimensionId()
    {
        return this.dimensionId;
    }

    public WorldBorder getWorldBorder()
    {
        return new WorldBorder();
    }
}
