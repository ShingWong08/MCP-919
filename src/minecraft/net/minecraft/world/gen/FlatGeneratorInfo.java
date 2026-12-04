package net.minecraft.world.gen;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.biome.BiomeGenBase;

public class FlatGeneratorInfo
{
    private final List<FlatLayerInfo> flatLayers = Lists.newArrayList();
    private final Map<String, Map<String, String>> worldFeatures = Maps.newHashMap();
    private int biomeToUse;

    public int getBiome()
    {
        return this.biomeToUse;
    }

    public void setBiome(int biome)
    {
        this.biomeToUse = biome;
    }

    public Map<String, Map<String, String>> getWorldFeatures()
    {
        return this.worldFeatures;
    }

    public List<FlatLayerInfo> getFlatLayers()
    {
        return this.flatLayers;
    }

    public void updateLayers()
    {
        int minY = 0;

        for (FlatLayerInfo flatLayerInfo : this.flatLayers)
        {
            flatLayerInfo.setMinY(minY);
            minY += flatLayerInfo.getLayerCount();
        }
    }

    @Override
    public String toString()
    {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(3);
        stringBuilder.append(";");

        for (int index = 0; index < this.flatLayers.size(); index++)
        {
            if (index > 0)
            {
                stringBuilder.append(",");
            }

            stringBuilder.append(this.flatLayers.get(index).toString());
        }

        stringBuilder.append(";");
        stringBuilder.append(this.biomeToUse);

        if (!this.worldFeatures.isEmpty())
        {
            stringBuilder.append(";");
            int featureIndex = 0;

            for (Entry<String, Map<String, String>> entry : this.worldFeatures.entrySet())
            {
                if (featureIndex++ > 0)
                {
                    stringBuilder.append(",");
                }

                stringBuilder.append(entry.getKey().toLowerCase());
                Map<String, String> value = entry.getValue();

                if (!value.isEmpty())
                {
                    stringBuilder.append("(");
                    int optionIndex = 0;

                    for (Entry<String, String> optionEntry : value.entrySet())
                    {
                        if (optionIndex++ > 0)
                        {
                            stringBuilder.append(" ");
                        }

                        stringBuilder.append(optionEntry.getKey());
                        stringBuilder.append("=");
                        stringBuilder.append(optionEntry.getValue());
                    }

                    stringBuilder.append(")");
                }
            }
        }
        else
        {
            stringBuilder.append(";");
        }

        return stringBuilder.toString();
    }

    private static FlatLayerInfo getLayerFromString(int version, String string, int minY)
    {
        String[] strings = version >= 3 ? string.split("\\*", 2) : string.split("x", 2);
        int layerCount = 1;
        int blockMeta = 0;

        if (strings.length == 2)
        {
            try
            {
                layerCount = Integer.parseInt(strings[0]);

                if (minY + layerCount >= 256)
                {
                    layerCount = 256 - minY;
                }

                if (layerCount < 0)
                {
                    layerCount = 0;
                }
            }
            catch (Throwable throwable)
            {
                return null;
            }
        }

        Block block = null;

        try
        {
            String blockSpec = strings[strings.length - 1];

            if (version < 3)
            {
                strings = blockSpec.split(":", 2);

                if (strings.length > 1)
                {
                    blockMeta = Integer.parseInt(strings[1]);
                }

                block = Block.getBlockById(Integer.parseInt(strings[0]));
            }
            else
            {
                strings = blockSpec.split(":", 3);
                block = strings.length > 1 ? Block.getBlockFromName(strings[0] + ":" + strings[1]) : null;

                if (block != null)
                {
                    blockMeta = strings.length > 2 ? Integer.parseInt(strings[2]) : 0;
                }
                else
                {
                    block = Block.getBlockFromName(strings[0]);

                    if (block != null)
                    {
                        blockMeta = strings.length > 1 ? Integer.parseInt(strings[1]) : 0;
                    }
                }

                if (block == null)
                {
                    return null;
                }
            }

            if (block == Blocks.air)
            {
                blockMeta = 0;
            }

            if (blockMeta < 0 || blockMeta > 15)
            {
                blockMeta = 0;
            }
        }
        catch (Throwable blockParseException)
        {
            return null;
        }

        FlatLayerInfo flatLayerInfo = new FlatLayerInfo(version, layerCount, block, blockMeta);
        flatLayerInfo.setMinY(minY);
        return flatLayerInfo;
    }

