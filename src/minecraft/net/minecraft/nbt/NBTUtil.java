package net.minecraft.nbt;

import com.mojang.authlib.GameProfile;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.UUID;
import net.minecraft.util.StringUtils;
import net.minecraft.util.Util;

public final class NBTUtil
{
    public static GameProfile readGameProfileFromNBT(NBTTagCompound compound)
    {
        String string = "";
        String uuidString = null;

        if (compound.hasKey("Name", 8))
        {
            string = compound.getString("Name");
        }

        if (compound.hasKey("Id", 8))
        {
            uuidString = compound.getString("Id");
        }

        if (StringUtils.isNullOrEmpty(string) && StringUtils.isNullOrEmpty(uuidString))
        {
            return null;
        }

        UUID uuid;

        try
        {
            uuid = UUID.fromString(uuidString);
        }
        catch (Throwable throwable)
        {
            uuid = Util.NIL_UUID;
        }

        Multimap<String, Property> properties = LinkedHashMultimap.create();

        if (compound.hasKey("Properties", 10))
        {
            NBTTagCompound compoundTag = compound.getCompoundTag("Properties");

            for (String key : compoundTag.getKeySet())
            {
                NBTTagList tagList = compoundTag.getTagList(key, 10);

                for (int index = 0; index < tagList.tagCount(); index++)
                {
                    NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
                    String propertyValue = compoundTagAt.getString("Value");

                    if (compoundTagAt.hasKey("Signature", 8))
                    {
                        properties.put(key, new Property(key, propertyValue, compoundTagAt.getString("Signature")));
                    }
                    else
                    {
                        properties.put(key, new Property(key, propertyValue));
                    }
                }
            }
        }

        return new GameProfile(uuid, string, new PropertyMap(properties));
    }

    public static NBTTagCompound writeGameProfile(NBTTagCompound tagCompound, GameProfile profile)
    {
        if (!StringUtils.isNullOrEmpty(profile.name()))
        {
            tagCompound.setString("Name", profile.name());
        }

        if (!Util.NIL_UUID.equals(profile.id()))
        {
            tagCompound.setString("Id", profile.id().toString());
        }

        if (!profile.properties().isEmpty())
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();

            for (String key : profile.properties().keySet())
            {
                NBTTagList nbtTagList = new NBTTagList();

                for (Property property : profile.properties().get(key))
                {
                    NBTTagCompound propertyTag = new NBTTagCompound();
                    propertyTag.setString("Value", property.value());

                    if (property.hasSignature())
                    {
                        propertyTag.setString("Signature", property.signature());
                    }

                    nbtTagList.appendTag(propertyTag);
                }

                nbtTagCompound.setTag(key, nbtTagList);
            }

            tagCompound.setTag("Properties", nbtTagCompound);
        }

        return tagCompound;
    }

    public static boolean areNBTEquals(NBTBase nbt1, NBTBase nbt2, boolean compareTagList)
    {
        if (nbt1 == nbt2)
        {
            return true;
        }

        if (nbt1 == null)
        {
            return true;
        }

        if (nbt2 == null)
        {
            return false;
        }

        if (!nbt1.getClass().equals(nbt2.getClass()))
        {
            return false;
        }

        if (nbt1 instanceof NBTTagCompound)
        {
            NBTTagCompound nbtTagCompound = (NBTTagCompound)nbt1;
            NBTTagCompound otherCompound = (NBTTagCompound)nbt2;

            for (String key : nbtTagCompound.getKeySet())
            {
                NBTBase tag = nbtTagCompound.getTag(key);

                if (!areNBTEquals(tag, otherCompound.getTag(key), compareTagList))
                {
                    return false;
                }
            }

            return true;
        }
        else if (nbt1 instanceof NBTTagList && compareTagList)
        {
            NBTTagList nbtTagList = (NBTTagList)nbt1;
            NBTTagList otherList = (NBTTagList)nbt2;

            if (nbtTagList.tagCount() == 0)
            {
                return otherList.tagCount() == 0;
            }

            for (int index = 0; index < nbtTagList.tagCount(); index++)
            {
                NBTBase nbtBase = nbtTagList.get(index);
                boolean foundMatch = false;

                for (int otherIndex = 0; otherIndex < otherList.tagCount(); otherIndex++)
                {
                    if (areNBTEquals(nbtBase, otherList.get(otherIndex), compareTagList))
                    {
                        foundMatch = true;
                        break;
                    }
                }

                if (!foundMatch)
                {
                    return false;
                }
            }

            return true;
        }
        else
        {
            return nbt1.equals(nbt2);
        }
    }
}
