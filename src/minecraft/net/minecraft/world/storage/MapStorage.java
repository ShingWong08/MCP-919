package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.world.WorldSavedData;

public class MapStorage
{
    private ISaveHandler saveHandler;
    protected Map<String, WorldSavedData> loadedDataMap = Maps.newHashMap();
    private List<WorldSavedData> loadedDataList = Lists.newArrayList();
    private Map<String, Short> idCounts = Maps.newHashMap();

    public MapStorage(ISaveHandler saveHandlerIn)
    {
        this.saveHandler = saveHandlerIn;
        this.loadIdCounts();
    }

    public WorldSavedData loadData(Class<? extends WorldSavedData> clazz, String dataIdentifier)
    {
        WorldSavedData worldSavedData = this.loadedDataMap.get(dataIdentifier);

        if (worldSavedData != null)
        {
            return worldSavedData;
        }

        if (this.saveHandler != null)
        {
            try
            {
                File mapFile = this.saveHandler.getMapFileFromName(dataIdentifier);

                if (mapFile != null && mapFile.exists())
                {
                    try
                    {
                        worldSavedData = clazz.getConstructor(String.class).newInstance(dataIdentifier);
                    }
                    catch (Exception exception)
                    {
                        throw new RuntimeException("Failed to instantiate " + clazz.toString(), exception);
                    }

                    FileInputStream fileInputStream = new FileInputStream(mapFile);
                    NBTTagCompound nbtTagCompound = CompressedStreamTools.readCompressed(fileInputStream);
                    fileInputStream.close();
                    worldSavedData.readFromNBT(nbtTagCompound.getCompoundTag("data"));
                }
            }
            catch (Exception loadException)
            {
                loadException.printStackTrace();
            }
        }

        if (worldSavedData != null)
        {
            this.loadedDataMap.put(dataIdentifier, worldSavedData);
            this.loadedDataList.add(worldSavedData);
        }

        return worldSavedData;
    }

    public void setData(String dataIdentifier, WorldSavedData data)
    {
        if (this.loadedDataMap.containsKey(dataIdentifier))
        {
            this.loadedDataList.remove(this.loadedDataMap.remove(dataIdentifier));
        }

        this.loadedDataMap.put(dataIdentifier, data);
        this.loadedDataList.add(data);
    }

    public void saveAllData()
    {
        for (int index = 0; index < this.loadedDataList.size(); index++)
        {
            WorldSavedData worldSavedData = this.loadedDataList.get(index);

            if (worldSavedData.isDirty())
            {
                this.saveData(worldSavedData);
                worldSavedData.setDirty(false);
            }
        }
    }

    private void saveData(WorldSavedData data)
    {
        if (this.saveHandler != null)
        {
            try
            {
                File mapFile = this.saveHandler.getMapFileFromName(data.mapName);

                if (mapFile != null)
                {
                    NBTTagCompound nbtTagCompound = new NBTTagCompound();
                    data.writeToNBT(nbtTagCompound);
                    NBTTagCompound rootTag = new NBTTagCompound();
                    rootTag.setTag("data", nbtTagCompound);
                    FileOutputStream fileOutputStream = new FileOutputStream(mapFile);
                    CompressedStreamTools.writeCompressed(rootTag, fileOutputStream);
                    fileOutputStream.close();
                }
            }
            catch (Exception exception)
            {
                exception.printStackTrace();
            }
        }
    }

    private void loadIdCounts()
    {
        try
        {
            this.idCounts.clear();

            if (this.saveHandler == null)
            {
                return;
            }

            File mapFile = this.saveHandler.getMapFileFromName("idcounts");

            if (mapFile != null && mapFile.exists())
            {
                DataInputStream dataInputStream = new DataInputStream(new FileInputStream(mapFile));
                NBTTagCompound nbtTagCompound = CompressedStreamTools.read(dataInputStream);
                dataInputStream.close();

                for (String key : nbtTagCompound.getKeySet())
                {
                    NBTBase tag = nbtTagCompound.getTag(key);

                    if (tag instanceof NBTTagShort)
                    {
                        NBTTagShort nbtTagShort = (NBTTagShort)tag;
                        String string = key;
                        short lastId = nbtTagShort.getShort();
                        this.idCounts.put(string, lastId);
                    }
                }
            }
        }
        catch (Exception exception)
        {
            exception.printStackTrace();
        }
    }

    public int getUniqueDataId(String key)
    {
        Short oshort = this.idCounts.get(key);

        if (oshort == null)
        {
            oshort = (short)0;
        }
        else
        {
            oshort = (short)(oshort + 1);
        }

        this.idCounts.put(key, oshort);

        if (this.saveHandler == null)
        {
            return oshort;
        }

        try
        {
            File mapFile = this.saveHandler.getMapFileFromName("idcounts");

            if (mapFile != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();

                for (String idCountKey : this.idCounts.keySet())
                {
                    short value = this.idCounts.get(idCountKey);
                    nbtTagCompound.setShort(idCountKey, value);
                }

                DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(mapFile));
                CompressedStreamTools.write(nbtTagCompound, dataOutputStream);
                dataOutputStream.close();
            }
        }
        catch (Exception exception)
        {
            exception.printStackTrace();
        }

        return oshort;
    }
}
