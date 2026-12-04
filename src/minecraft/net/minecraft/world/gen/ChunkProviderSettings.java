package net.minecraft.world.gen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.util.JsonUtils;
import net.minecraft.world.biome.BiomeGenBase;

public class ChunkProviderSettings
{
    public final float coordinateScale;
    public final float heightScale;
    public final float upperLimitScale;
    public final float lowerLimitScale;
    public final float depthNoiseScaleX;
    public final float depthNoiseScaleZ;
    public final float depthNoiseScaleExponent;
    public final float mainNoiseScaleX;
    public final float mainNoiseScaleY;
    public final float mainNoiseScaleZ;
    public final float baseSize;
    public final float stretchY;
    public final float biomeDepthWeight;
    public final float biomeDepthOffSet;
    public final float biomeScaleWeight;
    public final float biomeScaleOffset;
    public final int seaLevel;
    public final boolean useCaves;
    public final boolean useDungeons;
    public final int dungeonChance;
    public final boolean useStrongholds;
    public final boolean useVillages;
    public final boolean useMineShafts;
    public final boolean useTemples;
    public final boolean useMonuments;
    public final boolean useRavines;
    public final boolean useWaterLakes;
    public final int waterLakeChance;
    public final boolean useLavaLakes;
    public final int lavaLakeChance;
    public final boolean useLavaOceans;
    public final int fixedBiome;
    public final int biomeSize;
    public final int riverSize;
    public final int dirtSize;
    public final int dirtCount;
    public final int dirtMinHeight;
    public final int dirtMaxHeight;
    public final int gravelSize;
    public final int gravelCount;
    public final int gravelMinHeight;
    public final int gravelMaxHeight;
    public final int graniteSize;
    public final int graniteCount;
    public final int graniteMinHeight;
    public final int graniteMaxHeight;
    public final int dioriteSize;
    public final int dioriteCount;
    public final int dioriteMinHeight;
    public final int dioriteMaxHeight;
    public final int andesiteSize;
    public final int andesiteCount;
    public final int andesiteMinHeight;
    public final int andesiteMaxHeight;
    public final int coalSize;
    public final int coalCount;
    public final int coalMinHeight;
    public final int coalMaxHeight;
    public final int ironSize;
    public final int ironCount;
    public final int ironMinHeight;
    public final int ironMaxHeight;
    public final int goldSize;
    public final int goldCount;
    public final int goldMinHeight;
    public final int goldMaxHeight;
    public final int redstoneSize;
    public final int redstoneCount;
    public final int redstoneMinHeight;
    public final int redstoneMaxHeight;
    public final int diamondSize;
    public final int diamondCount;
    public final int diamondMinHeight;
    public final int diamondMaxHeight;
    public final int lapisSize;
    public final int lapisCount;
    public final int lapisCenterHeight;
    public final int lapisSpread;

    private ChunkProviderSettings(ChunkProviderSettings.Factory settingsFactory)
    {
        this.coordinateScale = settingsFactory.coordinateScale;
        this.heightScale = settingsFactory.heightScale;
        this.upperLimitScale = settingsFactory.upperLimitScale;
        this.lowerLimitScale = settingsFactory.lowerLimitScale;
        this.depthNoiseScaleX = settingsFactory.depthNoiseScaleX;
        this.depthNoiseScaleZ = settingsFactory.depthNoiseScaleZ;
        this.depthNoiseScaleExponent = settingsFactory.depthNoiseScaleExponent;
        this.mainNoiseScaleX = settingsFactory.mainNoiseScaleX;
        this.mainNoiseScaleY = settingsFactory.mainNoiseScaleY;
        this.mainNoiseScaleZ = settingsFactory.mainNoiseScaleZ;
        this.baseSize = settingsFactory.baseSize;
        this.stretchY = settingsFactory.stretchY;
        this.biomeDepthWeight = settingsFactory.biomeDepthWeight;
        this.biomeDepthOffSet = settingsFactory.biomeDepthOffset;
        this.biomeScaleWeight = settingsFactory.biomeScaleWeight;
        this.biomeScaleOffset = settingsFactory.biomeScaleOffset;
        this.seaLevel = settingsFactory.seaLevel;
        this.useCaves = settingsFactory.useCaves;
        this.useDungeons = settingsFactory.useDungeons;
        this.dungeonChance = settingsFactory.dungeonChance;
        this.useStrongholds = settingsFactory.useStrongholds;
        this.useVillages = settingsFactory.useVillages;
        this.useMineShafts = settingsFactory.useMineShafts;
        this.useTemples = settingsFactory.useTemples;
        this.useMonuments = settingsFactory.useMonuments;
        this.useRavines = settingsFactory.useRavines;
        this.useWaterLakes = settingsFactory.useWaterLakes;
        this.waterLakeChance = settingsFactory.waterLakeChance;
        this.useLavaLakes = settingsFactory.useLavaLakes;
        this.lavaLakeChance = settingsFactory.lavaLakeChance;
        this.useLavaOceans = settingsFactory.useLavaOceans;
        this.fixedBiome = settingsFactory.fixedBiome;
        this.biomeSize = settingsFactory.biomeSize;
        this.riverSize = settingsFactory.riverSize;
        this.dirtSize = settingsFactory.dirtSize;
        this.dirtCount = settingsFactory.dirtCount;
        this.dirtMinHeight = settingsFactory.dirtMinHeight;
        this.dirtMaxHeight = settingsFactory.dirtMaxHeight;
        this.gravelSize = settingsFactory.gravelSize;
        this.gravelCount = settingsFactory.gravelCount;
        this.gravelMinHeight = settingsFactory.gravelMinHeight;
        this.gravelMaxHeight = settingsFactory.gravelMaxHeight;
        this.graniteSize = settingsFactory.graniteSize;
        this.graniteCount = settingsFactory.graniteCount;
        this.graniteMinHeight = settingsFactory.graniteMinHeight;
        this.graniteMaxHeight = settingsFactory.graniteMaxHeight;
        this.dioriteSize = settingsFactory.dioriteSize;
        this.dioriteCount = settingsFactory.dioriteCount;
        this.dioriteMinHeight = settingsFactory.dioriteMinHeight;
        this.dioriteMaxHeight = settingsFactory.dioriteMaxHeight;
        this.andesiteSize = settingsFactory.andesiteSize;
        this.andesiteCount = settingsFactory.andesiteCount;
        this.andesiteMinHeight = settingsFactory.andesiteMinHeight;
        this.andesiteMaxHeight = settingsFactory.andesiteMaxHeight;
        this.coalSize = settingsFactory.coalSize;
        this.coalCount = settingsFactory.coalCount;
        this.coalMinHeight = settingsFactory.coalMinHeight;
        this.coalMaxHeight = settingsFactory.coalMaxHeight;
        this.ironSize = settingsFactory.ironSize;
        this.ironCount = settingsFactory.ironCount;
        this.ironMinHeight = settingsFactory.ironMinHeight;
        this.ironMaxHeight = settingsFactory.ironMaxHeight;
        this.goldSize = settingsFactory.goldSize;
        this.goldCount = settingsFactory.goldCount;
        this.goldMinHeight = settingsFactory.goldMinHeight;
        this.goldMaxHeight = settingsFactory.goldMaxHeight;
        this.redstoneSize = settingsFactory.redstoneSize;
        this.redstoneCount = settingsFactory.redstoneCount;
        this.redstoneMinHeight = settingsFactory.redstoneMinHeight;
        this.redstoneMaxHeight = settingsFactory.redstoneMaxHeight;
        this.diamondSize = settingsFactory.diamondSize;
        this.diamondCount = settingsFactory.diamondCount;
        this.diamondMinHeight = settingsFactory.diamondMinHeight;
        this.diamondMaxHeight = settingsFactory.diamondMaxHeight;
        this.lapisSize = settingsFactory.lapisSize;
        this.lapisCount = settingsFactory.lapisCount;
        this.lapisCenterHeight = settingsFactory.lapisCenterHeight;
        this.lapisSpread = settingsFactory.lapisSpread;
    }

