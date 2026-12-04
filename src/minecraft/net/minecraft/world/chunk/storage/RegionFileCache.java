package net.minecraft.world.chunk.storage;

import com.google.common.collect.Maps;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Map;

public class RegionFileCache
{
    private static final Map<File, RegionFile> regionsByFilename = Maps.newHashMap();

    public static synchronized RegionFile createOrLoadRegionFile(File worldDir, int chunkX, int chunkZ)
    {
        File regionDirectory = new File(worldDir, "region");
        File regionFilePath = new File(regionDirectory, "r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mca");
        RegionFile regionFile = regionsByFilename.get(regionFilePath);

        if (regionFile != null)
        {
            return regionFile;
        }

        if (!regionDirectory.exists())
        {
            regionDirectory.mkdirs();
        }

        if (regionsByFilename.size() >= 256)
        {
            clearRegionFileReferences();
        }

        RegionFile newRegionFile = new RegionFile(regionFilePath);
        regionsByFilename.put(regionFilePath, newRegionFile);
        return newRegionFile;
    }

    public static synchronized void clearRegionFileReferences()
    {
        for (RegionFile regionFile : regionsByFilename.values())
        {
            try
            {
                if (regionFile != null)
                {
                    regionFile.close();
                }
            }
            catch (IOException ioException)
            {
                ioException.printStackTrace();
            }
        }

        regionsByFilename.clear();
    }

    public static DataInputStream getChunkInputStream(File worldDir, int chunkX, int chunkZ)
    {
        RegionFile regionFile = createOrLoadRegionFile(worldDir, chunkX, chunkZ);
        return regionFile.getChunkDataInputStream(chunkX & 31, chunkZ & 31);
    }

    public static DataOutputStream getChunkOutputStream(File worldDir, int chunkX, int chunkZ)
    {
        RegionFile regionFile = createOrLoadRegionFile(worldDir, chunkX, chunkZ);
        return regionFile.getChunkDataOutputStream(chunkX & 31, chunkZ & 31);
    }
}
