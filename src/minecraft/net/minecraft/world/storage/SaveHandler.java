package net.minecraft.world.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.MinecraftException;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.storage.IChunkLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SaveHandler implements ISaveHandler, IPlayerFileData
{
    private static final Logger logger = LogManager.getLogger();
    private final File worldDirectory;
    private final File playersDirectory;
    private final File mapDataDir;
    private final long initializationTime = MinecraftServer.getCurrentTimeMillis();
    private final String saveDirectoryName;

    public SaveHandler(File savesDirectory, String directoryName, boolean playersDirectoryIn)
    {
        this.worldDirectory = new File(savesDirectory, directoryName);
        this.worldDirectory.mkdirs();
        this.playersDirectory = new File(this.worldDirectory, "playerdata");
        this.mapDataDir = new File(this.worldDirectory, "data");
        this.mapDataDir.mkdirs();
        this.saveDirectoryName = directoryName;

        if (playersDirectoryIn)
        {
            this.playersDirectory.mkdirs();
        }

        this.setSessionLock();
    }

    private void setSessionLock()
    {
        try
        {
            File sessionLockFile = new File(this.worldDirectory, "session.lock");
            DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(sessionLockFile));

            try
            {
                dataOutputStream.writeLong(this.initializationTime);
            }
            finally
            {
                dataOutputStream.close();
            }
        }
        catch (IOException ioException)
        {
            ioException.printStackTrace();
            throw new RuntimeException("Failed to check session lock, aborting");
        }
    }

    @Override
    public File getWorldDirectory()
    {
        return this.worldDirectory;
    }

    @Override
    public void checkSessionLock() throws MinecraftException
    {
        try
        {
            File sessionLockFile = new File(this.worldDirectory, "session.lock");
            DataInputStream dataInputStream = new DataInputStream(new FileInputStream(sessionLockFile));

            try
            {
                if (dataInputStream.readLong() != this.initializationTime)
                {
                    throw new MinecraftException("The save is being accessed from another location, aborting");
                }
            }
            finally
            {
                dataInputStream.close();
            }
        }
        catch (IOException ioException)
        {
            throw new MinecraftException("Failed to check session lock, aborting");
        }
    }

    @Override
    public IChunkLoader getChunkLoader(WorldProvider provider)
    {
        throw new RuntimeException("Old Chunk Storage is no longer supported.");
    }

    @Override
    public WorldInfo loadWorldInfo()
    {
        File levelDataFile = new File(this.worldDirectory, "level.dat");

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
                readException.printStackTrace();
            }
        }

        levelDataFile = new File(this.worldDirectory, "level.dat_old");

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
                exception.printStackTrace();
            }
        }

        return null;
    }

    @Override
    public void saveWorldInfoWithPlayer(WorldInfo worldInformation, NBTTagCompound tagCompound)
    {
        NBTTagCompound nbtTagCompound = worldInformation.cloneNBTCompound(tagCompound);
        NBTTagCompound rootTag = new NBTTagCompound();
        rootTag.setTag("Data", nbtTagCompound);

        try
        {
            File newLevelDataFile = new File(this.worldDirectory, "level.dat_new");
            File oldLevelDataFile = new File(this.worldDirectory, "level.dat_old");
            File levelDataFile = new File(this.worldDirectory, "level.dat");
            CompressedStreamTools.writeCompressed(rootTag, new FileOutputStream(newLevelDataFile));

            if (oldLevelDataFile.exists())
            {
                oldLevelDataFile.delete();
            }

            levelDataFile.renameTo(oldLevelDataFile);

            if (levelDataFile.exists())
            {
                levelDataFile.delete();
            }

            newLevelDataFile.renameTo(levelDataFile);

            if (newLevelDataFile.exists())
            {
                newLevelDataFile.delete();
            }
        }
        catch (Exception exception)
        {
            exception.printStackTrace();
        }
    }

    @Override
    public void saveWorldInfo(WorldInfo worldInformation)
    {
        NBTTagCompound nbtTagCompound = worldInformation.getNBTTagCompound();
        NBTTagCompound rootTag = new NBTTagCompound();
        rootTag.setTag("Data", nbtTagCompound);

        try
        {
            File newLevelDataFile = new File(this.worldDirectory, "level.dat_new");
            File oldLevelDataFile = new File(this.worldDirectory, "level.dat_old");
            File levelDataFile = new File(this.worldDirectory, "level.dat");
            CompressedStreamTools.writeCompressed(rootTag, new FileOutputStream(newLevelDataFile));

            if (oldLevelDataFile.exists())
            {
                oldLevelDataFile.delete();
            }

            levelDataFile.renameTo(oldLevelDataFile);

            if (levelDataFile.exists())
            {
                levelDataFile.delete();
            }

            newLevelDataFile.renameTo(levelDataFile);

            if (newLevelDataFile.exists())
            {
                newLevelDataFile.delete();
            }
        }
        catch (Exception exception)
        {
            exception.printStackTrace();
        }
    }

    @Override
    public void writePlayerData(EntityPlayer player)
    {
        try
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            player.writeToNBT(nbtTagCompound);
            File tempPlayerFile = new File(this.playersDirectory, player.getUniqueID().toString() + ".dat.tmp");
            File playerFile = new File(this.playersDirectory, player.getUniqueID().toString() + ".dat");
            CompressedStreamTools.writeCompressed(nbtTagCompound, new FileOutputStream(tempPlayerFile));

            if (playerFile.exists())
            {
                playerFile.delete();
            }

            tempPlayerFile.renameTo(playerFile);
        }
        catch (Exception exception)
        {
            logger.warn("Failed to save player data for " + player.getName());
        }
    }

    @Override
    public NBTTagCompound readPlayerData(EntityPlayer player)
    {
        NBTTagCompound nbtTagCompound = null;

        try
        {
            File playerFile = new File(this.playersDirectory, player.getUniqueID().toString() + ".dat");

            if (playerFile.exists() && playerFile.isFile())
            {
                nbtTagCompound = CompressedStreamTools.readCompressed(new FileInputStream(playerFile));
            }
        }
        catch (Exception exception)
        {
            logger.warn("Failed to load player data for " + player.getName());
        }

        if (nbtTagCompound != null)
        {
            player.readFromNBT(nbtTagCompound);
        }

        return nbtTagCompound;
    }

    @Override
    public IPlayerFileData getPlayerNBTManager()
    {
        return this;
    }

    @Override
    public String[] getAvailablePlayerDat()
    {
        String[] strings = this.playersDirectory.list();

        if (strings == null)
        {
            strings = new String[0];
        }

        for (int index = 0; index < strings.length; index++)
        {
            if (strings[index].endsWith(".dat"))
            {
                strings[index] = strings[index].substring(0, strings[index].length() - 4);
            }
        }

        return strings;
    }

    @Override
    public void flush()
    {
    }

    @Override
    public File getMapFileFromName(String mapName)
    {
        return new File(this.mapDataDir, mapName + ".dat");
    }

    @Override
    public String getWorldDirectoryName()
    {
        return this.saveDirectoryName;
    }
}