    public static class Factory
    {
        static final Gson JSON_ADAPTER = new GsonBuilder()
        .registerTypeAdapter(ChunkProviderSettings.Factory.class, new ChunkProviderSettings.Serializer())
        .create();
        public float coordinateScale = 684.412F;
        public float heightScale = 684.412F;
        public float upperLimitScale = 512.0F;
        public float lowerLimitScale = 512.0F;
        public float depthNoiseScaleX = 200.0F;
        public float depthNoiseScaleZ = 200.0F;
        public float depthNoiseScaleExponent = 0.5F;
        public float mainNoiseScaleX = 80.0F;
        public float mainNoiseScaleY = 160.0F;
        public float mainNoiseScaleZ = 80.0F;
        public float baseSize = 8.5F;
        public float stretchY = 12.0F;
        public float biomeDepthWeight = 1.0F;
        public float biomeDepthOffset = 0.0F;
        public float biomeScaleWeight = 1.0F;
        public float biomeScaleOffset = 0.0F;
        public int seaLevel = 63;
        public boolean useCaves = true;
        public boolean useDungeons = true;
        public int dungeonChance = 8;
        public boolean useStrongholds = true;
        public boolean useVillages = true;
        public boolean useMineShafts = true;
        public boolean useTemples = true;
        public boolean useMonuments = true;
        public boolean useRavines = true;
        public boolean useWaterLakes = true;
        public int waterLakeChance = 4;
        public boolean useLavaLakes = true;
        public int lavaLakeChance = 80;
        public boolean useLavaOceans = false;
        public int fixedBiome = -1;
        public int biomeSize = 4;
        public int riverSize = 4;
        public int dirtSize = 33;
        public int dirtCount = 10;
        public int dirtMinHeight = 0;
        public int dirtMaxHeight = 256;
        public int gravelSize = 33;
        public int gravelCount = 8;
        public int gravelMinHeight = 0;
        public int gravelMaxHeight = 256;
        public int graniteSize = 33;
        public int graniteCount = 10;
        public int graniteMinHeight = 0;
        public int graniteMaxHeight = 80;
        public int dioriteSize = 33;
        public int dioriteCount = 10;
        public int dioriteMinHeight = 0;
        public int dioriteMaxHeight = 80;
        public int andesiteSize = 33;
        public int andesiteCount = 10;
        public int andesiteMinHeight = 0;
        public int andesiteMaxHeight = 80;
        public int coalSize = 17;
        public int coalCount = 20;
        public int coalMinHeight = 0;
        public int coalMaxHeight = 128;
        public int ironSize = 9;
        public int ironCount = 20;
        public int ironMinHeight = 0;
        public int ironMaxHeight = 64;
        public int goldSize = 9;
        public int goldCount = 2;
        public int goldMinHeight = 0;
        public int goldMaxHeight = 32;
        public int redstoneSize = 8;
        public int redstoneCount = 8;
        public int redstoneMinHeight = 0;
        public int redstoneMaxHeight = 16;
        public int diamondSize = 8;
        public int diamondCount = 1;
        public int diamondMinHeight = 0;
        public int diamondMaxHeight = 16;
        public int lapisSize = 7;
        public int lapisCount = 1;
        public int lapisCenterHeight = 16;
        public int lapisSpread = 16;

        public static ChunkProviderSettings.Factory jsonToFactory(String string)
        {
            if (string.length() == 0)
            {
                return new ChunkProviderSettings.Factory();
            }

            try
            {
                return JSON_ADAPTER.fromJson(string, ChunkProviderSettings.Factory.class);
            }
            catch (Exception exception)
            {
                return new ChunkProviderSettings.Factory();
            }
        }

        @Override
        public String toString()
        {
            return JSON_ADAPTER.toJson(this);
        }

        public Factory()
        {
            this.setDefaults();
        }