    private static List<FlatLayerInfo> getLayersFromString(int version, String string)
    {
        if (string != null && string.length() >= 1)
        {
            List<FlatLayerInfo> list = Lists.newArrayList();
            String[] strings = string.split(",");
            int currentMinY = 0;

            for (String layerString : strings)
            {
                FlatLayerInfo layer = getLayerFromString(version, layerString, currentMinY);

                if (layer == null)
                {
                    return null;
                }

                list.add(layer);
                currentMinY += layer.getLayerCount();
            }

            return list;
        }
        else
        {
            return null;
        }
    }

    public static FlatGeneratorInfo createFlatGeneratorFromString(String flatGeneratorSettings)
    {
        if (flatGeneratorSettings == null)
        {
            return getDefaultFlatGenerator();
        }

        String[] strings = flatGeneratorSettings.split(";", -1);
        int version = strings.length == 1 ? 0 : MathHelper.parseIntWithDefault(strings[0], 0);

        if (version >= 0 && version <= 3)
        {
            FlatGeneratorInfo flatGeneratorInfo = new FlatGeneratorInfo();
            int sectionIndex = strings.length == 1 ? 0 : 1;
            List<FlatLayerInfo> layers = getLayersFromString(version, strings[sectionIndex++]);

            if (layers != null && !layers.isEmpty())
            {
                flatGeneratorInfo.getFlatLayers().addAll(layers);
                flatGeneratorInfo.updateLayers();
                int biomeID = BiomeGenBase.plains.biomeID;

                if (version > 0 && strings.length > sectionIndex)
                {
                    biomeID = MathHelper.parseIntWithDefault(strings[sectionIndex++], biomeID);
                }

                flatGeneratorInfo.setBiome(biomeID);

                if (version > 0 && strings.length > sectionIndex)
                {
                    String[] featureStrings = strings[sectionIndex++].toLowerCase().split(",");

                    for (String string : featureStrings)
                    {
                        String[] featureParts = string.split("\\(", 2);
                        Map<String, String> map = Maps.newHashMap();

                        if (featureParts[0].length() > 0)
                        {
                            flatGeneratorInfo.getWorldFeatures().put(featureParts[0], map);

                            if (featureParts.length > 1 && featureParts[1].endsWith(")") && featureParts[1].length() > 1)
                            {
                                String[] optionStrings = featureParts[1].substring(0, featureParts[1].length() - 1).split(" ");

                                for (int index = 0; index < optionStrings.length; index++)
                                {
                                    String[] optionParts = optionStrings[index].split("=", 2);

                                    if (optionParts.length == 2)
                                    {
                                        map.put(optionParts[0], optionParts[1]);
                                    }
                                }
                            }
                        }
                    }
                }
                else
                {
                    flatGeneratorInfo.getWorldFeatures().put("village", Maps.newHashMap());
                }

                return flatGeneratorInfo;
            }
            else
            {
                return getDefaultFlatGenerator();
            }
        }
        else
        {
            return getDefaultFlatGenerator();
        }
    }

    public static FlatGeneratorInfo getDefaultFlatGenerator()
    {
        FlatGeneratorInfo flatGeneratorInfo = new FlatGeneratorInfo();
        flatGeneratorInfo.setBiome(BiomeGenBase.plains.biomeID);
        flatGeneratorInfo.getFlatLayers().add(new FlatLayerInfo(1, Blocks.bedrock));
        flatGeneratorInfo.getFlatLayers().add(new FlatLayerInfo(2, Blocks.dirt));
        flatGeneratorInfo.getFlatLayers().add(new FlatLayerInfo(1, Blocks.grass));
        flatGeneratorInfo.updateLayers();
        flatGeneratorInfo.getWorldFeatures().put("village", Maps.newHashMap());
        return flatGeneratorInfo;
    }
}
