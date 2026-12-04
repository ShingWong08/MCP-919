package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IProgressUpdate;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SaveFormatOld implements ISaveFormat
{
    private static final Logger logger = LogManager.getLogger();
    protected final File savesDirectory;

    public SaveFormatOld(File savesDirectoryIn)
    {
        if (!savesDirectoryIn.exists())
        {
            savesDirectoryIn.mkdirs();
        }

        this.savesDirectory = savesDirectoryIn;
    }

    @Override
    public String getName()
    {
        return "Old Format";
    }

    @Override
    public List<SaveFormatComparator> getSaveList() throws AnvilConverterException
    {
        List<SaveFormatComparator> list = Lists.newArrayList();

        for (int index = 0; index < 5; index++)
        {
            String saveName = "World" + (index + 1);
            WorldInfo worldInfo = this.getWorldInfo(saveName);

            if (worldInfo != null)
            {
                list.add(
                    new SaveFormatComparator(
                        saveName,
                        "",
                        worldInfo.getLastTimePlayed(),
                        worldInfo.getSizeOnDisk(),
                        worldInfo.getGameType(),
                        false,
                        worldInfo.isHardcoreModeEnabled(),
                        worldInfo.areCommandsAllowed()
                    )
                );
            }
        }

        return list;
    }

    @Override
    public void flushCache()
    {
    }

    @Override
    public WorldInfo getWorldInfo(String saveName)
    {
        File worldDirectory = new File(this.savesDirectory, saveName);

        if (!worldDirectory.exists())
        {
            return null;
        }

        File levelDataFile = new File(worldDirectory, "level.dat");

        if (levelDataFile.exists())
        {
            try
            {
                NBTTagCompound nbtTagCompound = CompressedStreamTools.readCompressed(new FileInputStream(levelDataFile));
                NBTTagCompound compoundTag = nbtTagCompound.getCompoundTag("Data");
                return new WorldInfo(compoundTag);
            }
            catch (Exception readException)
            {
                logger.error("Exception reading " + levelDataFile, readException);
            }
        }

        levelDataFile = new File(worldDirectory, "level.dat_old");

        if (levelDataFile.exists())
        {
            try
            {
                NBTTagCompound backupRootTag = CompressedStreamTools.readCompressed(new FileInputStream(levelDataFile));
                NBTTagCompound backupDataTag = backupRootTag.getCompoundTag("Data");
                return new WorldInfo(backupDataTag);
            }
            catch (Exception exception)
            {
                logger.error("Exception reading " + levelDataFile, exception);
            }
        }

        return null;
    }

    @Override
    public void renameWorld(String dirName, String newName)
    {
        File worldDirectory = new File(this.savesDirectory, dirName);

        if (worldDirectory.exists())
        {
            File levelDatFile = new File(worldDirectory, "level.dat");

            if (levelDatFile.exists())
            {
                try
                {
                    NBTTagCompound nbtTagCompound = CompressedStreamTools.readCompressed(new FileInputStream(levelDatFile));
                    NBTTagCompound compoundTag = nbtTagCompound.getCompoundTag("Data");
                    compoundTag.setString("LevelName", newName);
                    CompressedStreamTools.writeCompressed(nbtTagCompound, new FileOutputStream(levelDatFile));
                }
                catch (Exception exception)
                {
                    exception.printStackTrace();
                }
            }
        }
    }

    @Override
    public boolean isNewLevelIdAcceptable(String saveName)
    {
        File worldDirectory = new File(this.savesDirectory, saveName);

        if (worldDirectory.exists())
        {
            return false;
        }

        try
        {
            worldDirectory.mkdir();
            worldDirectory.delete();
            return true;
        }
        catch (Throwable throwable)
        {
            logger.warn("Couldn't make new level", throwable);
            return false;
        }
    }

    @Override
    public boolean deleteWorldDirectory(String saveName)
    {
        File worldDirectory = new File(this.savesDirectory, saveName);

        if (!worldDirectory.exists())
        {
            return true;
        }

        logger.info("Deleting level " + saveName);

        for (int index = 1; index <= 5; index++)
        {
            logger.info("Attempt " + index + "...");

            if (deleteFiles(worldDirectory.listFiles()))
            {
                break;
            }

            logger.warn("Unsuccessful in deleting contents.");

            if (index < 5)
            {
                try
                {
                    Thread.sleep(500L);
                }
                catch (InterruptedException interruptedException)
                {
                }
            }
        }

        return worldDirectory.delete();
    }

    protected static boolean deleteFiles(File[] files)
    {
        for (int index = 0; index < files.length; index++)
        {
            File fileToDelete = files[index];
            logger.debug("Deleting " + fileToDelete);

            if (fileToDelete.isDirectory() && !deleteFiles(fileToDelete.listFiles()))
            {
                logger.warn("Couldn't delete directory " + fileToDelete);
                return false;
            }

            if (!fileToDelete.delete())
            {
                logger.warn("Couldn't delete file " + fileToDelete);
                return false;
            }
        }

        return true;
    }

    @Override
    public ISaveHandler getSaveLoader(String saveName, boolean storePlayerdata)
    {
        return new SaveHandler(this.savesDirectory, saveName, storePlayerdata);
    }

    @Override
    public boolean isConvertible(String saveName)
    {
        return false;
    }

    @Override
    public boolean isOldMapFormat(String saveName)
    {
        return false;
    }

    @Override
    public boolean convertMapFormat(String filename, IProgressUpdate progressCallback)
    {
        return false;
    }

    @Override
    public boolean canLoadWorld(String saveName)
    {
        File worldDirectory = new File(this.savesDirectory, saveName);
        return worldDirectory.isDirectory();
    }
}