        public void setDefaults()
        {
            this.coordinateScale = 684.412F;
            this.heightScale = 684.412F;
            this.upperLimitScale = 512.0F;
            this.lowerLimitScale = 512.0F;
            this.depthNoiseScaleX = 200.0F;
            this.depthNoiseScaleZ = 200.0F;
            this.depthNoiseScaleExponent = 0.5F;
            this.mainNoiseScaleX = 80.0F;
            this.mainNoiseScaleY = 160.0F;
            this.mainNoiseScaleZ = 80.0F;
            this.baseSize = 8.5F;
            this.stretchY = 12.0F;
            this.biomeDepthWeight = 1.0F;
            this.biomeDepthOffset = 0.0F;
            this.biomeScaleWeight = 1.0F;
            this.biomeScaleOffset = 0.0F;
            this.seaLevel = 63;
            this.useCaves = true;
            this.useDungeons = true;
            this.dungeonChance = 8;
            this.useStrongholds = true;
            this.useVillages = true;
            this.useMineShafts = true;
            this.useTemples = true;
            this.useMonuments = true;
            this.useRavines = true;
            this.useWaterLakes = true;
            this.waterLakeChance = 4;
            this.useLavaLakes = true;
            this.lavaLakeChance = 80;
            this.useLavaOceans = false;
            this.fixedBiome = -1;
            this.biomeSize = 4;
            this.riverSize = 4;
            this.dirtSize = 33;
            this.dirtCount = 10;
            this.dirtMinHeight = 0;
            this.dirtMaxHeight = 256;
            this.gravelSize = 33;
            this.gravelCount = 8;
            this.gravelMinHeight = 0;
            this.gravelMaxHeight = 256;
            this.graniteSize = 33;
            this.graniteCount = 10;
            this.graniteMinHeight = 0;
            this.graniteMaxHeight = 80;
            this.dioriteSize = 33;
            this.dioriteCount = 10;
            this.dioriteMinHeight = 0;
            this.dioriteMaxHeight = 80;
            this.andesiteSize = 33;
            this.andesiteCount = 10;
            this.andesiteMinHeight = 0;
            this.andesiteMaxHeight = 80;
            this.coalSize = 17;
            this.coalCount = 20;
            this.coalMinHeight = 0;
            this.coalMaxHeight = 128;
            this.ironSize = 9;
            this.ironCount = 20;
            this.ironMinHeight = 0;
            this.ironMaxHeight = 64;
            this.goldSize = 9;
            this.goldCount = 2;
            this.goldMinHeight = 0;
            this.goldMaxHeight = 32;
            this.redstoneSize = 8;
            this.redstoneCount = 8;
            this.redstoneMinHeight = 0;
            this.redstoneMaxHeight = 16;
            this.diamondSize = 8;
            this.diamondCount = 1;
            this.diamondMinHeight = 0;
            this.diamondMaxHeight = 16;
            this.lapisSize = 7;
            this.lapisCount = 1;
            this.lapisCenterHeight = 16;
            this.lapisSpread = 16;
        }

