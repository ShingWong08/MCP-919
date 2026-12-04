package net.minecraft.world.chunk.storage;

import com.google.common.collect.Lists;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.SaveFormatComparator;
import net.minecraft.world.storage.SaveFormatOld;
import net.minecraft.world.storage.WorldInfo;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AnvilSaveConverter extends SaveFormatOld
{
    private static final Logger logger = LogManager.getLogger();

    public AnvilSaveConverter(File savesDirectoryIn)
    {
        super(savesDirectoryIn);
    }

    @Override
    public String getName()
    {
        return "Anvil";
    }

    @Override
    public List<SaveFormatComparator> getSaveList() throws AnvilConverterException
    {
        if (this.savesDirectory != null && this.savesDirectory.exists() && this.savesDirectory.isDirectory())
        {
            List<SaveFormatComparator> list = Lists.newArrayList();
            File[] files = this.savesDirectory.listFiles();

            for (File worldDirectory : files)
            {
                if (worldDirectory.isDirectory())
                {
                    String name = worldDirectory.getName();
                    WorldInfo worldInfo = this.getWorldInfo(name);

                    if (worldInfo != null && (worldInfo.getSaveVersion() == 19132 || worldInfo.getSaveVersion() == 19133))
                    {
                        boolean requiresConversionIn = worldInfo.getSaveVersion() != this.getSaveVersion();
                        String worldName = worldInfo.getWorldName();

                        if (StringUtils.isEmpty(worldName))
                        {
                            worldName = name;
                        }

                        long sizeOnDiskIn = 0L;
                        list.add(
                            new SaveFormatComparator(
                                name, worldName, worldInfo.getLastTimePlayed(), sizeOnDiskIn, worldInfo.getGameType(), requiresConversionIn, worldInfo.isHardcoreModeEnabled(), worldInfo.areCommandsAllowed()
                            )
                        );
                    }
                }
            }

            return list;
        }
        else
        {
            throw new AnvilConverterException("Unable to read or access folder where game worlds are saved!");
        }
    }

    protected int getSaveVersion()
    {
        return 19133;
    }

    @Override
    public void flushCache()
    {
        RegionFileCache.clearRegionFileReferences();
    }

    @Override
    public ISaveHandler getSaveLoader(String saveName, boolean storePlayerdata)
    {
        return new AnvilSaveHandler(this.savesDirectory, saveName, storePlayerdata);
    }

    @Override
    public boolean isConvertible(String saveName)
    {
        WorldInfo worldInfo = this.getWorldInfo(saveName);
        return worldInfo != null && worldInfo.getSaveVersion() == 19132;
    }

    @Override
    public boolean isOldMapFormat(String saveName)
    {
        WorldInfo worldInfo = this.getWorldInfo(saveName);
        return worldInfo != null && worldInfo.getSaveVersion() != this.getSaveVersion();
    }

    @Override
    public boolean convertMapFormat(String filename, IProgressUpdate progressCallback)
    {
        progressCallback.setLoadingProgress(0);
        List<File> list = Lists.newArrayList();
        List<File> netherRegionFiles = Lists.newArrayList();
        List<File> endRegionFiles = Lists.newArrayList();
        File worldDirectory = new File(this.savesDirectory, filename);
        File netherDirectory = new File(worldDirectory, "DIM-1");
        File endDirectory = new File(worldDirectory, "DIM1");
        logger.info("Scanning folders...");
        this.addRegionFilesToCollection(worldDirectory, list);

        if (netherDirectory.exists())
        {
            this.addRegionFilesToCollection(netherDirectory, netherRegionFiles);
        }

        if (endDirectory.exists())
        {
            this.addRegionFilesToCollection(endDirectory, endRegionFiles);
        }

        int totalFileCount = list.size() + netherRegionFiles.size() + endRegionFiles.size();
        logger.info("Total conversion count is " + totalFileCount);
        WorldInfo worldInfo = this.getWorldInfo(filename);
        WorldChunkManager worldChunkManager = null;

        if (worldInfo.getTerrainType() == WorldType.FLAT)
        {
            worldChunkManager = new WorldChunkManagerHell(BiomeGenBase.plains, 0.5F);
        }
        else
        {
            worldChunkManager = new WorldChunkManager(worldInfo.getSeed(), worldInfo.getTerrainType(), worldInfo.getGeneratorOptions());
        }

        this.convertFile(new File(worldDirectory, "region"), list, worldChunkManager, 0, totalFileCount, progressCallback);
        this.convertFile(new File(netherDirectory, "region"), netherRegionFiles, new WorldChunkManagerHell(BiomeGenBase.hell, 0.0F), list.size(), totalFileCount, progressCallback);
        this.convertFile(
            new File(endDirectory, "region"), endRegionFiles, new WorldChunkManagerHell(BiomeGenBase.sky, 0.0F), list.size() + netherRegionFiles.size(), totalFileCount, progressCallback
        );
        worldInfo.setSaveVersion(19133);

        if (worldInfo.getTerrainType() == WorldType.DEFAULT_1_1)
        {
            worldInfo.setTerrainType(WorldType.DEFAULT);
        }

        this.createFile(filename);
        ISaveHandler saveLoader = this.getSaveLoader(filename, false);
        saveLoader.saveWorldInfo(worldInfo);
        return true;
    }

    private void createFile(String filename)
    {
        File worldDirectory = new File(this.savesDirectory, filename);

        if (!worldDirectory.exists())
        {
            logger.warn("Unable to create level.dat_mcr backup");
        }
        else
        {
            File levelDatFile = new File(worldDirectory, "level.dat");

            if (!levelDatFile.exists())
            {
                logger.warn("Unable to create level.dat_mcr backup");
            }
            else
            {
                File mcrBackupFile = new File(worldDirectory, "level.dat_mcr");

                if (!levelDatFile.renameTo(mcrBackupFile))
                {
                    logger.warn("Unable to create level.dat_mcr backup");
                }
            }
        }
    }

    private void convertFile(
        File baseFolder, Iterable<File> regionFiles, WorldChunkManager worldChunkManager, int fileIndex, int totalFiles, IProgressUpdate progress
    )
    {
        for (File regionFile : regionFiles)
        {
            this.convertChunks(baseFolder, regionFile, worldChunkManager, fileIndex, totalFiles, progress);
            fileIndex++;
            int progressPercent = (int)Math.round(100.0 * fileIndex / totalFiles);
            progress.setLoadingProgress(progressPercent);
        }
    }

    private void convertChunks(File baseFolder, File file, WorldChunkManager biomeSource, int fileIndex, int totalFiles, IProgressUpdate progressCallback)
    {
        try
        {
            String name = file.getName();
            RegionFile regionFile = new RegionFile(file);
            RegionFile anvilRegionFile = new RegionFile(new File(baseFolder, name.substring(0, name.length() - ".mcr".length()) + ".mca"));

            for (int index = 0; index < 32; index++)
            {
                for (int chunkZ = 0; chunkZ < 32; chunkZ++)
                {
                    if (regionFile.isChunkSaved(index, chunkZ) && !anvilRegionFile.isChunkSaved(index, chunkZ))
                    {
                        DataInputStream chunkDataInputStream = regionFile.getChunkDataInputStream(index, chunkZ);

                        if (chunkDataInputStream == null)
                        {
                            logger.warn("Failed to fetch input stream");
                        }
                        else
                        {
                            NBTTagCompound nbtTagCompound = CompressedStreamTools.read(chunkDataInputStream);
                            chunkDataInputStream.close();
                            NBTTagCompound compoundTag = nbtTagCompound.getCompoundTag("Level");
                            ChunkLoader.AnvilConverterData chunkloader$anvilconverterdata = ChunkLoader.load(compoundTag);
                            NBTTagCompound anvilRootTag = new NBTTagCompound();
                            NBTTagCompound anvilLevelTag = new NBTTagCompound();
                            anvilRootTag.setTag("Level", anvilLevelTag);
                            ChunkLoader.convertToAnvilFormat(chunkloader$anvilconverterdata, anvilLevelTag, biomeSource);
                            DataOutputStream chunkDataOutputStream = anvilRegionFile.getChunkDataOutputStream(index, chunkZ);
                            CompressedStreamTools.write(anvilRootTag, chunkDataOutputStream);
                            chunkDataOutputStream.close();
                        }
                    }
                }

                int startProgress = (int)Math.round(100.0 * (fileIndex * 1024) / (totalFiles * 1024));
                int progress = (int)Math.round(100.0 * ((index + 1) * 32 + fileIndex * 1024) / (totalFiles * 1024));

                if (progress > startProgress)
                {
                    progressCallback.setLoadingProgress(progress);
                }
            }

            regionFile.close();
            anvilRegionFile.close();
        }
        catch (IOException ioException)
        {
            ioException.printStackTrace();
        }
    }

    private void addRegionFilesToCollection(File worldDir, Collection<File> collection)
    {
        File regionDirectory = new File(worldDir, "region");
        File[] files = regionDirectory.listFiles(new FilenameFilter()
        {
            @Override
            public boolean accept(File p_accept_1_, String p_accept_2_)
            {
                return p_accept_2_.endsWith(".mcr");
            }
        });

        if (files != null)
        {
            Collections.addAll(collection, files);
        }
    }
}