        @Override
        public boolean equals(Object p_equals_1_)
        {
            if (this == p_equals_1_)
            {
                return true;
            }

            if (p_equals_1_ != null && this.getClass() == p_equals_1_.getClass())
            {
                ChunkProviderSettings.Factory chunkprovidersettings$factory = (ChunkProviderSettings.Factory)p_equals_1_;

                if (this.andesiteCount != chunkprovidersettings$factory.andesiteCount)
                {
                    return false;
                }
                else if (this.andesiteMaxHeight != chunkprovidersettings$factory.andesiteMaxHeight)
                {
                    return false;
                }
                else if (this.andesiteMinHeight != chunkprovidersettings$factory.andesiteMinHeight)
                {
                    return false;
                }
                else if (this.andesiteSize != chunkprovidersettings$factory.andesiteSize)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.baseSize, this.baseSize) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.biomeDepthOffset, this.biomeDepthOffset) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.biomeDepthWeight, this.biomeDepthWeight) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.biomeScaleOffset, this.biomeScaleOffset) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.biomeScaleWeight, this.biomeScaleWeight) != 0)
                {
                    return false;
                }
                else if (this.biomeSize != chunkprovidersettings$factory.biomeSize)
                {
                    return false;
                }
                else if (this.coalCount != chunkprovidersettings$factory.coalCount)
                {
                    return false;
                }
                else if (this.coalMaxHeight != chunkprovidersettings$factory.coalMaxHeight)
                {
                    return false;
                }
                else if (this.coalMinHeight != chunkprovidersettings$factory.coalMinHeight)
                {
                    return false;
                }
                else if (this.coalSize != chunkprovidersettings$factory.coalSize)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.coordinateScale, this.coordinateScale) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.depthNoiseScaleExponent, this.depthNoiseScaleExponent) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.depthNoiseScaleX, this.depthNoiseScaleX) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.depthNoiseScaleZ, this.depthNoiseScaleZ) != 0)
                {
                    return false;
                }
                else if (this.diamondCount != chunkprovidersettings$factory.diamondCount)
                {
                    return false;
                }
                else if (this.diamondMaxHeight != chunkprovidersettings$factory.diamondMaxHeight)
                {
                    return false;
                }
                else if (this.diamondMinHeight != chunkprovidersettings$factory.diamondMinHeight)
                {
                    return false;
                }
                else if (this.diamondSize != chunkprovidersettings$factory.diamondSize)
                {
                    return false;
                }
                else if (this.dioriteCount != chunkprovidersettings$factory.dioriteCount)
                {
                    return false;
                }
                else if (this.dioriteMaxHeight != chunkprovidersettings$factory.dioriteMaxHeight)
                {
                    return false;
                }
                else if (this.dioriteMinHeight != chunkprovidersettings$factory.dioriteMinHeight)
                {
                    return false;
                }
                else if (this.dioriteSize != chunkprovidersettings$factory.dioriteSize)
                {
                    return false;
                }
                else if (this.dirtCount != chunkprovidersettings$factory.dirtCount)
                {
                    return false;
                }
                else if (this.dirtMaxHeight != chunkprovidersettings$factory.dirtMaxHeight)
                {
                    return false;
                }
                else if (this.dirtMinHeight != chunkprovidersettings$factory.dirtMinHeight)
                {
                    return false;
                }
                else if (this.dirtSize != chunkprovidersettings$factory.dirtSize)
                {
                    return false;
                }
                else if (this.dungeonChance != chunkprovidersettings$factory.dungeonChance)
                {
                    return false;
                }
                else if (this.fixedBiome != chunkprovidersettings$factory.fixedBiome)
                {
                    return false;
                }
                else if (this.goldCount != chunkprovidersettings$factory.goldCount)
                {
                    return false;
                }
                else if (this.goldMaxHeight != chunkprovidersettings$factory.goldMaxHeight)
                {
                    return false;
                }
                else if (this.goldMinHeight != chunkprovidersettings$factory.goldMinHeight)
                {
                    return false;
                }
                else if (this.goldSize != chunkprovidersettings$factory.goldSize)
                {
                    return false;
                }
                else if (this.graniteCount != chunkprovidersettings$factory.graniteCount)
                {
                    return false;
                }
                else if (this.graniteMaxHeight != chunkprovidersettings$factory.graniteMaxHeight)
                {
                    return false;
                }
                else if (this.graniteMinHeight != chunkprovidersettings$factory.graniteMinHeight)
                {
                    return false;
                }
                else if (this.graniteSize != chunkprovidersettings$factory.graniteSize)
                {
                    return false;
                }
                else if (this.gravelCount != chunkprovidersettings$factory.gravelCount)
                {
                    return false;
                }
                else if (this.gravelMaxHeight != chunkprovidersettings$factory.gravelMaxHeight)
                {
                    return false;
                }
                else if (this.gravelMinHeight != chunkprovidersettings$factory.gravelMinHeight)
                {
                    return false;
                }
                else if (this.gravelSize != chunkprovidersettings$factory.gravelSize)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.heightScale, this.heightScale) != 0)
                {
                    return false;
                }
                else if (this.ironCount != chunkprovidersettings$factory.ironCount)
                {
                    return false;
                }
                else if (this.ironMaxHeight != chunkprovidersettings$factory.ironMaxHeight)
                {
                    return false;
                }
                else if (this.ironMinHeight != chunkprovidersettings$factory.ironMinHeight)
                {
                    return false;
                }
                else if (this.ironSize != chunkprovidersettings$factory.ironSize)
                {
                    return false;
                }
                else if (this.lapisCenterHeight != chunkprovidersettings$factory.lapisCenterHeight)
                {
                    return false;
                }
                else if (this.lapisCount != chunkprovidersettings$factory.lapisCount)
                {
                    return false;
                }
                else if (this.lapisSize != chunkprovidersettings$factory.lapisSize)
                {
                    return false;
                }
                else if (this.lapisSpread != chunkprovidersettings$factory.lapisSpread)
                {
                    return false;
                }
                else if (this.lavaLakeChance != chunkprovidersettings$factory.lavaLakeChance)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.lowerLimitScale, this.lowerLimitScale) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.mainNoiseScaleX, this.mainNoiseScaleX) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.mainNoiseScaleY, this.mainNoiseScaleY) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.mainNoiseScaleZ, this.mainNoiseScaleZ) != 0)
                {
                    return false;
                }
                else if (this.redstoneCount != chunkprovidersettings$factory.redstoneCount)
                {
                    return false;
                }
                else if (this.redstoneMaxHeight != chunkprovidersettings$factory.redstoneMaxHeight)
                {
                    return false;
                }
                else if (this.redstoneMinHeight != chunkprovidersettings$factory.redstoneMinHeight)
                {
                    return false;
                }
                else if (this.redstoneSize != chunkprovidersettings$factory.redstoneSize)
                {
                    return false;
                }
                else if (this.riverSize != chunkprovidersettings$factory.riverSize)
                {
                    return false;
                }
                else if (this.seaLevel != chunkprovidersettings$factory.seaLevel)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.stretchY, this.stretchY) != 0)
                {
                    return false;
                }
                else if (Float.compare(chunkprovidersettings$factory.upperLimitScale, this.upperLimitScale) != 0)
                {
                    return false;
                }
                else if (this.useCaves != chunkprovidersettings$factory.useCaves)
                {
                    return false;
                }
                else if (this.useDungeons != chunkprovidersettings$factory.useDungeons)
                {
                    return false;
                }
                else if (this.useLavaLakes != chunkprovidersettings$factory.useLavaLakes)
                {
                    return false;
                }
                else if (this.useLavaOceans != chunkprovidersettings$factory.useLavaOceans)
                {
                    return false;
                }
                else if (this.useMineShafts != chunkprovidersettings$factory.useMineShafts)
                {
                    return false;
                }
                else if (this.useRavines != chunkprovidersettings$factory.useRavines)
                {
                    return false;
                }
                else if (this.useStrongholds != chunkprovidersettings$factory.useStrongholds)
                {
                    return false;
                }
                else if (this.useTemples != chunkprovidersettings$factory.useTemples)
                {
                    return false;
                }
                else if (this.useMonuments != chunkprovidersettings$factory.useMonuments)
                {
                    return false;
                }
                else if (this.useVillages != chunkprovidersettings$factory.useVillages)
                {
                    return false;
                }
                else
                {
                    return this.useWaterLakes != chunkprovidersettings$factory.useWaterLakes
                           ? false
                           : this.waterLakeChance == chunkprovidersettings$factory.waterLakeChance;
                }
            }
            else
            {
                return false;
            }
        }

        @Override
        public int hashCode()
        {
            int hash = this.coordinateScale != 0.0F ? Float.floatToIntBits(this.coordinateScale) : 0;
            hash = 31 * hash + (this.heightScale != 0.0F ? Float.floatToIntBits(this.heightScale) : 0);
            hash = 31 * hash + (this.upperLimitScale != 0.0F ? Float.floatToIntBits(this.upperLimitScale) : 0);
            hash = 31 * hash + (this.lowerLimitScale != 0.0F ? Float.floatToIntBits(this.lowerLimitScale) : 0);
            hash = 31 * hash + (this.depthNoiseScaleX != 0.0F ? Float.floatToIntBits(this.depthNoiseScaleX) : 0);
            hash = 31 * hash + (this.depthNoiseScaleZ != 0.0F ? Float.floatToIntBits(this.depthNoiseScaleZ) : 0);
            hash = 31 * hash + (this.depthNoiseScaleExponent != 0.0F ? Float.floatToIntBits(this.depthNoiseScaleExponent) : 0);
            hash = 31 * hash + (this.mainNoiseScaleX != 0.0F ? Float.floatToIntBits(this.mainNoiseScaleX) : 0);
            hash = 31 * hash + (this.mainNoiseScaleY != 0.0F ? Float.floatToIntBits(this.mainNoiseScaleY) : 0);
            hash = 31 * hash + (this.mainNoiseScaleZ != 0.0F ? Float.floatToIntBits(this.mainNoiseScaleZ) : 0);
            hash = 31 * hash + (this.baseSize != 0.0F ? Float.floatToIntBits(this.baseSize) : 0);
            hash = 31 * hash + (this.stretchY != 0.0F ? Float.floatToIntBits(this.stretchY) : 0);
            hash = 31 * hash + (this.biomeDepthWeight != 0.0F ? Float.floatToIntBits(this.biomeDepthWeight) : 0);
            hash = 31 * hash + (this.biomeDepthOffset != 0.0F ? Float.floatToIntBits(this.biomeDepthOffset) : 0);
            hash = 31 * hash + (this.biomeScaleWeight != 0.0F ? Float.floatToIntBits(this.biomeScaleWeight) : 0);
            hash = 31 * hash + (this.biomeScaleOffset != 0.0F ? Float.floatToIntBits(this.biomeScaleOffset) : 0);
            hash = 31 * hash + this.seaLevel;
            hash = 31 * hash + (this.useCaves ? 1 : 0);
            hash = 31 * hash + (this.useDungeons ? 1 : 0);
            hash = 31 * hash + this.dungeonChance;
            hash = 31 * hash + (this.useStrongholds ? 1 : 0);
            hash = 31 * hash + (this.useVillages ? 1 : 0);
            hash = 31 * hash + (this.useMineShafts ? 1 : 0);
            hash = 31 * hash + (this.useTemples ? 1 : 0);
            hash = 31 * hash + (this.useMonuments ? 1 : 0);
            hash = 31 * hash + (this.useRavines ? 1 : 0);
            hash = 31 * hash + (this.useWaterLakes ? 1 : 0);
            hash = 31 * hash + this.waterLakeChance;
            hash = 31 * hash + (this.useLavaLakes ? 1 : 0);
            hash = 31 * hash + this.lavaLakeChance;
            hash = 31 * hash + (this.useLavaOceans ? 1 : 0);
            hash = 31 * hash + this.fixedBiome;
            hash = 31 * hash + this.biomeSize;
            hash = 31 * hash + this.riverSize;
            hash = 31 * hash + this.dirtSize;
            hash = 31 * hash + this.dirtCount;
            hash = 31 * hash + this.dirtMinHeight;
            hash = 31 * hash + this.dirtMaxHeight;
            hash = 31 * hash + this.gravelSize;
            hash = 31 * hash + this.gravelCount;
            hash = 31 * hash + this.gravelMinHeight;
            hash = 31 * hash + this.gravelMaxHeight;
            hash = 31 * hash + this.graniteSize;
            hash = 31 * hash + this.graniteCount;
            hash = 31 * hash + this.graniteMinHeight;
            hash = 31 * hash + this.graniteMaxHeight;
            hash = 31 * hash + this.dioriteSize;
            hash = 31 * hash + this.dioriteCount;
            hash = 31 * hash + this.dioriteMinHeight;
            hash = 31 * hash + this.dioriteMaxHeight;
            hash = 31 * hash + this.andesiteSize;
            hash = 31 * hash + this.andesiteCount;
            hash = 31 * hash + this.andesiteMinHeight;
            hash = 31 * hash + this.andesiteMaxHeight;
            hash = 31 * hash + this.coalSize;
            hash = 31 * hash + this.coalCount;
            hash = 31 * hash + this.coalMinHeight;
            hash = 31 * hash + this.coalMaxHeight;
            hash = 31 * hash + this.ironSize;
            hash = 31 * hash + this.ironCount;
            hash = 31 * hash + this.ironMinHeight;
            hash = 31 * hash + this.ironMaxHeight;
            hash = 31 * hash + this.goldSize;
            hash = 31 * hash + this.goldCount;
            hash = 31 * hash + this.goldMinHeight;
            hash = 31 * hash + this.goldMaxHeight;
            hash = 31 * hash + this.redstoneSize;
            hash = 31 * hash + this.redstoneCount;
            hash = 31 * hash + this.redstoneMinHeight;
            hash = 31 * hash + this.redstoneMaxHeight;
            hash = 31 * hash + this.diamondSize;
            hash = 31 * hash + this.diamondCount;
            hash = 31 * hash + this.diamondMinHeight;
            hash = 31 * hash + this.diamondMaxHeight;
            hash = 31 * hash + this.lapisSize;
            hash = 31 * hash + this.lapisCount;
            hash = 31 * hash + this.lapisCenterHeight;
            return 31 * hash + this.lapisSpread;
        }

        public ChunkProviderSettings build()
        {
            return new ChunkProviderSettings(this);
        }
    }

    public static class Serializer implements JsonDeserializer<ChunkProviderSettings.Factory>, JsonSerializer<ChunkProviderSettings.Factory>
    {
        public ChunkProviderSettings.Factory deserialize(JsonElement p_deserialize_1_, Type p_deserialize_2_, JsonDeserializationContext p_deserialize_3_) throws JsonParseException
        {
            JsonObject asJsonObject = p_deserialize_1_.getAsJsonObject();
            ChunkProviderSettings.Factory chunkprovidersettings$factory = new ChunkProviderSettings.Factory();

            try
            {
                chunkprovidersettings$factory.coordinateScale = JsonUtils.getFloat(asJsonObject, "coordinateScale", chunkprovidersettings$factory.coordinateScale);
                chunkprovidersettings$factory.heightScale = JsonUtils.getFloat(asJsonObject, "heightScale", chunkprovidersettings$factory.heightScale);
                chunkprovidersettings$factory.lowerLimitScale = JsonUtils.getFloat(asJsonObject, "lowerLimitScale", chunkprovidersettings$factory.lowerLimitScale);
                chunkprovidersettings$factory.upperLimitScale = JsonUtils.getFloat(asJsonObject, "upperLimitScale", chunkprovidersettings$factory.upperLimitScale);
                chunkprovidersettings$factory.depthNoiseScaleX = JsonUtils.getFloat(asJsonObject, "depthNoiseScaleX", chunkprovidersettings$factory.depthNoiseScaleX);
                chunkprovidersettings$factory.depthNoiseScaleZ = JsonUtils.getFloat(asJsonObject, "depthNoiseScaleZ", chunkprovidersettings$factory.depthNoiseScaleZ);
                chunkprovidersettings$factory.depthNoiseScaleExponent = JsonUtils.getFloat(
                        asJsonObject, "depthNoiseScaleExponent", chunkprovidersettings$factory.depthNoiseScaleExponent
                    );
                chunkprovidersettings$factory.mainNoiseScaleX = JsonUtils.getFloat(asJsonObject, "mainNoiseScaleX", chunkprovidersettings$factory.mainNoiseScaleX);
                chunkprovidersettings$factory.mainNoiseScaleY = JsonUtils.getFloat(asJsonObject, "mainNoiseScaleY", chunkprovidersettings$factory.mainNoiseScaleY);
                chunkprovidersettings$factory.mainNoiseScaleZ = JsonUtils.getFloat(asJsonObject, "mainNoiseScaleZ", chunkprovidersettings$factory.mainNoiseScaleZ);
                chunkprovidersettings$factory.baseSize = JsonUtils.getFloat(asJsonObject, "baseSize", chunkprovidersettings$factory.baseSize);
                chunkprovidersettings$factory.stretchY = JsonUtils.getFloat(asJsonObject, "stretchY", chunkprovidersettings$factory.stretchY);
                chunkprovidersettings$factory.biomeDepthWeight = JsonUtils.getFloat(asJsonObject, "biomeDepthWeight", chunkprovidersettings$factory.biomeDepthWeight);
                chunkprovidersettings$factory.biomeDepthOffset = JsonUtils.getFloat(asJsonObject, "biomeDepthOffset", chunkprovidersettings$factory.biomeDepthOffset);
                chunkprovidersettings$factory.biomeScaleWeight = JsonUtils.getFloat(asJsonObject, "biomeScaleWeight", chunkprovidersettings$factory.biomeScaleWeight);
                chunkprovidersettings$factory.biomeScaleOffset = JsonUtils.getFloat(asJsonObject, "biomeScaleOffset", chunkprovidersettings$factory.biomeScaleOffset);
                chunkprovidersettings$factory.seaLevel = JsonUtils.getInt(asJsonObject, "seaLevel", chunkprovidersettings$factory.seaLevel);
                chunkprovidersettings$factory.useCaves = JsonUtils.getBoolean(asJsonObject, "useCaves", chunkprovidersettings$factory.useCaves);
                chunkprovidersettings$factory.useDungeons = JsonUtils.getBoolean(asJsonObject, "useDungeons", chunkprovidersettings$factory.useDungeons);
                chunkprovidersettings$factory.dungeonChance = JsonUtils.getInt(asJsonObject, "dungeonChance", chunkprovidersettings$factory.dungeonChance);
                chunkprovidersettings$factory.useStrongholds = JsonUtils.getBoolean(asJsonObject, "useStrongholds", chunkprovidersettings$factory.useStrongholds);
                chunkprovidersettings$factory.useVillages = JsonUtils.getBoolean(asJsonObject, "useVillages", chunkprovidersettings$factory.useVillages);
                chunkprovidersettings$factory.useMineShafts = JsonUtils.getBoolean(asJsonObject, "useMineShafts", chunkprovidersettings$factory.useMineShafts);
                chunkprovidersettings$factory.useTemples = JsonUtils.getBoolean(asJsonObject, "useTemples", chunkprovidersettings$factory.useTemples);
                chunkprovidersettings$factory.useMonuments = JsonUtils.getBoolean(asJsonObject, "useMonuments", chunkprovidersettings$factory.useMonuments);
                chunkprovidersettings$factory.useRavines = JsonUtils.getBoolean(asJsonObject, "useRavines", chunkprovidersettings$factory.useRavines);
                chunkprovidersettings$factory.useWaterLakes = JsonUtils.getBoolean(asJsonObject, "useWaterLakes", chunkprovidersettings$factory.useWaterLakes);
                chunkprovidersettings$factory.waterLakeChance = JsonUtils.getInt(asJsonObject, "waterLakeChance", chunkprovidersettings$factory.waterLakeChance);
                chunkprovidersettings$factory.useLavaLakes = JsonUtils.getBoolean(asJsonObject, "useLavaLakes", chunkprovidersettings$factory.useLavaLakes);
                chunkprovidersettings$factory.lavaLakeChance = JsonUtils.getInt(asJsonObject, "lavaLakeChance", chunkprovidersettings$factory.lavaLakeChance);
                chunkprovidersettings$factory.useLavaOceans = JsonUtils.getBoolean(asJsonObject, "useLavaOceans", chunkprovidersettings$factory.useLavaOceans);
                chunkprovidersettings$factory.fixedBiome = JsonUtils.getInt(asJsonObject, "fixedBiome", chunkprovidersettings$factory.fixedBiome);

                if (chunkprovidersettings$factory.fixedBiome >= 38 || chunkprovidersettings$factory.fixedBiome < -1)
                {
                    chunkprovidersettings$factory.fixedBiome = -1;
                }
                else if (chunkprovidersettings$factory.fixedBiome >= BiomeGenBase.hell.biomeID)
                {
                    chunkprovidersettings$factory.fixedBiome += 2;
                }

                chunkprovidersettings$factory.biomeSize = JsonUtils.getInt(asJsonObject, "biomeSize", chunkprovidersettings$factory.biomeSize);
                chunkprovidersettings$factory.riverSize = JsonUtils.getInt(asJsonObject, "riverSize", chunkprovidersettings$factory.riverSize);
                chunkprovidersettings$factory.dirtSize = JsonUtils.getInt(asJsonObject, "dirtSize", chunkprovidersettings$factory.dirtSize);
                chunkprovidersettings$factory.dirtCount = JsonUtils.getInt(asJsonObject, "dirtCount", chunkprovidersettings$factory.dirtCount);
                chunkprovidersettings$factory.dirtMinHeight = JsonUtils.getInt(asJsonObject, "dirtMinHeight", chunkprovidersettings$factory.dirtMinHeight);
                chunkprovidersettings$factory.dirtMaxHeight = JsonUtils.getInt(asJsonObject, "dirtMaxHeight", chunkprovidersettings$factory.dirtMaxHeight);
                chunkprovidersettings$factory.gravelSize = JsonUtils.getInt(asJsonObject, "gravelSize", chunkprovidersettings$factory.gravelSize);
                chunkprovidersettings$factory.gravelCount = JsonUtils.getInt(asJsonObject, "gravelCount", chunkprovidersettings$factory.gravelCount);
                chunkprovidersettings$factory.gravelMinHeight = JsonUtils.getInt(asJsonObject, "gravelMinHeight", chunkprovidersettings$factory.gravelMinHeight);
                chunkprovidersettings$factory.gravelMaxHeight = JsonUtils.getInt(asJsonObject, "gravelMaxHeight", chunkprovidersettings$factory.gravelMaxHeight);
                chunkprovidersettings$factory.graniteSize = JsonUtils.getInt(asJsonObject, "graniteSize", chunkprovidersettings$factory.graniteSize);
                chunkprovidersettings$factory.graniteCount = JsonUtils.getInt(asJsonObject, "graniteCount", chunkprovidersettings$factory.graniteCount);
                chunkprovidersettings$factory.graniteMinHeight = JsonUtils.getInt(asJsonObject, "graniteMinHeight", chunkprovidersettings$factory.graniteMinHeight);
                chunkprovidersettings$factory.graniteMaxHeight = JsonUtils.getInt(asJsonObject, "graniteMaxHeight", chunkprovidersettings$factory.graniteMaxHeight);
                chunkprovidersettings$factory.dioriteSize = JsonUtils.getInt(asJsonObject, "dioriteSize", chunkprovidersettings$factory.dioriteSize);
                chunkprovidersettings$factory.dioriteCount = JsonUtils.getInt(asJsonObject, "dioriteCount", chunkprovidersettings$factory.dioriteCount);
                chunkprovidersettings$factory.dioriteMinHeight = JsonUtils.getInt(asJsonObject, "dioriteMinHeight", chunkprovidersettings$factory.dioriteMinHeight);
                chunkprovidersettings$factory.dioriteMaxHeight = JsonUtils.getInt(asJsonObject, "dioriteMaxHeight", chunkprovidersettings$factory.dioriteMaxHeight);
                chunkprovidersettings$factory.andesiteSize = JsonUtils.getInt(asJsonObject, "andesiteSize", chunkprovidersettings$factory.andesiteSize);
                chunkprovidersettings$factory.andesiteCount = JsonUtils.getInt(asJsonObject, "andesiteCount", chunkprovidersettings$factory.andesiteCount);
                chunkprovidersettings$factory.andesiteMinHeight = JsonUtils.getInt(
                        asJsonObject, "andesiteMinHeight", chunkprovidersettings$factory.andesiteMinHeight
                    );
                chunkprovidersettings$factory.andesiteMaxHeight = JsonUtils.getInt(
                        asJsonObject, "andesiteMaxHeight", chunkprovidersettings$factory.andesiteMaxHeight
                    );
                chunkprovidersettings$factory.coalSize = JsonUtils.getInt(asJsonObject, "coalSize", chunkprovidersettings$factory.coalSize);
                chunkprovidersettings$factory.coalCount = JsonUtils.getInt(asJsonObject, "coalCount", chunkprovidersettings$factory.coalCount);
                chunkprovidersettings$factory.coalMinHeight = JsonUtils.getInt(asJsonObject, "coalMinHeight", chunkprovidersettings$factory.coalMinHeight);
                chunkprovidersettings$factory.coalMaxHeight = JsonUtils.getInt(asJsonObject, "coalMaxHeight", chunkprovidersettings$factory.coalMaxHeight);
                chunkprovidersettings$factory.ironSize = JsonUtils.getInt(asJsonObject, "ironSize", chunkprovidersettings$factory.ironSize);
                chunkprovidersettings$factory.ironCount = JsonUtils.getInt(asJsonObject, "ironCount", chunkprovidersettings$factory.ironCount);
                chunkprovidersettings$factory.ironMinHeight = JsonUtils.getInt(asJsonObject, "ironMinHeight", chunkprovidersettings$factory.ironMinHeight);
                chunkprovidersettings$factory.ironMaxHeight = JsonUtils.getInt(asJsonObject, "ironMaxHeight", chunkprovidersettings$factory.ironMaxHeight);
                chunkprovidersettings$factory.goldSize = JsonUtils.getInt(asJsonObject, "goldSize", chunkprovidersettings$factory.goldSize);
                chunkprovidersettings$factory.goldCount = JsonUtils.getInt(asJsonObject, "goldCount", chunkprovidersettings$factory.goldCount);
                chunkprovidersettings$factory.goldMinHeight = JsonUtils.getInt(asJsonObject, "goldMinHeight", chunkprovidersettings$factory.goldMinHeight);
                chunkprovidersettings$factory.goldMaxHeight = JsonUtils.getInt(asJsonObject, "goldMaxHeight", chunkprovidersettings$factory.goldMaxHeight);
                chunkprovidersettings$factory.redstoneSize = JsonUtils.getInt(asJsonObject, "redstoneSize", chunkprovidersettings$factory.redstoneSize);
                chunkprovidersettings$factory.redstoneCount = JsonUtils.getInt(asJsonObject, "redstoneCount", chunkprovidersettings$factory.redstoneCount);
                chunkprovidersettings$factory.redstoneMinHeight = JsonUtils.getInt(
                        asJsonObject, "redstoneMinHeight", chunkprovidersettings$factory.redstoneMinHeight
                    );
                chunkprovidersettings$factory.redstoneMaxHeight = JsonUtils.getInt(
                        asJsonObject, "redstoneMaxHeight", chunkprovidersettings$factory.redstoneMaxHeight
                    );
                chunkprovidersettings$factory.diamondSize = JsonUtils.getInt(asJsonObject, "diamondSize", chunkprovidersettings$factory.diamondSize);
                chunkprovidersettings$factory.diamondCount = JsonUtils.getInt(asJsonObject, "diamondCount", chunkprovidersettings$factory.diamondCount);
                chunkprovidersettings$factory.diamondMinHeight = JsonUtils.getInt(
                        asJsonObject, "diamondMinHeight", chunkprovidersettings$factory.diamondMinHeight
                    );
                chunkprovidersettings$factory.diamondMaxHeight = JsonUtils.getInt(
                        asJsonObject, "diamondMaxHeight", chunkprovidersettings$factory.diamondMaxHeight
                    );
                chunkprovidersettings$factory.lapisSize = JsonUtils.getInt(asJsonObject, "lapisSize", chunkprovidersettings$factory.lapisSize);
                chunkprovidersettings$factory.lapisCount = JsonUtils.getInt(asJsonObject, "lapisCount", chunkprovidersettings$factory.lapisCount);
                chunkprovidersettings$factory.lapisCenterHeight = JsonUtils.getInt(
                        asJsonObject, "lapisCenterHeight", chunkprovidersettings$factory.lapisCenterHeight
                    );
                chunkprovidersettings$factory.lapisSpread = JsonUtils.getInt(asJsonObject, "lapisSpread", chunkprovidersettings$factory.lapisSpread);
            }
            catch (Exception exception)
            {
            }

            return chunkprovidersettings$factory;
        }

        public JsonElement serialize(ChunkProviderSettings.Factory p_serialize_1_, Type p_serialize_2_, JsonSerializationContext p_serialize_3_)
        {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("coordinateScale", p_serialize_1_.coordinateScale);
            jsonObject.addProperty("heightScale", p_serialize_1_.heightScale);
            jsonObject.addProperty("lowerLimitScale", p_serialize_1_.lowerLimitScale);
            jsonObject.addProperty("upperLimitScale", p_serialize_1_.upperLimitScale);
            jsonObject.addProperty("depthNoiseScaleX", p_serialize_1_.depthNoiseScaleX);
            jsonObject.addProperty("depthNoiseScaleZ", p_serialize_1_.depthNoiseScaleZ);
            jsonObject.addProperty("depthNoiseScaleExponent", p_serialize_1_.depthNoiseScaleExponent);
            jsonObject.addProperty("mainNoiseScaleX", p_serialize_1_.mainNoiseScaleX);
            jsonObject.addProperty("mainNoiseScaleY", p_serialize_1_.mainNoiseScaleY);
            jsonObject.addProperty("mainNoiseScaleZ", p_serialize_1_.mainNoiseScaleZ);
            jsonObject.addProperty("baseSize", p_serialize_1_.baseSize);
            jsonObject.addProperty("stretchY", p_serialize_1_.stretchY);
            jsonObject.addProperty("biomeDepthWeight", p_serialize_1_.biomeDepthWeight);
            jsonObject.addProperty("biomeDepthOffset", p_serialize_1_.biomeDepthOffset);
            jsonObject.addProperty("biomeScaleWeight", p_serialize_1_.biomeScaleWeight);
            jsonObject.addProperty("biomeScaleOffset", p_serialize_1_.biomeScaleOffset);
            jsonObject.addProperty("seaLevel", p_serialize_1_.seaLevel);
            jsonObject.addProperty("useCaves", p_serialize_1_.useCaves);
            jsonObject.addProperty("useDungeons", p_serialize_1_.useDungeons);
            jsonObject.addProperty("dungeonChance", p_serialize_1_.dungeonChance);
            jsonObject.addProperty("useStrongholds", p_serialize_1_.useStrongholds);
            jsonObject.addProperty("useVillages", p_serialize_1_.useVillages);
            jsonObject.addProperty("useMineShafts", p_serialize_1_.useMineShafts);
            jsonObject.addProperty("useTemples", p_serialize_1_.useTemples);
            jsonObject.addProperty("useMonuments", p_serialize_1_.useMonuments);
            jsonObject.addProperty("useRavines", p_serialize_1_.useRavines);
            jsonObject.addProperty("useWaterLakes", p_serialize_1_.useWaterLakes);
            jsonObject.addProperty("waterLakeChance", p_serialize_1_.waterLakeChance);
            jsonObject.addProperty("useLavaLakes", p_serialize_1_.useLavaLakes);
            jsonObject.addProperty("lavaLakeChance", p_serialize_1_.lavaLakeChance);
            jsonObject.addProperty("useLavaOceans", p_serialize_1_.useLavaOceans);
            jsonObject.addProperty("fixedBiome", p_serialize_1_.fixedBiome);
            jsonObject.addProperty("biomeSize", p_serialize_1_.biomeSize);
            jsonObject.addProperty("riverSize", p_serialize_1_.riverSize);
            jsonObject.addProperty("dirtSize", p_serialize_1_.dirtSize);
            jsonObject.addProperty("dirtCount", p_serialize_1_.dirtCount);
            jsonObject.addProperty("dirtMinHeight", p_serialize_1_.dirtMinHeight);
            jsonObject.addProperty("dirtMaxHeight", p_serialize_1_.dirtMaxHeight);
            jsonObject.addProperty("gravelSize", p_serialize_1_.gravelSize);
            jsonObject.addProperty("gravelCount", p_serialize_1_.gravelCount);
            jsonObject.addProperty("gravelMinHeight", p_serialize_1_.gravelMinHeight);
            jsonObject.addProperty("gravelMaxHeight", p_serialize_1_.gravelMaxHeight);
            jsonObject.addProperty("graniteSize", p_serialize_1_.graniteSize);
            jsonObject.addProperty("graniteCount", p_serialize_1_.graniteCount);
            jsonObject.addProperty("graniteMinHeight", p_serialize_1_.graniteMinHeight);
            jsonObject.addProperty("graniteMaxHeight", p_serialize_1_.graniteMaxHeight);
            jsonObject.addProperty("dioriteSize", p_serialize_1_.dioriteSize);
            jsonObject.addProperty("dioriteCount", p_serialize_1_.dioriteCount);
            jsonObject.addProperty("dioriteMinHeight", p_serialize_1_.dioriteMinHeight);
            jsonObject.addProperty("dioriteMaxHeight", p_serialize_1_.dioriteMaxHeight);
            jsonObject.addProperty("andesiteSize", p_serialize_1_.andesiteSize);
            jsonObject.addProperty("andesiteCount", p_serialize_1_.andesiteCount);
            jsonObject.addProperty("andesiteMinHeight", p_serialize_1_.andesiteMinHeight);
            jsonObject.addProperty("andesiteMaxHeight", p_serialize_1_.andesiteMaxHeight);
            jsonObject.addProperty("coalSize", p_serialize_1_.coalSize);
            jsonObject.addProperty("coalCount", p_serialize_1_.coalCount);
            jsonObject.addProperty("coalMinHeight", p_serialize_1_.coalMinHeight);
            jsonObject.addProperty("coalMaxHeight", p_serialize_1_.coalMaxHeight);
            jsonObject.addProperty("ironSize", p_serialize_1_.ironSize);
            jsonObject.addProperty("ironCount", p_serialize_1_.ironCount);
            jsonObject.addProperty("ironMinHeight", p_serialize_1_.ironMinHeight);
            jsonObject.addProperty("ironMaxHeight", p_serialize_1_.ironMaxHeight);
            jsonObject.addProperty("goldSize", p_serialize_1_.goldSize);
            jsonObject.addProperty("goldCount", p_serialize_1_.goldCount);
            jsonObject.addProperty("goldMinHeight", p_serialize_1_.goldMinHeight);
            jsonObject.addProperty("goldMaxHeight", p_serialize_1_.goldMaxHeight);
            jsonObject.addProperty("redstoneSize", p_serialize_1_.redstoneSize);
            jsonObject.addProperty("redstoneCount", p_serialize_1_.redstoneCount);
            jsonObject.addProperty("redstoneMinHeight", p_serialize_1_.redstoneMinHeight);
            jsonObject.addProperty("redstoneMaxHeight", p_serialize_1_.redstoneMaxHeight);
            jsonObject.addProperty("diamondSize", p_serialize_1_.diamondSize);
            jsonObject.addProperty("diamondCount", p_serialize_1_.diamondCount);
            jsonObject.addProperty("diamondMinHeight", p_serialize_1_.diamondMinHeight);
            jsonObject.addProperty("diamondMaxHeight", p_serialize_1_.diamondMaxHeight);
            jsonObject.addProperty("lapisSize", p_serialize_1_.lapisSize);
            jsonObject.addProperty("lapisCount", p_serialize_1_.lapisCount);
            jsonObject.addProperty("lapisCenterHeight", p_serialize_1_.lapisCenterHeight);
            jsonObject.addProperty("lapisSpread", p_serialize_1_.lapisSpread);
            return jsonObject;
        }
    }
}
